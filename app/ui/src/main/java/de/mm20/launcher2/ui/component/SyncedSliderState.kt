package de.mm20.launcher2.ui.component

import androidx.compose.material3.SliderState
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key

/**
 * Like [rememberSliderState], but follows [value] and [trackRange] when they change.
 * The original only uses the first ones it gets: a slider whose value is still being loaded
 * would keep showing the default instead of the saved value.
 */
@Composable
fun rememberSyncedSliderState(
    value: Float,
    trackRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
): SliderState = key(trackRange, steps) {
    val state = rememberSliderState(value = value, trackRange = trackRange, steps = steps)
    LaunchedEffect(state, value) {
        if (state.value != value) state.value = value
    }
    state
}
