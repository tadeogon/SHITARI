package de.mm20.launcher2.ui.settings.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import de.mm20.launcher2.preferences.AppDrawerStyle
import de.mm20.launcher2.preferences.ColorScheme
import de.mm20.launcher2.preferences.ui.GridSettings
import de.mm20.launcher2.preferences.ui.SearchUiSettings
import de.mm20.launcher2.preferences.ui.UiSettings
import de.mm20.launcher2.themes.ThemeRepository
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject

@Serializable
data object MainRoute: NavKey

/**
 * Portada de Ajustes. Cada fila dice cómo está puesto hoy, no qué hace la pantalla: así se
 * encuentra lo que hay que cambiar sin entrar a mirar.
 */
@Composable
fun MainSettingsScreen() {
    val backStack = LocalBackStack.current
    PreferenceScreen(
        title = stringResource(R.string.settings),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { LookPicker() }
        item {
            PreferenceCategory(title = stringResource(R.string.settings_group_screen)) {
                Preference(
                    icon = R.drawable.home_24px,
                    title = stringResource(R.string.preference_screen_homescreen),
                    summary = stringResource(R.string.settings_summary_home),
                    onClick = { backStack.add(HomescreenSettingsRoute) },
                )
                Preference(
                    icon = R.drawable.palette_24px,
                    title = stringResource(R.string.settings_entry_look),
                    summary = lookSummary(),
                    onClick = { backStack.add(AppearanceSettingsRoute) },
                )
                Preference(
                    icon = R.drawable.apps_24px,
                    title = stringResource(R.string.settings_entry_icons),
                    summary = iconsSummary(),
                    onClick = { backStack.add(IconsSettingsRoute) },
                )
            }
        }
        item {
            PreferenceCategory(title = stringResource(R.string.settings_group_use)) {
                Preference(
                    icon = R.drawable.search_24px,
                    title = stringResource(R.string.settings_entry_search),
                    summary = drawerSummary(),
                    onClick = { backStack.add(SearchSettingsRoute) },
                )
                Preference(
                    icon = R.drawable.gesture_24px,
                    title = stringResource(R.string.preference_screen_gestures),
                    summary = stringResource(R.string.settings_summary_gestures),
                    onClick = { backStack.add(GesturesSettingsRoute) },
                )
                Preference(
                    icon = R.drawable.power_24px,
                    title = stringResource(R.string.preference_screen_integrations),
                    summary = stringResource(R.string.settings_summary_integrations),
                    onClick = { backStack.add(IntegrationsSettingsRoute) },
                )
                Preference(
                    icon = R.drawable.extension_24px,
                    title = stringResource(R.string.preference_screen_plugins),
                    summary = stringResource(R.string.settings_summary_plugins),
                    onClick = { backStack.add(PluginsSettingsRoute) },
                )
            }
        }
        item {
            PreferenceCategory(title = stringResource(R.string.settings_group_general)) {
                Preference(
                    icon = R.drawable.translate_24px,
                    title = stringResource(R.string.preference_screen_locale),
                    summary = stringResource(R.string.settings_summary_locale),
                    onClick = { backStack.add(LocaleSettingsRoute) },
                )
                Preference(
                    icon = R.drawable.settings_backup_restore_24px,
                    title = stringResource(R.string.preference_screen_backup),
                    summary = stringResource(R.string.settings_summary_backup),
                    onClick = { backStack.add(BackupSettingsRoute) },
                )
                Preference(
                    icon = R.drawable.bug_report_24px,
                    title = stringResource(R.string.preference_screen_debug),
                    summary = stringResource(R.string.settings_summary_debug),
                    onClick = { backStack.add(DebugSettingsRoute) },
                )
                Preference(
                    icon = R.drawable.info_24px,
                    title = stringResource(R.string.preference_screen_about),
                    summary = versionSummary(),
                    onClick = { backStack.add(AboutSettingsRoute) },
                )
            }
        }
    }
}

@Composable
private fun lookSummary(): String? {
    val uiSettings: UiSettings = koinInject()
    val themeRepository: ThemeRepository = koinInject()
    val colors by remember {
        uiSettings.colorsId.flatMapLatest { themeRepository.colors.getOrDefault(it) }
    }.collectAsStateWithLifecycle(null)
    val mode by remember { uiSettings.colorScheme }.collectAsStateWithLifecycle(null)
    val modeLabel = when (mode) {
        ColorScheme.Light -> stringResource(R.string.settings_summary_mode_light)
        ColorScheme.Dark -> stringResource(R.string.settings_summary_mode_dark)
        ColorScheme.System -> stringResource(R.string.settings_summary_mode_system)
        null -> return null
    }
    return stringResource(R.string.settings_summary_look, colors?.name ?: return null, modeLabel)
}

@Composable
private fun iconsSummary(): String {
    val uiSettings: UiSettings = koinInject()
    val grid by remember { uiSettings.gridSettings }.collectAsStateWithLifecycle(GridSettings())
    return if (grid.showList) {
        stringResource(R.string.settings_summary_icons_list)
    } else {
        pluralStringResource(R.plurals.settings_summary_icons_grid, grid.columnCount, grid.columnCount)
    }
}

@Composable
private fun drawerSummary(): String {
    val searchUiSettings: SearchUiSettings = koinInject()
    val style by remember { searchUiSettings.appDrawerStyle }
        .collectAsStateWithLifecycle(AppDrawerStyle.Kvaesitso)
    return stringResource(
        when (style) {
            AppDrawerStyle.Kvaesitso -> R.string.settings_summary_drawer_grid
            AppDrawerStyle.Niagara -> R.string.settings_summary_drawer_list
        }
    )
}

@Composable
private fun versionSummary(): String? {
    val context = LocalContext.current
    var version by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        version = withContext(Dispatchers.IO) {
            runCatching {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName
            }.getOrNull()
        }
    }
    return version?.let { stringResource(R.string.settings_brand_version, it) }
}
