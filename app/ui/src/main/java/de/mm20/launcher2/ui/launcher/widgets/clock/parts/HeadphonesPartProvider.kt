package de.mm20.launcher2.ui.launcher.widgets.clock.parts

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import de.mm20.launcher2.ktx.tryStartActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext

/**
 * Apps según el contexto: cuando hay auriculares conectados (cable, USB o
 * Bluetooth), muestra accesos a las apps de música debajo del reloj.
 */
class HeadphonesPartProvider : PartProvider {

    override fun getRanking(context: Context): Flow<Int> = callbackFlow {
        val audioManager = context.getSystemService(AudioManager::class.java)
        if (audioManager == null) {
            trySend(0)
            awaitClose { }
            return@callbackFlow
        }
        fun update() {
            trySend(if (hasHeadphones(audioManager)) 70 else 0)
        }
        update()
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) = update()
            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) = update()
        }
        audioManager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
        awaitClose { audioManager.unregisterAudioDeviceCallback(callback) }
    }.distinctUntilChanged()

    private fun hasHeadphones(audioManager: AudioManager): Boolean {
        val types = mutableSetOf(
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_USB_HEADSET,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            types += AudioDeviceInfo.TYPE_BLE_HEADSET
        }
        return audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type in types }
    }

    private data class MusicApp(
        val label: String,
        val icon: ImageBitmap?,
        val launchIntent: Intent,
    )

    private suspend fun loadMusicApps(context: Context): List<MusicApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val musicSelector = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC)
        val musicPackages = pm.queryIntentActivities(musicSelector, PackageManager.MATCH_DEFAULT_ONLY)
            .map { it.activityInfo.packageName }
            .toSet()
        pm.queryIntentActivities(launcherIntent, 0)
            .filter {
                val info = it.activityInfo.applicationInfo
                info.category == ApplicationInfo.CATEGORY_AUDIO ||
                        it.activityInfo.packageName in musicPackages
            }
            .distinctBy { it.activityInfo.packageName }
            .take(4)
            .mapNotNull { resolve ->
                val pkg = resolve.activityInfo.packageName
                val intent = pm.getLaunchIntentForPackage(pkg) ?: return@mapNotNull null
                val icon = try {
                    resolve.loadIcon(pm).toBitmap(96, 96).asImageBitmap()
                } catch (e: Exception) {
                    null
                }
                MusicApp(
                    label = resolve.loadLabel(pm).toString(),
                    icon = icon,
                    launchIntent = intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
    }

    @Composable
    override fun Component(compactLayout: Boolean) {
        val context = LocalContext.current
        val apps by produceState(emptyList<MusicApp>()) {
            value = loadMusicApps(context)
        }
        if (apps.isEmpty()) return
        Row(
            modifier = Modifier.padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            for (app in apps) {
                Column(
                    modifier = Modifier
                        .width(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { context.tryStartActivity(app.launchIntent) }
                        .padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (app.icon != null) {
                        Image(
                            bitmap = app.icon,
                            contentDescription = app.label,
                            modifier = Modifier.size(44.dp),
                        )
                    }
                    if (!compactLayout) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = LocalContentColor.current,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
    }
}
