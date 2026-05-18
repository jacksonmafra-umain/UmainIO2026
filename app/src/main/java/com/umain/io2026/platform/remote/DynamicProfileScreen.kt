package com.umain.io2026.platform.remote

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.remote.player.core.RemoteDocument
import androidx.compose.remote.player.view.RemoteComposePlayer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.umain.io2026.BuildConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Renders a profile screen whose layout is authored on the Ktor server as a
 * `@RemoteComposable` document, serialised to the Compose-Remote wire format
 * and shipped to the device as a raw `application/octet-stream` payload.
 *
 * Flow:
 *  1. [LaunchedEffect] keyed by [layoutType] requests
 *     `$SERVER_BASE_URL/ui/profile?layout=$layoutType` off the main thread.
 *     The base URL is provisioned in `gradle.properties` and surfaced as
 *     [BuildConfig.SERVER_BASE_URL] by the app module build script, so the
 *     host is overridable per machine without a code change.
 *  2. While the request is in flight we draw a [CircularProgressIndicator]
 *     centred in the screen so the layout doesn't jump when the document
 *     lands.
 *  3. The byte payload is handed straight to [RemoteDocument]'s wire-format
 *     constructor. The player ships a `setDocument(byte[])` overload too,
 *     but going through [RemoteDocument] mirrors
 *     [com.umain.io2026.platform.remote.RewardsBadge] one-for-one — the only
 *     difference is where the document is produced.
 *  4. The document is rendered through the View-backed [RemoteComposePlayer]
 *     hosted inside an [AndroidView]. The Compose-native player is still
 *     `@RestrictTo(LIBRARY_GROUP)` in `compose-remote 1.0.0-alpha010` —
 *     `@SuppressLint("RestrictedApi")` keeps the call under the lint
 *     baseline until the wrapper graduates.
 *
 * Errors surface inline as a small Text rather than crashing the screen so
 * the demo recovers cleanly when the dev server is offline.
 *
 * @param layoutType One of `classic`, `minimal`, `business`. The server
 *   rejects unknown values with HTTP 400, which lands here as a [Failure].
 */
@SuppressLint("RestrictedApi")
@Composable
fun DynamicProfileScreen(layoutType: String) {
    var state: ProfileFetchState by remember { mutableStateOf(ProfileFetchState.Loading) }

    LaunchedEffect(layoutType) {
        state = ProfileFetchState.Loading
        state =
            runCatching {
                val bytes =
                    withContext(Dispatchers.IO) {
                        HttpClient(OkHttp).use { client ->
                            client
                                .get("${BuildConfig.SERVER_BASE_URL}/ui/profile?layout=$layoutType")
                                .bodyAsBytes()
                        }
                    }
                ProfileFetchState.Ready(RemoteDocument(bytes))
            }.getOrElse { ProfileFetchState.Failure(it.message ?: "Unknown error") }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when (val current = state) {
            ProfileFetchState.Loading -> {
                CircularProgressIndicator()
            }

            is ProfileFetchState.Failure -> {
                Text("Failed to load profile: ${current.message}")
            }

            is ProfileFetchState.Ready -> {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context -> RemoteComposePlayer(context) },
                    update = { player -> player.setDocument(current.document) },
                )
            }
        }
    }
}

@Immutable
private sealed interface ProfileFetchState {
    data object Loading : ProfileFetchState

    data class Ready(
        val document: RemoteDocument,
    ) : ProfileFetchState

    data class Failure(
        val message: String,
    ) : ProfileFetchState
}
