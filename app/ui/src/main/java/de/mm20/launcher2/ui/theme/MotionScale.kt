package de.mm20.launcher2.ui.theme

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.WindowRecomposerPolicy
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import de.mm20.launcher2.preferences.AnimationMode
import de.mm20.launcher2.preferences.ui.UiSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Cuánto duran las animaciones de la app. Compose usa siempre la escala del celu; con esto SHITARI
 * puede moverse aunque el celu tenga las animaciones apagadas, o al revés.
 */
object MotionScale {
    private var mode by mutableStateOf(AnimationMode.System)
    private var systemScale by mutableFloatStateOf(1f)

    private val scale = object : MotionDurationScale {
        override val scaleFactor: Float
            get() = when (mode) {
                AnimationMode.System -> systemScale
                AnimationMode.Always -> 1f
                AnimationMode.Never -> 0f
            }
    }

    @OptIn(InternalComposeUiApi::class, ExperimentalComposeUiApi::class)
    fun install(context: Context, settings: UiSettings, scope: CoroutineScope) {
        val resolver = context.contentResolver
        fun read() {
            systemScale =
                Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }
        read()
        resolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
            false,
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) = read()
            },
        )
        scope.launch(Dispatchers.Main) { settings.animations.collect { mode = it } }
        WindowRecomposerPolicy.setFactory { it.createLifecycleAwareWindowRecomposer(scale) }
    }
}
