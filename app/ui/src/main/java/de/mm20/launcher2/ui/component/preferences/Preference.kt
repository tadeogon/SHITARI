package de.mm20.launcher2.ui.component.preferences

import androidx.compose.foundation.layout.size
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import de.mm20.launcher2.ui.theme.card
import de.mm20.launcher2.ui.theme.launcherSurface

/** Distancia del borde al contenido de una fila de ajustes. */
internal val PreferencePadding = 20.dp

/** Lugar que ocupa el ícono, contando el espacio hasta el texto. */
internal val PreferenceIconSlot = 44.dp

/**
 * Fila de ajustes. Varias filas dentro de un [PreferenceCategory] forman un solo bloque: el bloque
 * redondea las esquinas de afuera y cada fila solo el corte con la vecina.
 */
@Composable
internal fun PreferenceRow(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.card,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .launcherSurface(MaterialTheme.shapes.extraSmall, containerColor)
            .heightIn(min = 60.dp),
        content = content,
    )
}

@Composable
fun Preference(
    title: @Composable (() -> Unit),
    summary: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    onClick: () -> Unit = {},
    controls: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.card,
) {
    PreferenceRow(
        containerColor = containerColor,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .heightIn(min = 60.dp)
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = PreferencePadding, vertical = 13.dp)
                .alpha(if (enabled) 1f else 0.38f),
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier.width(PreferenceIconSlot),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    icon()
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                ProvideTextStyle(value = MaterialTheme.typography.titleMedium) {
                    title()
                }
                if (summary != null) {
                    CompositionLocalProvider(
                        LocalTextStyle provides MaterialTheme.typography.bodyMedium,
                        LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant,
                    ) {
                        summary()
                    }
                }
            }
            if (controls != null) {
                Box(
                    modifier = Modifier.padding(start = 16.dp)
                ) {
                    controls()
                }
            }
        }
    }
}

@Composable
fun Preference(
    title: String,
    icon: @Composable (() -> Unit),
    iconPadding: Boolean = true,
    summary: String? = null,
    onClick: () -> Unit = {},
    controls: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.card,
) {
    Preference(
        title = {
            Text(text = title)
        },
        summary = if (summary != null) {
            {
                Text(text = summary)
            }
        } else null,
        icon = if (iconPadding) icon else null,
        onClick = onClick,
        controls = controls,
        enabled = enabled,
        containerColor = containerColor,
    )

}

@Composable
fun Preference(
    title: String,
    @DrawableRes icon: Int? = null,
    iconPadding: Boolean = icon != null,
    summary: String? = null,
    onClick: () -> Unit = {},
    controls: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.card,
) {
    Preference(
        title,
        icon = {
            if (icon != null) {
                Icon(
                    modifier = Modifier.size(24.dp),
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }, iconPadding, summary, onClick, controls, enabled, containerColor,
    )
}