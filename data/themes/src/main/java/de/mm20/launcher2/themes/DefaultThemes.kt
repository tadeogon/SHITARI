package de.mm20.launcher2.themes

import java.util.UUID


val DefaultThemeId = UUID(0L, 0L)

val HighContrastThemeId = UUID(0L, 2L)
val BlackAndWhiteThemeId = UUID(0L, 1L)
val SystemAccentThemeId = UUID(0L, 3L)

/** Temas de tinta con acento propio: no cambiar el orden, el id queda guardado en los ajustes. */
internal fun inkAccentThemeId(index: Int) = UUID(0L, 0x100L + index)

val ExtraRoundShapesId = UUID(0L, 1L)
val CutShapesId = UUID(0L, 2L)
val RectShapesId = UUID(0L, 3L)

val SemiTransparentId = UUID(0L, 1L)

val SystemFontId = UUID(0L, 1L)
val MonospaceId = UUID(0L, 2L)
val SerifId = UUID(0L, 3L)
val RoundedTypographyId = UUID(0L, 4L)