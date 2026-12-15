package app.exmusic.exilonium.utils

import android.annotation.SuppressLint
import android.os.Build
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import app.exmusic.compose.persist.findActivityNullable

@SuppressLint("WrongConstant")
@Composable
fun FullScreenState(
    shown: Boolean,
    type: Int = WindowInsetsCompat.Type.systemBars()
) {
    val view = LocalView.current

    DisposableEffect(view, shown, type) {
        val window = view.context.findActivityNullable()?.window
            ?: return@DisposableEffect onDispose { }
        val insetsController = WindowCompat.getInsetsController(window, view)
        val previousCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode
        } else 0

        if (!shown && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        if (shown) insetsController.show(type) else insetsController.hide(type)

        onDispose {
            if (!shown && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                window.attributes = window.attributes.apply {
                    layoutInDisplayCutoutMode = previousCutoutMode
                }
            }
            insetsController.show(type)
        }
    }
}
