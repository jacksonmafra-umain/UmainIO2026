package com.umain.io2026.platform

import androidx.car.app.CarAppService
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.model.Action
import androidx.car.app.model.CarColor
import androidx.car.app.model.Header
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Template
import androidx.car.app.validation.HostValidator
import com.umain.io2026.data.UserRepository

/**
 * Android Auto / Automotive OS surface that renders the user's mobile code.
 *
 * The Car App framework runs templates on the head-unit display — drivers
 * can pull up the code without touching their phone. The lifecycle is:
 *
 *  1. The host (Android Auto on the phone, Automotive OS in the car)
 *     binds to this [CarAppService] declared in the manifest.
 *  2. [onCreateSession] returns a [Session] that owns the navigation
 *     stack for the connection.
 *  3. The first screen the host asks for is [MobileCodeCarScreen],
 *     which renders a [MessageTemplate] with the loyalty id.
 *
 * The whole thing is dormant on a phone without a paired car — but the
 * code is on the classpath and lint-validated, ready to ship to the
 * Android Auto store when the rest of the integration follows.
 */
class MobileCodeCarService : CarAppService() {

    /**
     * Validates which host processes are allowed to bind. ALLOW_ALL is fine
     * for development; production builds should declare the package
     * signatures of the Android Auto and Automotive hosts via
     * `HostValidator.Builder` reading from `R.array.hosts_allowlist_sample`.
     */
    override fun createHostValidator(): HostValidator =
        HostValidator.ALLOW_ALL_HOSTS_VALIDATOR

    override fun onCreateSession(): Session = object : Session() {
        override fun onCreateScreen(intent: android.content.Intent): Screen =
            MobileCodeCarScreen(carContext)
    }
}

/**
 * Single-screen template that surfaces the signed-in user's mobile code id.
 *
 * Reuses [UserRepository] directly — both the phone activity and the car
 * surface read from the same singleton, so signing in on either side keeps
 * both in lockstep.
 */
class MobileCodeCarScreen(carContext: CarContext) : Screen(carContext) {

    override fun onGetTemplate(): Template {
        val user = UserRepository.currentUser.value
        val title = "Umain mobile code"
        val message = when {
            user == null -> "Sign in on your phone to see your code here."
            else -> "Show this id at the drive-through:\n\n${user.id}"
        }

        val header = Header.Builder()
            .setTitle(title)
            .setStartHeaderAction(Action.APP_ICON)
            .build()

        return MessageTemplate.Builder(message)
            .setHeader(header)
            .setIcon(
                androidx.car.app.model.CarIcon.Builder(
                    androidx.core.graphics.drawable.IconCompat.createWithResource(
                        carContext,
                        com.umain.io2026.R.drawable.ic_qr,
                    ),
                ).setTint(CarColor.YELLOW).build(),
            )
            .addAction(
                Action.Builder()
                    .setTitle("Refresh")
                    .setOnClickListener { invalidate() }
                    .build(),
            )
            .build()
    }
}
