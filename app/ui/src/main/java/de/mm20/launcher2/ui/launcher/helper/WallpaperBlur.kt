package de.mm20.launcher2.ui.launcher.helper

import android.app.Activity
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import de.mm20.launcher2.ktx.isAtLeastApiLevel

@Composable
fun WallpaperBlur(blurRadius: () -> Int) {
    if (!isAtLeastApiLevel(31)) return
    val window = (LocalContext.current as Activity).window
    val currentBlurRadius by rememberUpdatedState(blurRadius)

    LaunchedEffect(window) {
        snapshotFlow { currentBlurRadius().coerceAtLeast(0) }.collect { radius ->
            // Changing the window attributes makes the system lay out the window again,
            // so only do it when the blur is turned on or off, not on every frame.
            val flag = WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            val isEnabled = window.attributes.flags and flag != 0
            if (radius > 0 && !isEnabled) window.addFlags(flag)
            if (radius == 0 && isEnabled) window.clearFlags(flag)
            window.setBackgroundBlurRadius(radius)
        }
    }
}
