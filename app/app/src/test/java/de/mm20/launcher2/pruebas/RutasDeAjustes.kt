package de.mm20.launcher2.pruebas

import androidx.navigation3.runtime.NavKey
import de.mm20.launcher2.ui.settings.about.AboutSettingsRoute
import de.mm20.launcher2.ui.settings.appearance.AppearanceSettingsRoute
import de.mm20.launcher2.ui.settings.appearance.ExportThemeSettingsRoute
import de.mm20.launcher2.ui.settings.apps.AppSearchSettingsRoute
import de.mm20.launcher2.ui.settings.appshortcuts.AppShortcutsSettingsRoute
import de.mm20.launcher2.ui.settings.backup.BackupSettingsRoute
import de.mm20.launcher2.ui.settings.breezyweather.BreezyWeatherSettingsRoute
import de.mm20.launcher2.ui.settings.buildinfo.BuildInfoSettingsRoute
import de.mm20.launcher2.ui.settings.calendarsearch.CalendarSearchSettingsRoute
import de.mm20.launcher2.ui.settings.colorscheme.ColorSchemesSettingsRoute
import de.mm20.launcher2.ui.settings.contacts.ContactsSettingsRoute
import de.mm20.launcher2.ui.settings.crashreporter.CrashReporterRoute
import de.mm20.launcher2.ui.settings.debug.DebugSettingsRoute
import de.mm20.launcher2.ui.settings.debug.StringNormalizerTestRoute
import de.mm20.launcher2.ui.settings.easteregg.EasterEggSettingsRoute
import de.mm20.launcher2.ui.settings.favorites.FavoritesSettingsRoute
import de.mm20.launcher2.ui.settings.feed.FeedIntegrationSettingsRoute
import de.mm20.launcher2.ui.settings.filesearch.FileSearchSettingsRoute
import de.mm20.launcher2.ui.settings.filterbar.FilterBarSettingsRoute
import de.mm20.launcher2.ui.settings.gestures.GesturesSettingsRoute
import de.mm20.launcher2.ui.settings.hiddenitems.HiddenItemsSettingsRoute
import de.mm20.launcher2.ui.settings.homescreen.HomescreenSettingsRoute
import de.mm20.launcher2.ui.settings.icons.IconsSettingsRoute
import de.mm20.launcher2.ui.settings.integrations.IntegrationsSettingsRoute
import de.mm20.launcher2.ui.settings.locale.CalendarSettingsRoute
import de.mm20.launcher2.ui.settings.locale.CurrencySettingsRoute
import de.mm20.launcher2.ui.settings.locale.LocaleSettingsRoute
import de.mm20.launcher2.ui.settings.locale.MeasurementSystemSettingsRoute
import de.mm20.launcher2.ui.settings.locations.LocationsSettingsRoute
import de.mm20.launcher2.ui.settings.main.MainRoute
import de.mm20.launcher2.ui.settings.media.MediaIntegrationSettingsRoute
import de.mm20.launcher2.ui.settings.nextcloud.NextcloudSettingsRoute
import de.mm20.launcher2.ui.settings.osm.OsmSettingsRoute
import de.mm20.launcher2.ui.settings.owncloud.OwncloudSettingsRoute
import de.mm20.launcher2.ui.settings.plugins.PluginsSettingsRoute
import de.mm20.launcher2.ui.settings.search.SearchSettingsRoute
import de.mm20.launcher2.ui.settings.searchactions.SearchActionsSettingsRoute
import de.mm20.launcher2.ui.settings.shapes.ShapeSchemesSettingsRoute
import de.mm20.launcher2.ui.settings.smartspacer.SmartspacerSettingsRoute
import de.mm20.launcher2.ui.settings.tags.TagsSettingsRoute
import de.mm20.launcher2.ui.settings.tasks.TasksIntegrationSettingsRoute
import de.mm20.launcher2.ui.settings.transparencies.TransparencySchemesSettingsRoute
import de.mm20.launcher2.ui.settings.typography.TypographiesSettingsRoute
import de.mm20.launcher2.ui.settings.unitconverter.UnitConverterHelpSettingsRoute
import de.mm20.launcher2.ui.settings.unitconverter.UnitConverterSettingsRoute
import de.mm20.launcher2.ui.settings.weather.WeatherIntegrationSettingsRoute
import de.mm20.launcher2.ui.settings.wikipedia.WikipediaSettingsRoute

/** Todas las pantallas de Ajustes que se abren sin parámetros (menos el registro, que necesita logcat). */
val rutasDeAjustes: Map<String, NavKey>
    get() = mapOf(
        "about" to AboutSettingsRoute,
        "appSearch" to AppSearchSettingsRoute,
        "appShortcuts" to AppShortcutsSettingsRoute,
        "appearance" to AppearanceSettingsRoute,
        "backup" to BackupSettingsRoute,
        "breezyWeather" to BreezyWeatherSettingsRoute,
        "buildInfo" to BuildInfoSettingsRoute,
        "calendarSearch" to CalendarSearchSettingsRoute,
        "calendar" to CalendarSettingsRoute,
        "colorSchemes" to ColorSchemesSettingsRoute,
        "contacts" to ContactsSettingsRoute,
        "crashReporter" to CrashReporterRoute,
        "currency" to CurrencySettingsRoute,
        "debug" to DebugSettingsRoute,
        "easterEgg" to EasterEggSettingsRoute,
        "exportTheme" to ExportThemeSettingsRoute,
        "favorites" to FavoritesSettingsRoute,
        "feedIntegration" to FeedIntegrationSettingsRoute,
        "fileSearch" to FileSearchSettingsRoute,
        "filterBar" to FilterBarSettingsRoute,
        "gestures" to GesturesSettingsRoute,
        "hiddenItems" to HiddenItemsSettingsRoute,
        "homescreen" to HomescreenSettingsRoute,
        "icons" to IconsSettingsRoute,
        "integrations" to IntegrationsSettingsRoute,
        "locale" to LocaleSettingsRoute,
        "locations" to LocationsSettingsRoute,
        "main" to MainRoute,
        "measurementSystem" to MeasurementSystemSettingsRoute,
        "mediaIntegration" to MediaIntegrationSettingsRoute,
        "nextcloud" to NextcloudSettingsRoute,
        "osm" to OsmSettingsRoute,
        "owncloud" to OwncloudSettingsRoute,
        "plugins" to PluginsSettingsRoute,
        "searchActions" to SearchActionsSettingsRoute,
        "search" to SearchSettingsRoute,
        "shapeSchemes" to ShapeSchemesSettingsRoute,
        "smartspacer" to SmartspacerSettingsRoute,
        "stringNormalizerTest" to StringNormalizerTestRoute,
        "tags" to TagsSettingsRoute,
        "tasksIntegration" to TasksIntegrationSettingsRoute,
        "transparencySchemes" to TransparencySchemesSettingsRoute,
        "typographies" to TypographiesSettingsRoute,
        "unitConverterHelp" to UnitConverterHelpSettingsRoute,
        "unitConverter" to UnitConverterSettingsRoute,
        "weatherIntegration" to WeatherIntegrationSettingsRoute,
        "wikipedia" to WikipediaSettingsRoute,
    )
