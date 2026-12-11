package de.mm20.launcher2.ui.settings.main

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.navigation3.runtime.NavKey
import de.mm20.launcher2.ui.R
import de.mm20.launcher2.ui.component.preferences.Preference
import de.mm20.launcher2.ui.component.preferences.PreferenceCategory
import de.mm20.launcher2.ui.component.preferences.PreferenceScreen
import de.mm20.launcher2.ui.locals.LocalBackStack
import de.mm20.launcher2.ui.settings.about.AboutSettingsRoute
import de.mm20.launcher2.ui.settings.appearance.AppearanceSettingsRoute
import de.mm20.launcher2.ui.settings.backup.BackupSettingsRoute
import de.mm20.launcher2.ui.settings.debug.DebugSettingsRoute
import de.mm20.launcher2.ui.settings.gestures.GesturesSettingsRoute
import de.mm20.launcher2.ui.settings.homescreen.HomescreenSettingsRoute
import de.mm20.launcher2.ui.settings.icons.IconsSettingsRoute
import de.mm20.launcher2.ui.settings.integrations.IntegrationsSettingsRoute
import de.mm20.launcher2.ui.settings.locale.LocaleSettingsRoute
import de.mm20.launcher2.ui.settings.plugins.PluginsSettingsRoute
import de.mm20.launcher2.ui.settings.search.SearchSettingsRoute
import de.mm20.launcher2.ui.theme.neumorphism.neumorphicSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

@Serializable
data object MainRoute: NavKey

@Composable
fun MainSettingsScreen() {
    val backStack = LocalBackStack.current
    PreferenceScreen(
        title = stringResource(R.string.settings),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            BrandHeader()
        }
        item {
            PreferenceCategory(title = stringResource(R.string.settings_group_personalize)) {
                SettingsEntry(
                    icon = R.drawable.palette_24px,
                    title = stringResource(R.string.preference_screen_appearance),
                    summary = stringResource(R.string.preference_screen_appearance_summary),
                    onClick = { backStack.add(AppearanceSettingsRoute) },
                )
                SettingsEntry(
                    icon = R.drawable.home_24px,
                    title = stringResource(R.string.preference_screen_homescreen),
                    summary = stringResource(R.string.preference_screen_homescreen_summary),
                    onClick = { backStack.add(HomescreenSettingsRoute) },
                )
                SettingsEntry(
                    icon = R.drawable.apps_24px,
                    title = stringResource(R.string.preference_screen_icons),
                    summary = stringResource(R.string.preference_screen_icons_summary),
                    onClick = { backStack.add(IconsSettingsRoute) },
                )
            }
        }
        item {
            PreferenceCategory(title = stringResource(R.string.settings_group_features)) {
                SettingsEntry(
                    icon = R.drawable.search_24px,
                    title = stringResource(R.string.preference_screen_search),
                    summary = stringResource(R.string.preference_screen_search_summary),
                    onClick = { backStack.add(SearchSettingsRoute) },
                )
                SettingsEntry(
                    icon = R.drawable.gesture_24px,
                    title = stringResource(R.string.preference_screen_gestures),
                    summary = stringResource(R.string.preference_screen_gestures_summary),
                    onClick = { backStack.add(GesturesSettingsRoute) },
                )
                SettingsEntry(
                    icon = R.drawable.power_24px,
                    title = stringResource(R.string.preference_screen_integrations),
                    summary = stringResource(R.string.preference_screen_integrations_summary),
                    onClick = { backStack.add(IntegrationsSettingsRoute) },
                )
                SettingsEntry(
                    icon = R.drawable.extension_24px,
                    title = stringResource(R.string.preference_screen_plugins),
                    summary = stringResource(R.string.preference_screen_plugins_summary),
                    onClick = { backStack.add(PluginsSettingsRoute) },
                )
            }
        }
        item {
            PreferenceCategory(title = stringResource(R.string.settings_group_system)) {
                SettingsEntry(
                    icon = R.drawable.translate_24px,
                    title = stringResource(R.string.preference_screen_locale),
                    summary = stringResource(R.string.preference_screen_locale_summary),
                    onClick = { backStack.add(LocaleSettingsRoute) },
                )
                SettingsEntry(
                    icon = R.drawable.settings_backup_restore_24px,
                    title = stringResource(R.string.preference_screen_backup),
                    summary = stringResource(R.string.preference_screen_backup_summary),
                    onClick = { backStack.add(BackupSettingsRoute) },
                )
                SettingsEntry(
                    icon = R.drawable.bug_report_24px,
                    title = stringResource(R.string.preference_screen_debug),
                    summary = stringResource(R.string.preference_screen_debug_summary),
                    onClick = { backStack.add(DebugSettingsRoute) },
                )
                SettingsEntry(
                    icon = R.drawable.info_24px,
                    title = stringResource(R.string.preference_screen_about),
                    summary = stringResource(R.string.preference_screen_about_summary),
                    onClick = { backStack.add(AboutSettingsRoute) },
                )
            }
        }
    }
}

/**
 * SHITARI wordmark at the top of the settings: the launcher's own name in
 * bold, tight lettering, with the installed version underneath.
 */
@Composable
private fun BrandHeader() {
    val context = LocalContext.current
    var version by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        version = withContext(Dispatchers.IO) {
            runCatching {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName
            }.getOrNull()
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .neumorphicSurface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.primaryContainer,
                elevation = 6.dp,
            )
            .padding(horizontal = 24.dp, vertical = 28.dp),
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.02).em,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        if (version != null) {
            Text(
                text = stringResource(R.string.settings_brand_version, version!!),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/**
 * One row of the main settings list: icon inside a tonal circle, title and
 * summary, and a chevron that says "this opens another screen".
 */
@Composable
private fun SettingsEntry(
    @DrawableRes icon: Int,
    title: String,
    summary: String,
    onClick: () -> Unit,
) {
    Preference(
        title = { Text(title) },
        summary = { Text(summary, maxLines = 2) },
        icon = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
        },
        controls = {
            Icon(
                painter = painterResource(R.drawable.chevron_forward_24px),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        onClick = onClick,
    )
}
