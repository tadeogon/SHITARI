package de.mm20.launcher2.ui.component.preferences

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Slider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import de.mm20.launcher2.ui.component.rememberSyncedSliderState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import java.text.DecimalFormat
import kotlin.math.floor
import kotlin.math.log
import kotlin.math.roundToInt

@Composable
fun SliderPreference(
    title: String,
    @DrawableRes icon: Int? = null,
    iconPadding: Boolean = icon != null,
    value: Float,
    min: Float = 0f,
    max: Float = 1f,
    step: Float? = null,
    onValueChanged: (Float) -> Unit,
    enabled: Boolean = true,
    label: (@Composable (Float) -> Unit)? = null
) {
    val sliderState = rememberSyncedSliderState(
        value = value,
        trackRange = min..max,
        steps = step?.let { ((max - min) / it).toInt() - 1 } ?: 0,
    )
    PreferenceRow {
        Row(
            modifier = Modifier
                .padding(horizontal = PreferencePadding)
                .padding(top = 13.dp, bottom = 5.dp)
                .alpha(if (enabled) 1f else 0.38f),
        ) {
            if (icon != null || iconPadding) {
                Box(
                    modifier = Modifier.width(PreferenceIconSlot),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (icon != null) {
                        Icon(
                            painter = painterResource(icon),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        modifier = Modifier.weight(1f),
                        text = title,
                        style = MaterialTheme.typography.titleMedium
                    )
                    CompositionLocalProvider(
                        LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant
                    ) {
                        if (label != null) {
                            label(sliderState.value)
                        } else {
                            val decimalPlaces = -log(step ?: 0.01f, 10f)
                            val format = remember {
                                DecimalFormat().apply {
                                    maximumFractionDigits = floor(decimalPlaces).toInt()
                                    minimumFractionDigits = 0
                                }
                            }
                            SliderValue(format.format(sliderState.value))
                        }
                    }
                }
                Slider(
                    enabled = enabled,
                    state = sliderState,
                    onValueChange = {
                        sliderState.value = it
                    },
                    onValueChangeFinished = {
                        onValueChanged(sliderState.value)
                    },
                )
            }
        }
    }
}

/** Valor actual de un [SliderPreference], a la derecha del título. */
@Composable
fun SliderValue(text: String) {
    Text(
        modifier = Modifier.padding(start = 16.dp),
        text = text,
        style = MaterialTheme.typography.titleMedium,
        maxLines = 1,
    )
}

@Composable
fun SliderPreference(
    title: String,
    @DrawableRes icon: Int? = null,
    value: Int,
    min: Int = 0,
    max: Int = 100,
    step: Int = 1,
    onValueChanged: (Int) -> Unit,
    enabled: Boolean = true,
    label: (@Composable (Int) -> Unit)? = null
) {
    SliderPreference(
        title = title,
        icon = icon,
        value = value.toFloat(),
        enabled = enabled,
        min = min.toFloat(),
        max = max.toFloat(),
        step = step.toFloat(),
        onValueChanged = {
            onValueChanged(it.roundToInt())
        },
        label = if (label == null) null else {
            { label(it.roundToInt()) }
        }
    )
}

@Composable
inline fun <reified T: Enum<T>> SliderPreference(
    title: String,
    @DrawableRes icon: Int? = null,
    value: T,
    enabled: Boolean = true,
    labels: List<EnumLocalization<T>>? = null,
    crossinline onValueChanged: (T) -> Unit
) {
    val values = labels?.map { it.value }?.toTypedArray() ?: enumValues()
    SliderPreference(
        title = title,
        icon = icon,
        value = values.indexOf(value),
        min = 0,
        max = values.size - 1,
        step = 1,
        onValueChanged = {
            onValueChanged(values[it])
        },
        enabled = enabled,
        label = if (labels == null) null else {
            {
                val idx = labels.indexOfFirst { l -> l.value == values[it] }
                SliderValue(if (idx != -1) labels[idx].label else "")
            }
        }
    )
}

typealias EnumLocalization<T> = ListPreferenceItem<T>
