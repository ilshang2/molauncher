package com.saranomy.nolauncher

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color as AndroidColor
import android.os.Build
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

private val EInkColorScheme = lightColorScheme(
    primary = Color.Black,
    onPrimary = Color.White,
    secondary = Color(0xFF333333),
    onSecondary = Color.White,
    background = Color.White,
    onBackground = Color.Black,
    surface = Color.White,
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFF3F3F3),
    onSurfaceVariant = Color(0xFF222222),
    outline = Color(0xFF444444),
    outlineVariant = Color(0xFFCCCCCC)
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun applySystemBarsMode(window: Window, view: View, fullscreen: Boolean) {
    window.statusBarColor = AndroidColor.WHITE
    window.navigationBarColor = AndroidColor.WHITE
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val targetCutoutMode = if (fullscreen) {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        } else {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT
        }
        if (window.attributes.layoutInDisplayCutoutMode != targetCutoutMode) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = targetCutoutMode
            }
        }
    }
    WindowCompat.setDecorFitsSystemWindows(window, !fullscreen)
    val insetsController = WindowCompat.getInsetsController(window, view)
    insetsController.isAppearanceLightStatusBars = true
    insetsController.isAppearanceLightNavigationBars = true
    if (fullscreen) {
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController.hide(WindowInsetsCompat.Type.systemBars())
    } else {
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
        insetsController.show(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
fun NoLauncherTheme(
    fullscreen: Boolean = false,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        LaunchedEffect(view, fullscreen) {
            view.context.findActivity()?.window?.let { window ->
                applySystemBarsMode(window, view, fullscreen)
            }
        }
    }
    MaterialTheme(
        colorScheme = EInkColorScheme,
        content = content
    )
}
