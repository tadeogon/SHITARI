package de.mm20.launcher2.themes.typography

/*
 * "brand" es la voz de SHITARI: la misma letra, un poco más ancha y firme. Se usa en la hora, los
 * títulos de pantalla y los títulos de sección. "plain" es para todo lo que se lee o se toca.
 */
val DefaultTextStyles = TextStyles(
    displayLarge = TextStyle(
        fontFamily = "brand",
        fontSize = 56,
        fontWeight = FontWeight.Absolute(500),
        lineHeight = 60,
        letterSpacing = -0.6f
    ),
    displayMedium = TextStyle(
        fontFamily = "brand",
        fontSize = 44,
        fontWeight = FontWeight.Absolute(500),
        lineHeight = 48,
        letterSpacing = -0.4f
    ),
    displaySmall = TextStyle(
        fontFamily = "brand",
        fontSize = 36,
        fontWeight = FontWeight.Absolute(550),
        lineHeight = 42,
        letterSpacing = -0.3f
    ),
    headlineLarge = TextStyle(
        fontFamily = "brand",
        fontSize = 32,
        fontWeight = FontWeight.Absolute(600),
        lineHeight = 38,
        letterSpacing = -0.3f
    ),
    headlineMedium = TextStyle(
        fontFamily = "brand",
        fontSize = 28,
        fontWeight = FontWeight.Absolute(600),
        lineHeight = 34,
        letterSpacing = -0.2f
    ),
    headlineSmall = TextStyle(
        fontFamily = "brand",
        fontSize = 23,
        fontWeight = FontWeight.Absolute(600),
        lineHeight = 30,
        letterSpacing = -0.1f
    ),
    titleLarge = TextStyle(
        fontFamily = "brand",
        fontSize = 20,
        fontWeight = FontWeight.Absolute(600),
        lineHeight = 26,
        letterSpacing = 0.0f
    ),
    titleMedium = TextStyle(
        fontFamily = "plain",
        fontSize = 17,
        fontWeight = FontWeight.Absolute(500),
        lineHeight = 22,
        letterSpacing = 0.0f
    ),
    titleSmall = TextStyle(
        fontFamily = "brand",
        fontSize = 15,
        fontWeight = FontWeight.Absolute(650),
        lineHeight = 20,
        letterSpacing = 0.0f
    ),
    bodyLarge = TextStyle(
        fontFamily = "plain",
        fontSize = 17,
        fontWeight = FontWeight.Absolute(400),
        lineHeight = 24,
        letterSpacing = 0.0f
    ),
    bodyMedium = TextStyle(
        fontFamily = "plain",
        fontSize = 14,
        fontWeight = FontWeight.Absolute(400),
        lineHeight = 19,
        letterSpacing = 0.0f
    ),
    bodySmall = TextStyle(
        fontFamily = "plain",
        fontSize = 12,
        fontWeight = FontWeight.Absolute(450),
        lineHeight = 15,
        letterSpacing = 0.0f
    ),
    labelLarge = TextStyle(
        fontFamily = "plain",
        fontSize = 15,
        fontWeight = FontWeight.Absolute(600),
        lineHeight = 20,
        letterSpacing = 0.0f
    ),
    labelMedium = TextStyle(
        fontFamily = "plain",
        fontSize = 13,
        fontWeight = FontWeight.Absolute(550),
        lineHeight = 16,
        letterSpacing = 0.0f
    ),
    labelSmall = TextStyle(
        fontFamily = "plain",
        fontSize = 11,
        fontWeight = FontWeight.Absolute(550),
        lineHeight = 14,
        letterSpacing = 0.1f
    )
)

val DefaultEmphasizedTextStyles = TextStyles(
    displayLarge = TextStyle(fontWeight = FontWeight.Relative(100)),
    displayMedium = TextStyle(fontWeight = FontWeight.Relative(100)),
    displaySmall = TextStyle(fontWeight = FontWeight.Relative(100)),
    headlineLarge = TextStyle(fontWeight = FontWeight.Relative(100)),
    headlineMedium = TextStyle(fontWeight = FontWeight.Relative(100)),
    headlineSmall = TextStyle(fontWeight = FontWeight.Relative(100)),
    titleLarge = TextStyle(fontWeight = FontWeight.Relative(100)),
    titleMedium = TextStyle(fontWeight = FontWeight.Relative(100)),
    titleSmall = TextStyle(fontWeight = FontWeight.Relative(100)),
    bodyLarge = TextStyle(fontWeight = FontWeight.Relative(100)),
    bodyMedium = TextStyle(fontWeight = FontWeight.Relative(100)),
    bodySmall = TextStyle(fontWeight = FontWeight.Relative(100)),
    labelLarge = TextStyle(fontWeight = FontWeight.Relative(200)),
    labelMedium = TextStyle(fontWeight = FontWeight.Relative(200)),
    labelSmall = TextStyle(fontWeight = FontWeight.Relative(200))
)