package de.mm20.launcher2.ui.launcher.widgets.calendar

import android.content.Context
import android.icu.text.DateFormat
import android.icu.util.Calendar
import android.icu.util.ULocale
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import de.mm20.launcher2.ui.component.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.mm20.launcher2.Quintuple
import de.mm20.launcher2.ui.R
import de.mm20.launcher2.ui.component.MissingPermissionBanner
import de.mm20.launcher2.ui.component.TextButton
import de.mm20.launcher2.ui.component.Tooltip
import de.mm20.launcher2.ui.launcher.search.common.list.SearchResultList
import de.mm20.launcher2.ui.locals.LocalCalendarSystems
import de.mm20.launcher2.widgets.CalendarWidget
import java.sql.Date
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CalendarWidget(
    widget: CalendarWidget,
) {
    val viewModel: CalendarWidgetVM = viewModel(key = "calendar-widget-${widget.id}")
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val selectedDate by viewModel.selectedDate

    LaunchedEffect(null) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.onActive()
        }
    }

    LaunchedEffect(widget) {
        viewModel.updateWidget(widget)
    }

    val events by viewModel.calendarEvents
    val nextEvents by viewModel.nextEvents
    val runningEvents by viewModel.hiddenPastEvents
    val runningTasks by viewModel.hiddenRunningTasks
    val hasPermission by viewModel.hasPermission.collectAsState()
    val pinnedEvents by viewModel.pinnedCalendarEvents.collectAsState()

    Column {
        if (hasPermission == false) {
            MissingPermissionBanner(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp),
                text = stringResource(R.string.missing_permission_calendar_widget),
                onClick = { viewModel.requestCalendarPermission(context as AppCompatActivity) }
            )
        }
        Row(modifier = Modifier.padding(start = 8.dp, end = 12.dp, top = 12.dp)) {
            BigDay(
                day = selectedDate,
                onClick = { viewModel.openCalendarApp(context) },
            )
            AnimatedContent(
                Quintuple(
                    selectedDate,
                    events,
                    runningEvents,
                    runningTasks,
                    nextEvents
                ),
                transitionSpec = {
                    val direction = targetState.first.compareTo(initialState.first).coerceIn(-1, 1)
                    val enter = fadeIn() + slideInHorizontally { it / 5 * direction }
                    val exit = fadeOut() + slideOutHorizontally { -it / 5 * direction }
                    enter togetherWith exit
                },
                modifier = Modifier.weight(1f),
            ) { (_, events, runningEvents, runningTasks, nextEvents) ->
                Column {
                    if (events.isEmpty() && hasPermission == true) {
                        Info(text = stringResource(R.string.calendar_widget_no_events))
                    }
                    SearchResultList(events, modifier = Modifier.fillMaxWidth())
                    if (runningEvents > 0) {
                        Info(
                            text = pluralStringResource(
                                R.plurals.calendar_widget_running_events,
                                runningEvents,
                                runningEvents
                            ),
                            onClick = { viewModel.showAllEvents() },
                        )
                    }
                    if (runningTasks > 0) {
                        Info(
                            text = pluralStringResource(
                                R.plurals.calendar_widget_running_tasks,
                                runningTasks,
                                runningTasks
                            ),
                            onClick = { viewModel.showAllTasks() },
                        )
                    }
                    if (nextEvents.isNotEmpty()) {
                        ListTitle(stringResource(R.string.calendar_widget_next_events))
                        SearchResultList(nextEvents, modifier = Modifier.fillMaxWidth())
                    }
                    if (pinnedEvents.isNotEmpty()) {
                        ListTitle(stringResource(R.string.calendar_widget_pinned_events))
                        SearchResultList(pinnedEvents, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, bottom = 6.dp),
        ) {
            Box(Modifier.width(DayColumn), contentAlignment = Alignment.Center) {
                Tooltip(stringResource(R.string.calendar_widget_create_event)) {
                    IconButton(onClick = { viewModel.createEvent(context) }) {
                        Icon(
                            painter = painterResource(R.drawable.add_24px),
                            contentDescription = stringResource(R.string.calendar_widget_create_event)
                        )
                    }
                }
            }
            val dates = viewModel.availableDates
            val index = dates.indexOf(selectedDate)
            Spacer(Modifier.weight(1f))
            dates.getOrNull(index - 1)?.let {
                DayLink(it, forward = false) { viewModel.previousDay() }
            }
            dates.getOrNull(index + 1)?.let {
                DayLink(it, forward = true) { viewModel.nextDay() }
            }
        }
    }
}

/** El día elegido, en grande. Al tocarlo se abre el calendario en ese día. */
@Composable
private fun BigDay(day: LocalDate, onClick: () -> Unit) {
    val label = stringResource(R.string.calendar_widget_open_calendar)
    val locale = Locale.getDefault()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(DayColumn)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClickLabel = label, onClick = onClick)
            .padding(vertical = 6.dp)
    ) {
        Text(
            text = day.dayOfMonth.toString(),
            style = MaterialTheme.typography.displayMedium.copy(
                fontSize = 46.sp, lineHeight = 48.sp,
            ),
        )
        Text(
            text = day.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
                .replaceFirstChar { it.titlecase(locale) },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        if (day.month != LocalDate.now().month) {
            Text(
                text = day.month.getDisplayName(TextStyle.FULL_STANDALONE, locale)
                    .replaceFirstChar { it.titlecase(locale) },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

/** El día anterior o el siguiente que tiene algo, por su nombre. */
@Composable
private fun DayLink(day: LocalDate, forward: Boolean, onClick: () -> Unit) {
    val text = formatDay(LocalContext.current, day, LocalCalendarSystems.current[0]!!)
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 10.dp),
        colors = ButtonDefaults.textButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
    ) {
        if (!forward) Icon(painterResource(R.drawable.chevron_backward_24px), null, Modifier.size(20.dp))
        Text(text, maxLines = 1, style = MaterialTheme.typography.labelMedium)
        if (forward) Icon(painterResource(R.drawable.chevron_forward_24px), null, Modifier.size(20.dp))
    }
}

@Composable
private fun ListTitle(text: String) {
    Text(
        text,
        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 2.dp),
        style = MaterialTheme.typography.titleSmall,
    )
}

private val DayColumn = 80.dp

@Composable
private fun Info(
    text: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(enabled = onClick != null, onClick = { onClick?.invoke() })
            .padding(horizontal = 8.dp, vertical = 14.dp)
    )
}


private fun formatDay(context: Context, day: LocalDate, calendar: Calendar): String {
    val today = LocalDate.now()
    return when {
        today == day -> context.getString(R.string.date_today)
        today.plusDays(1) == day -> context.getString(R.string.date_tomorrow)
        else -> DateFormat.getInstanceForSkeleton(
            calendar,
            "E MMM d",
            ULocale.getDefault(),
        ).format(Date.from(day.atStartOfDay(ZoneId.systemDefault()).toInstant()))
    }
}