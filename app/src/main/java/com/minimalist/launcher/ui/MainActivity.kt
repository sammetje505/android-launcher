package com.minimalist.launcher.ui

import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.minimalist.launcher.ui.theme.Theme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by lazy {
        ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MainViewModel(application) as T
            }
        }).get(MainViewModel::class.java)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Let the system wallpaper show through the transparent launcher canvas.
        window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        setContent {
            val settings by viewModel.settingsRepository.settings.collectAsState()
            Theme(
                darkTheme = settings.darkTheme,
                accentColor = Color(settings.accentColor)
            ) {
                Crossfade(
                    targetState = settings.onboardingCompleted,
                    animationSpec = tween(320),
                    label = "rootScreen"
                ) { onboardingCompleted ->
                    if (onboardingCompleted) {
                        MainScreen(viewModel = viewModel)
                    } else {
                        OnboardingScreen(
                            viewModel = viewModel,
                            onComplete = { viewModel.settingsRepository.completeOnboarding() }
                        )
                    }
                }
            }
        }

        checkOverlayPermission()
        hideSystemStatusBar()
    }

    override fun onResume() {
        super.onResume()
        hideSystemStatusBar()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemStatusBar()
    }

    private fun hideSystemStatusBar() {
        runCatching {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            // The launcher's own pull handle replaces the status bar. Transient
            // system bars may briefly appear after an edge swipe on some OEMs;
            // Android does not allow a normal app to disable that system gesture.
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.statusBars())
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
    }

    private fun checkOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!Settings.canDrawOverlays(this)) {
                // Overlay permission is optional and not required for the launcher
            }
        }
    }
}
