package de.mm20.launcher2.ui.launcher.widgets.clock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.mm20.launcher2.preferences.ClockProgress
import de.mm20.launcher2.ui.R
import de.mm20.launcher2.ui.base.LocalTime
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

/**
 * Barra fina que muestra cuánto pasó del día, la semana, el mes o el año.
 */
@Composable
fun ClockProgressBar(
    mode: ClockProgress,
    modifier: Modifier = Modifier,
) {
    if (mode == ClockProgress.Off) return
    val time = LocalTime.current
    val fraction = progressFraction(mode, time)
    val color = LocalContentColor.current
    val label = when (mode) {
        ClockProgress.Day -> stringResource(R.string.clock_progress_day_label)
        ClockProgress.Week -> stringResource(R.string.clock_progress_week_label)
        ClockProgress.Month -> stringResource(R.string.clock_progress_month_label)
        else -> stringResource(R.string.clock_progress_year_label)
    }
    Column(modifier = modifier.width(220.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color.copy(alpha = color.alpha * 0.25f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color.copy(alpha = color.alpha * 0.8f),
            )
            Text(
                text = "${(fraction * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = color.copy(alpha = color.alpha * 0.8f),
            )
        }
    }
}

private fun progressFraction(mode: ClockProgress, time: Long): Float {
    val zone = ZoneId.systemDefault()
    val now = Instant.ofEpochMilli(time).atZone(zone)
    val today = now.toLocalDate()
    val (start, end) = when (mode) {
        ClockProgress.Day -> today.atStartOfDay(zone) to today.plusDays(1).atStartOfDay(zone)
        ClockProgress.Week -> {
            val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            monday.atStartOfDay(zone) to monday.plusWeeks(1).atStartOfDay(zone)
        }

        ClockProgress.Month -> {
            val first = today.withDayOfMonth(1)
            first.atStartOfDay(zone) to first.plusMonths(1).atStartOfDay(zone)
        }

        else -> {
            val first = today.withDayOfYear(1)
            first.atStartOfDay(zone) to first.plusYears(1).atStartOfDay(zone)
        }
    }
    val total = (end.toInstant().toEpochMilli() - start.toInstant().toEpochMilli()).toFloat()
    val passed = (time - start.toInstant().toEpochMilli()).toFloat()
    return (passed / total).coerceIn(0f, 1f)
}
