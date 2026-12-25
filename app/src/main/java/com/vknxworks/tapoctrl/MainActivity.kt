package com.vknxworks.tapoctrl

import com.vknxworks.tapoctrl.ui.lock.AppLock
import com.vknxworks.tapoctrl.ui.components.SettingsNotice
import com.vknxworks.tapoctrl.ui.theme.PulseStatusBarHost
import com.vknxworks.tapoctrl.ui.theme.LocalCtrlColors
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vknxworks.tapoctrl.ui.lock.AppLockGate
import com.vknxworks.tapoctrl.ui.lock.GuardWindow
import com.vknxworks.tapoctrl.ui.lock.lockCovering
import com.vknxworks.tapoctrl.ui.nav.AppRoot
import com.vknxworks.tapoctrl.ui.theme.TapoCtrlTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Debug builds only (QA on a phone with a password manager): no autofill pop-ups over the test's fields.
        // Release builds keep the normal autofill behaviour.
        if (BuildConfig.DEBUG) window.decorView.importantForAutofill = android.view.View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        enableEdgeToEdge()
        setContent {
            CtrlWindow(this) {
                AppRoot()
                if (AppLock.request == null) SettingsNotice(container.settings.safe)
            }
        }
    }
}

/**
 * The Ctrl window: follows the phone's dark theme, applies "Hide in screenshots" / "Hide in recent apps",
 * and shows nothing of the app while the app lock is locked.
 */
@Composable
fun CtrlWindow(activity: ComponentActivity, content: @Composable () -> Unit) {
    val c = activity.container
    val dark = isSystemInDarkTheme()
    DisposableEffect(dark) {
        val bars = if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT) else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        activity.enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        onDispose { }
    }
    val settings by c.settings.settings.collectAsStateWithLifecycle()
    val secure = settings.hideScreenshots || lockCovering(c.vault) || com.vknxworks.tapoctrl.ui.lock.SecureScreens.forced > 0
    val blankRecents = settings.hideRecents || c.vault.enabled
    // No overlays over the lock and PIN screens, and their content hidden from accessibility misuse.
    GuardWindow(lockCovering(c.vault), sensitive = true)
    LaunchedEffect(secure, blankRecents) {
        if (secure) activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        activity.setRecentsScreenshotEnabled(!blankRecents)
    }
    TapoCtrlTheme(dark) {
        PulseStatusBarHost(LocalCtrlColors.current.isDark) {
            AppLockGate { content() }
        }
    }
}

private val DARK_BAR = android.graphics.Color.rgb(8, 8, 10)
private val LIGHT_BAR = android.graphics.Color.rgb(245, 245, 241)
