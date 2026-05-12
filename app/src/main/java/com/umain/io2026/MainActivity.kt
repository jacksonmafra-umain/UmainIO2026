package com.umain.io2026

import android.animation.ObjectAnimator
import android.os.Bundle
import android.view.View
import android.view.animation.OvershootInterpolator
import androidx.core.animation.addListener
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.umain.io2026.auth.AuthViewModel
import com.umain.io2026.data.UserRepository
import com.umain.io2026.navigation.AppNavGraph
import com.umain.io2026.platform.MobileCodeShortcut
import com.umain.io2026.platform.PerformanceProbe
import com.umain.io2026.platform.SecurityStateLogger
import com.umain.io2026.platform.UmainNotifications
import com.umain.io2026.ui.theme.UmainIO2026Theme

/**
 * Single-activity host of the showcase.
 *
 * `FragmentActivity` (not `ComponentActivity`) is required because:
 *  - `BiometricPrompt` needs a `FragmentActivity` to attach its dialog.
 *  - Credential Manager's bottom sheet uses fragments under the hood as well.
 *
 * The window goes edge-to-edge so the title bar's gold band can extend behind
 * the status-bar inset, mirroring the Figma reference.
 */
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // `installSplashScreen` must be called before `super.onCreate` so the
        // SplashScreen API can swap in the themed splash drawable before
        // anything else draws.
        val splash = installSplashScreen()
        // Animate the launcher icon out instead of having it pop. Scale up
        // with an overshoot bounce and fade to clear, then dispatch remove
        // so the Compose surface takes over without a one-frame flash.
        splash.setOnExitAnimationListener { provider ->
            val view = provider.iconView
            val scale = ObjectAnimator.ofFloat(view, View.SCALE_X, 1f, 1.25f, 0f).apply {
                duration = 350L
                interpolator = OvershootInterpolator()
            }
            val scaleY = ObjectAnimator.ofFloat(view, View.SCALE_Y, 1f, 1.25f, 0f).apply {
                duration = 350L
                interpolator = OvershootInterpolator()
            }
            val alpha = ObjectAnimator.ofFloat(view, View.ALPHA, 1f, 0f).apply {
                duration = 200L
                startDelay = 150L
            }
            scale.start(); scaleY.start(); alpha.start()
            alpha.addListener(
                onEnd = { provider.remove() },
            )
        }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Hydrate the signed-in user from SharedPreferences before the nav
        // graph composes, so a previously authenticated user lands on the
        // main scaffold instead of the login screen.
        UserRepository.bootstrap(applicationContext)

        // Platform hooks — register the Mobile Code shortcut surfaced to
        // Google Search and emit the device performance class + SPL into
        // logcat. None of these block UI; they are deliberately lightweight.
        MobileCodeShortcut.register(applicationContext)
        PerformanceProbe.log(applicationContext)
        SecurityStateLogger.log(applicationContext)
        UmainNotifications.ensureChannel(applicationContext)

        setContent {
            UmainIO2026Theme {
                val authViewModel: AuthViewModel =
                    viewModel(
                        factory =
                            viewModelFactory {
                                initializer { AuthViewModel.create(applicationContext) }
                            },
                    )
                AppNavGraph(authViewModel = authViewModel)
            }
        }
    }
}
