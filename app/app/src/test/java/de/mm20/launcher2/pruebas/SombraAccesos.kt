package de.mm20.launcher2.pruebas

import android.content.ComponentName
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.os.UserHandle
import androidx.test.core.app.ApplicationProvider
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowLauncherApps

/** Accesos directos inventados, los mismos para todas las apps (Robolectric no los simula). */
@Implements(LauncherApps::class)
class SombraAccesos : ShadowLauncherApps() {
    @Implementation
    override fun getShortcuts(
        query: LauncherApps.ShortcutQuery,
        user: UserHandle,
    ): List<ShortcutInfo> = listOf("Mensaje nuevo", "Mamá", "Inquilinos Centro").map {
        ShortcutInfo.Builder(ApplicationProvider.getApplicationContext(), it)
            .setShortLabel(it)
            .setActivity(ComponentName("com.falsa", "Falsa"))
            .setIntent(Intent(Intent.ACTION_VIEW))
            .build()
    }
}
