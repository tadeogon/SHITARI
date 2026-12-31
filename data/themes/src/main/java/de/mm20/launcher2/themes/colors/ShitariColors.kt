package de.mm20.launcher2.themes.colors

/*
 * Colores de SHITARI.
 *
 * La interfaz es tinta: negro, blanco y grises apenas cálidos. El color lo ponen las apps, el
 * fondo de pantalla y el contenido (una carátula, un calendario). Ningún rol es azul, así que el
 * launcher sigue siendo negro y gris aunque el celular tenga otro color de acento.
 *
 * Cómo se usan las superficies:
 * - surface: tarjetas apoyadas sobre el fondo de pantalla (widgets, buscador).
 * - background: fondo de las pantallas completas (Ajustes, cajón de lista). Negro puro en oscuro.
 * - surfaceBright: filas y grupos apoyados sobre background.
 * - surfaceContainer / High / Highest: menús, diálogos y controles, de más bajo a más alto.
 */

private val InkLightNeutrals = ColorScheme(
    surfaceDim = color(0xFFDCDCD8),
    surface = color(0xFFFFFFFF),
    surfaceBright = color(0xFFFFFFFF),
    surfaceContainerLowest = color(0xFFFFFFFF),
    surfaceContainerLow = color(0xFFF7F7F5),
    surfaceContainer = color(0xFFF3F3F1),
    surfaceContainerHigh = color(0xFFECECE9),
    surfaceContainerHighest = color(0xFFE2E2DE),
    onSurface = color(0xFF161615),
    onSurfaceVariant = color(0xFF5C5A57),
    outline = color(0xFF858380),
    outlineVariant = color(0xFFD5D4D0),
    inverseSurface = color(0xFF262523),
    inverseOnSurface = color(0xFFF5F3F0),
    surfaceVariant = color(0xFFE8E8E5),
    surfaceTint = color(0xFFFFFFFF),
    background = color(0xFFEEEEEC),
    onBackground = color(0xFF161615),
    scrim = color(0xFF000000),
    error = color(0xFFB3261E),
    onError = color(0xFFFFFFFF),
    errorContainer = color(0xFFF9DEDA),
    onErrorContainer = color(0xFF5C1510),
)

private val InkDarkNeutrals = ColorScheme(
    surfaceDim = color(0xFF000000),
    surface = color(0xFF1A1918),
    surfaceBright = color(0xFF1C1B1A),
    surfaceContainerLowest = color(0xFF000000),
    surfaceContainerLow = color(0xFF141312),
    surfaceContainer = color(0xFF232220),
    surfaceContainerHigh = color(0xFF282725),
    surfaceContainerHighest = color(0xFF363432),
    onSurface = color(0xFFF5F3F0),
    onSurfaceVariant = color(0xFFACA9A4),
    outline = color(0xFF7D7A75),
    outlineVariant = color(0xFF3A3835),
    inverseSurface = color(0xFFF0EEEB),
    inverseOnSurface = color(0xFF1A1918),
    surfaceVariant = color(0xFF2E2C2A),
    surfaceTint = color(0xFF1A1918),
    background = color(0xFF000000),
    onBackground = color(0xFFF5F3F0),
    scrim = color(0xFF000000),
    error = color(0xFFFFB4A8),
    onError = color(0xFF5C1510),
    errorContainer = color(0xFF6B1F18),
    onErrorContainer = color(0xFFFFDAD4),
)

val ShitariLightColorScheme = InkLightNeutrals.copy(
    primary = color(0xFF161615),
    onPrimary = color(0xFFFFFFFF),
    primaryContainer = color(0xFFE2E2DE),
    onPrimaryContainer = color(0xFF161615),
    secondary = color(0xFF4A4845),
    onSecondary = color(0xFFFFFFFF),
    secondaryContainer = color(0xFFE8E8E5),
    onSecondaryContainer = color(0xFF161615),
    tertiary = color(0xFF5C5A57),
    onTertiary = color(0xFFFFFFFF),
    tertiaryContainer = color(0xFFDCDCD8),
    onTertiaryContainer = color(0xFF161615),
    inversePrimary = color(0xFFF5F3F0),
)

val ShitariDarkColorScheme = InkDarkNeutrals.copy(
    primary = color(0xFFF5F3F0),
    onPrimary = color(0xFF141312),
    primaryContainer = color(0xFF3A3835),
    onPrimaryContainer = color(0xFFF5F3F0),
    secondary = color(0xFFCFCCC7),
    onSecondary = color(0xFF1A1918),
    secondaryContainer = color(0xFF32302E),
    onSecondaryContainer = color(0xFFF5F3F0),
    tertiary = color(0xFFBDB9B3),
    onTertiary = color(0xFF1A1918),
    tertiaryContainer = color(0xFF45423F),
    onTertiaryContainer = color(0xFFF5F3F0),
    inversePrimary = color(0xFF161615),
)

/**
 * Tinta con un acento: los neutros no cambian y el acento sale de la paleta base del tema (o de la
 * paleta del celular, si el tema no trae una). El acento marca estados: activado, elegido, ahora.
 */
val InkAccentLightColorScheme = InkLightNeutrals.copy(
    primary = ColorRef(CorePaletteColor.Primary, 38),
    onPrimary = ColorRef(CorePaletteColor.Primary, 100),
    primaryContainer = ColorRef(CorePaletteColor.Primary, 90),
    onPrimaryContainer = ColorRef(CorePaletteColor.Primary, 20),
    secondary = ColorRef(CorePaletteColor.Primary, 34),
    onSecondary = ColorRef(CorePaletteColor.Primary, 100),
    secondaryContainer = ColorRef(CorePaletteColor.Secondary, 92),
    onSecondaryContainer = ColorRef(CorePaletteColor.Secondary, 15),
    tertiary = ColorRef(CorePaletteColor.Tertiary, 40),
    onTertiary = ColorRef(CorePaletteColor.Tertiary, 100),
    tertiaryContainer = ColorRef(CorePaletteColor.Tertiary, 90),
    onTertiaryContainer = ColorRef(CorePaletteColor.Tertiary, 20),
    inversePrimary = ColorRef(CorePaletteColor.Primary, 82),
)

val InkAccentDarkColorScheme = InkDarkNeutrals.copy(
    primary = ColorRef(CorePaletteColor.Primary, 82),
    onPrimary = ColorRef(CorePaletteColor.Primary, 14),
    primaryContainer = ColorRef(CorePaletteColor.Primary, 28),
    onPrimaryContainer = ColorRef(CorePaletteColor.Primary, 93),
    secondary = ColorRef(CorePaletteColor.Primary, 86),
    onSecondary = ColorRef(CorePaletteColor.Primary, 14),
    secondaryContainer = ColorRef(CorePaletteColor.Secondary, 24),
    onSecondaryContainer = ColorRef(CorePaletteColor.Secondary, 94),
    tertiary = ColorRef(CorePaletteColor.Tertiary, 82),
    onTertiary = ColorRef(CorePaletteColor.Tertiary, 14),
    tertiaryContainer = ColorRef(CorePaletteColor.Tertiary, 28),
    onTertiaryContainer = ColorRef(CorePaletteColor.Tertiary, 93),
    inversePrimary = ColorRef(CorePaletteColor.Primary, 38),
)

/** Acentos con nombre propio, tomados de Misiones. */
internal enum class InkAccent(
    val label: String,
    val primary: Long,
    val secondary: Long,
    val tertiary: Long,
) {
    Yerba("Yerba", 0xFF6F8F3A, 0xFF6F7660, 0xFF9A7B2F),
    Parana("Paraná", 0xFF12857F, 0xFF5E7673, 0xFF5C7A3E),
    Lapacho("Lapacho", 0xFFC74A8C, 0xFF85696F, 0xFFB56A3A),
    TierraColorada("Tierra colorada", 0xFFB8472A, 0xFF846B63, 0xFF9A7B2F),
    Mburucuya("Mburucuyá", 0xFF7F5BC4, 0xFF756E83, 0xFFC74A8C),
    Yatei("Yateí", 0xFFB9810F, 0xFF7E715C, 0xFF6F8F3A);

    val corePalette: CorePalette
        get() = CorePalette(
            primary = primary.toInt(),
            secondary = secondary.toInt(),
            tertiary = tertiary.toInt(),
            neutral = 0xFF7A7773.toInt(),
            neutralVariant = 0xFF7A7773.toInt(),
            error = 0xFFB3261E.toInt(),
        )
}

private fun color(value: Long) = StaticColor(value.toInt())
