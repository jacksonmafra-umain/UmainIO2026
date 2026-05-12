package com.umain.io2026

import android.os.Bundle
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
        installSplashScreen()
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
