package de.mm20.launcher2.ui.launcher.widgets.clock.parts

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.mm20.launcher2.preferences.ClockWidgetHorizontalAlignment

/** De qué lado está el reloj, para que lo que va debajo arranque en el mismo borde. */
val LocalClockAlignment = compositionLocalOf { ClockWidgetHorizontalAlignment.Center }

val ClockWidgetHorizontalAlignment.horizontal: Alignment.Horizontal
    get() = when (this) {
        ClockWidgetHorizontalAlignment.Start -> Alignment.Start
        ClockWidgetHorizontalAlignment.End -> Alignment.End
        else -> Alignment.CenterHorizontally
    }

/**
 * El renglón debajo de la hora: la fecha, la alarma, la batería. Sin fondo ni margen propio, así
 * el texto queda alineado con los números.
 */
@Composable
fun ClockLine(
    text: String,
    detail: String? = null,
    @DrawableRes icon: Int? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClick,
                    )
                } else Modifier
            )
            .heightIn(min = 48.dp)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (icon != null) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = MaterialTheme.typography.titleMedium.fontFamily,
                fontWeight = MaterialTheme.typography.titleMedium.fontWeight,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (detail != null) {
            Text(
                text = detail,
                style = MaterialTheme.typography.titleMedium,
                color = LocalContentColor.current.copy(alpha = LocalContentColor.current.alpha * 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
