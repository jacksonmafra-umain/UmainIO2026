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
import com.umain.io2026.data.OrderTrackingRepository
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
 *
 * `onCreate` performs four pieces of bootstrap work, in order:
 *  1. `installSplashScreen` (must be called before `super.onCreate`) and
 *     an `OnExitAnimationListener` that scales the launcher icon up with
 *     an overshoot bounce and fades it out — three parallel
 *     `ObjectAnimator`s, no `res/animator/` changes needed.
 *  2. `UserRepository.bootstrap` hydrates the signed-in user from
 *     SharedPreferences so a previously authenticated user lands on the
 *     main scaffold instead of the login screen.
 *  3. Platform hooks — Mobile Code shortcut, device performance class,
 *     Security Patch Level, notification channel — all lightweight and
 *     non-blocking.
 *  4. `setContent` mounts the Compose tree under [UmainIO2026Theme].
 */
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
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

        UserRepository.bootstrap(applicationContext)
        OrderTrackingRepository.bootstrap(applicationContext)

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
