package com.umain.io2026.platform.appfunctions

import android.content.ContextWrapper
import android.os.Build
import androidx.appfunctions.ExecuteAppFunctionRequest
import androidx.appfunctions.ExecuteAppFunctionResponse
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.umain.io2026.data.OrderTrackingRepository
import com.umain.io2026.data.UserRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * "Part 3: Testing Without the Assistant (Fast Loop)" — exercises the
 * [BaseUmainAppFunctionService] entry points end-to-end without routing
 * through Gemini or the platform `AppFunctionManager`.
 *
 * ### Why this lives in `androidTest/` and not `src/test/`
 *
 * The runtime base class — `androidx.appfunctions.AppFunctionService` —
 * extends `android.app.appfunctions.AppFunctionService`, which is a
 * **platform** class that only exists on API 36 (BAKLAVA) and above. That
 * means the entry-point service can't be instantiated on a plain JVM unit
 * test — we need a real device (or an Android 17 emulator).
 *
 * ### Why we don't use `AppFunctionTestRule`
 *
 * The only public fake the `appfunctions-testing` library exposes in
 * `1.0.0-alpha09` is [androidx.appfunctions.testing.AppFunctionTestRule].
 * The rule is Robolectric-bound (it imports `ShadowSystemProperties`) and
 * only aggregates `@AppFunction` methods declared on classes **without**
 * `@AppFunctionEntryPoint` — entry-point services dispatch via the
 * system Service binding flow and intentionally sit outside the rule's
 * aggregated inventory. Confirmed in
 * `appfunctions-compiler`'s `AppFunctionInventoryProcessor` which
 * skips the entry-point branch when building the component registry
 * (see the `// Don't put inventories generated from entry points`
 * comment).
 *
 * ### The pattern below
 *
 * 1. Build a tiny test-only subclass that exposes the protected
 *    `attachBaseContext(Context)` hook so the Service has a context to
 *    work against (without binding through the AM).
 * 2. Call the typed `@AppFunction` methods directly — the same Kotlin
 *    functions Gemini ultimately invokes once the system has dispatched
 *    through the generated `UmainAppFunctionService` shim.
 * 3. Assert on the typed return values.
 *
 * A complementary smoke test below also reflects on the KSP-generated
 * `UmainAppFunctionService` class to confirm the dispatcher landed in
 * the APK (catches KSP regressions where the entry point silently stops
 * generating).
 */
@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = Build.VERSION_CODES.BAKLAVA)
class UmainAppFunctionsTest {

    private val targetContext =
        InstrumentationRegistry.getInstrumentation().targetContext

    /**
     * Test-only concrete subclass of the abstract
     * [BaseUmainAppFunctionService]. The KSP-generated
     * `UmainAppFunctionService` is marked `final` by KotlinPoet so we
     * can't extend it from a test — we provide our own non-abstract
     * subclass instead.
     *
     * We never let the platform bind it — instead we call
     * [attachContext] to wire up `applicationContext` so the
     * `@AppFunction` methods can reach
     * `OrderTrackingRepository.bootstrap(...)` and friends. The
     * `executeFunction` override is unused by these tests (we call the
     * typed methods directly), so it throws to make the intent obvious
     * if anything ever does route through it.
     */
    private class TestableUmainAppFunctions : BaseUmainAppFunctionService() {
        override suspend fun executeFunction(
            request: ExecuteAppFunctionRequest,
        ): ExecuteAppFunctionResponse =
            error(
                "TestableUmainAppFunctions does not dispatch through the framework — " +
                    "call the @AppFunction methods directly in tests instead.",
            )

        fun attachContext(context: android.content.Context) {
            // Service.attachBaseContext(Context) is protected on
            // ContextWrapper — reflect through the public hierarchy.
            val method =
                ContextWrapper::class.java.getDeclaredMethod(
                    "attachBaseContext",
                    android.content.Context::class.java,
                )
            method.isAccessible = true
            method.invoke(this, context)
        }
    }

    private lateinit var functions: TestableUmainAppFunctions

    @Before
    fun setUp() {
        functions = TestableUmainAppFunctions().apply { attachContext(targetContext) }

        // The repositories are object singletons backed by SharedPreferences
        // and survive across tests inside the same instrumentation process.
        // Wipe both in-memory + on-disk state so each test starts clean.
        OrderTrackingRepository.bootstrap(targetContext)
        OrderTrackingRepository.clear()
        UserRepository.bootstrap(targetContext)
        UserRepository.signOut()
    }

    @After
    fun tearDown() {
        OrderTrackingRepository.clear()
        UserRepository.signOut()
    }

    @Test
    fun getOrderTrackingStatus_noActiveOrder_returnsInactive() = runBlocking {
        val status = functions.getOrderTrackingStatus()

        assertEquals(false, status.active)
        assertNull(status.stage)
        assertEquals(0, status.progressPercent)
        assertNull(status.label)
    }

    @Test
    fun advanceOrderStage_fromIdle_seedsReceivedStage() = runBlocking {
        val status = functions.advanceOrderStage()

        assertEquals(true, status.active)
        assertEquals("Received", status.stage)
        assertEquals(10, status.progressPercent)
    }

    @Test
    fun advanceOrderStage_twice_movesToCooking() = runBlocking {
        functions.advanceOrderStage()
        val status = functions.advanceOrderStage()

        assertEquals("Cooking", status.stage)
        assertEquals(45, status.progressPercent)
    }

    @Test
    fun advanceOrderStage_throughDelivery_clearsTheTracker() = runBlocking {
        // Received → Cooking → Bagging → OutForDelivery → Delivered → cleared
        repeat(5) { functions.advanceOrderStage() }
        val terminal = functions.advanceOrderStage()

        // After Delivered we wipe the active order and return to inactive.
        assertEquals(false, terminal.active)
        assertNull(terminal.stage)
    }

    @Test
    fun getRewardsBalance_signedOut_returnsEmptyRecord() = runBlocking {
        val balance = functions.getRewardsBalance()

        assertEquals(false, balance.signedIn)
        assertNull(balance.displayName)
        assertEquals(0, balance.loyaltyPoints)
    }

    @Test
    fun getRewardsBalance_signedIn_mirrorsUserRepository() = runBlocking {
        UserRepository.signIn(id = "test.user@umain.io", displayName = "Test User")

        val balance = functions.getRewardsBalance()

        assertEquals(true, balance.signedIn)
        assertEquals("Test User", balance.displayName)
        assertTrue(
            "loyalty points should be a positive seed value, was ${balance.loyaltyPoints}",
            balance.loyaltyPoints > 0,
        )
    }

    /**
     * KSP-smoke test — confirms the `appfunctions-compiler` actually
     * emitted the `UmainAppFunctionService` dispatcher referenced by
     * `AndroidManifest.xml`. Without this class the system would silently
     * fail to bind the service at runtime; the schema XML would still
     * exist in the APK, so a manifest-only check would miss the
     * regression.
     */
    @Test
    fun generatedDispatcher_existsAndExtendsBase() {
        val generated =
            Class.forName(
                "com.umain.io2026.platform.appfunctions.UmainAppFunctionService"
            )
        assertNotNull("Generated dispatcher class missing", generated)
        assertTrue(
            "UmainAppFunctionService should extend BaseUmainAppFunctionService",
            BaseUmainAppFunctionService::class.java.isAssignableFrom(generated),
        )

        // The dispatcher must override `executeFunction(...)` — the
        // suspend method bridges from the platform binding to the
        // `@AppFunction`-annotated handlers above.
        val hasExecuteFunction =
            generated.declaredMethods.any { it.name == "executeFunction" }
        assertTrue(
            "UmainAppFunctionService should override executeFunction(...)",
            hasExecuteFunction,
        )
    }

    /**
     * Smoke test for the schema XML that ships in the APK assets — the
     * file [androidx.appfunctions.compiler] emits under
     * `assets/umain_app_functions.xml`, matching the
     * `appFunctionXmlFileName` declared in
     * [BaseUmainAppFunctionService]'s `@AppFunctionEntryPoint`.
     */
    @Test
    fun appFunctionSchemaXml_isBundledInTheApkAssets() {
        targetContext.assets.open("umain_app_functions.xml").use { stream ->
            val bytes = stream.readBytes()
            assertTrue(
                "umain_app_functions.xml should be non-empty (was ${bytes.size} bytes)",
                bytes.isNotEmpty(),
            )
            val xml = String(bytes)
            assertTrue(
                "schema should declare getRewardsBalance:\n$xml",
                xml.contains("getRewardsBalance"),
            )
            assertTrue(
                "schema should declare getOrderTrackingStatus:\n$xml",
                xml.contains("getOrderTrackingStatus"),
            )
            assertTrue(
                "schema should declare advanceOrderStage:\n$xml",
                xml.contains("advanceOrderStage"),
            )
        }
    }
}
