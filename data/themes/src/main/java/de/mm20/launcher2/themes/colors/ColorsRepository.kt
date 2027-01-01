package de.mm20.launcher2.themes.colors

import android.content.Context
import de.mm20.launcher2.database.AppDatabase
import de.mm20.launcher2.themes.BlackAndWhiteThemeId
import de.mm20.launcher2.themes.DefaultThemeId
import de.mm20.launcher2.themes.HighContrastThemeId
import de.mm20.launcher2.themes.SystemAccentThemeId
import de.mm20.launcher2.themes.inkAccentThemeId
import de.mm20.launcher2.themes.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.UUID

class ColorsRepository(
    private val context: Context,
    private val database: AppDatabase,
) {
    private val scope = CoroutineScope(Dispatchers.IO + Job())

    fun getAll(): Flow<List<Colors>> {
        return database.themeDao().getAllColors().map {
            getBuiltIn() + it.map { Colors(it) }
        }
    }

    fun get(id: UUID): Flow<Colors?> {
        val builtIn = getBuiltIn().find { it.id == id }
        if (builtIn != null) return flowOf(builtIn)
        return database.themeDao().getColors(id).map { it?.let { Colors(it) } }
            .flowOn(Dispatchers.Default)
    }

    fun create(colors: Colors) {
        scope.launch {
            database.themeDao().insertColors(colors.toEntity())
        }
    }

    fun update(colors: Colors) {
        scope.launch {
            database.themeDao().updateColors(colors.toEntity())
        }
    }


    fun delete(colors: Colors) {
        scope.launch {
            database.themeDao().deleteColors(colors.id)
        }
    }

    fun getOrDefault(id: UUID?): Flow<Colors> {
        if (id == null) return flowOf(default)
        return get(id).map { it ?: default }
    }

    private fun getBuiltIn(): List<Colors> {
        return listOf(default, systemAccent) + accents + listOf(highContrast, blackAndWhite)
    }

    private val default: Colors
        get() = Colors(
            id = DefaultThemeId,
            builtIn = true,
            name = context.getString(R.string.preference_colors_default),
            corePalette = EmptyCorePalette,
            lightColorScheme = ShitariLightColorScheme,
            darkColorScheme = ShitariDarkColorScheme,
        )

    /** Tinta con el acento que el celular saca del fondo de pantalla. */
    private val systemAccent: Colors
        get() = Colors(
            id = SystemAccentThemeId,
            builtIn = true,
            name = context.getString(R.string.preference_colors_system_accent),
            corePalette = EmptyCorePalette,
            lightColorScheme = InkAccentLightColorScheme,
            darkColorScheme = InkAccentDarkColorScheme,
        )

    private val accents: List<Colors>
        get() = InkAccent.entries.map {
            Colors(
                id = inkAccentThemeId(it.ordinal),
                builtIn = true,
                name = it.label,
                corePalette = it.corePalette,
                lightColorScheme = InkAccentLightColorScheme,
                darkColorScheme = InkAccentDarkColorScheme,
            )
        }

    private val highContrast: Colors
        get() = Colors(
            id = HighContrastThemeId,
            builtIn = true,
            name = context.getString(R.string.preference_colors_high_contrast),
            corePalette = EmptyCorePalette,
            lightColorScheme = HighContrastLightColorScheme,
            darkColorScheme = HighContrastDarkColorScheme,
        )


    private val blackAndWhite: Colors
        get() = Colors(
            id = BlackAndWhiteThemeId,
            builtIn = true,
            name = context.getString(R.string.preference_colors_bw),
            corePalette = EmptyCorePalette,
            lightColorScheme = BlackAndWhiteLightColorScheme,
            darkColorScheme = BlackAndWhiteDarkColorScheme,
        )
}