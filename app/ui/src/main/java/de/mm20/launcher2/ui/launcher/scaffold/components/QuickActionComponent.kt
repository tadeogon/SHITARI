package de.mm20.launcher2.ui.launcher.scaffold.components

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.MediaStore
import android.util.Log
import android.view.KeyEvent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.zIndex
import de.mm20.launcher2.ktx.tryStartActivity
import de.mm20.launcher2.ui.launcher.scaffold.LauncherScaffoldState
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/**
 * Acción rápida de un gesto: hace algo al instante (linterna, cámara, música)
 * y vuelve a la pantalla de inicio sin abrir ninguna pantalla.
 */
internal class QuickActionComponent(
    private val context: Context,
    private val action: QuickAction,
) : ScaffoldComponent() {

    enum class QuickAction {
        Flashlight,
        Camera,
        MediaPlayPause,
    }

    override val showSearchBar: Boolean = false
    override val drawBackground: Boolean = false

    override val isAtTop: State<Boolean?> = mutableStateOf(true)
    override val isAtBottom: State<Boolean?> = mutableStateOf(true)

    @Composable
    override fun Component(
        modifier: Modifier,
        insets: PaddingValues,
        state: LauncherScaffoldState
    ) {
        Box(modifier = modifier.zIndex(-1f))
    }

    override suspend fun onActivate(state: LauncherScaffoldState) {
        super.onActivate(state)
        when (action) {
            QuickAction.Flashlight -> Torch.toggle(context)
            QuickAction.Camera -> openCamera(context)
            QuickAction.MediaPlayPause -> playPause(context)
        }
        delay(150.milliseconds)
        state.reset()
    }

    @SuppressLint("ModifierFactoryExtensionFunction")
    override fun homePageModifier(
        state: LauncherScaffoldState,
        defaultModifier: Modifier
    ): Modifier {
        // La pantalla de inicio apenas se achica: se nota el gesto sin moverse de lugar
        return Modifier.scale(1f - (state.currentProgress * 0.04f))
    }

    @SuppressLint("ModifierFactoryExtensionFunction")
    override fun searchBarModifier(
        state: LauncherScaffoldState,
        defaultModifier: Modifier
    ): Modifier {
        return Modifier.scale(1f - (state.currentProgress * 0.04f)) then defaultModifier
    }

    private fun openCamera(context: Context) {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.tryStartActivity(intent)
    }

    private fun playPause(context: Context) {
        val audioManager = context.getSystemService(AudioManager::class.java) ?: return
        val now = SystemClock.uptimeMillis()
        audioManager.dispatchMediaKeyEvent(
            KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, 0)
        )
        audioManager.dispatchMediaKeyEvent(
            KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, 0)
        )
    }
}

/**
 * Prende y apaga la linterna. No necesita permiso de cámara.
 */
internal object Torch {
    /** Estado real de la linterna, o null si el sistema todavía no lo informó. */
    private var enabled: Boolean? = null
    private var callbackRegistered = false
    private var togglePending = false

    fun toggle(context: Context) {
        val cameraManager = context.applicationContext
            .getSystemService(CameraManager::class.java) ?: return
        try {
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return
            val current = enabled
            if (current != null) {
                set(cameraManager, cameraId, !current)
                return
            }
            // La primera vez hay que esperar a que el sistema diga si ya estaba prendida
            // (por ejemplo, desde los ajustes rápidos): si no, el primer toque no hacía nada.
            togglePending = true
            if (callbackRegistered) return
            callbackRegistered = true
            cameraManager.registerTorchCallback(object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(id: String, on: Boolean) {
                    if (id != cameraId) return
                    enabled = on
                    if (togglePending) {
                        togglePending = false
                        set(cameraManager, cameraId, !on)
                    }
                }

                override fun onTorchModeUnavailable(id: String) {
                    // Otra app está usando la cámara
                    if (id == cameraId) {
                        enabled = null
                        togglePending = false
                    }
                }
            }, Handler(Looper.getMainLooper()))
        } catch (e: Exception) {
            Log.e("Torch", "No se pudo cambiar la linterna", e)
        }
    }

    private fun set(cameraManager: CameraManager, cameraId: String, on: Boolean) {
        try {
            cameraManager.setTorchMode(cameraId, on)
            enabled = on
        } catch (e: Exception) {
            Log.e("Torch", "No se pudo cambiar la linterna", e)
        }
    }
}
