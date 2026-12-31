package de.mm20.launcher2.ui.launcher.widgets.weather

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.text.format.DateUtils
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityOptionsCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.mm20.launcher2.ktx.tryStartActivity
import de.mm20.launcher2.preferences.MeasurementSystem
import de.mm20.launcher2.preferences.TimeFormat
import de.mm20.launcher2.ui.R
import de.mm20.launcher2.ui.common.WeatherLocationSearchDialog
import de.mm20.launcher2.ui.component.Banner
import de.mm20.launcher2.ui.component.Button
import de.mm20.launcher2.ui.component.MissingPermissionBanner
import de.mm20.launcher2.ui.component.OutlinedButton
import de.mm20.launcher2.ui.component.weather.WeatherGlyph
import de.mm20.launcher2.ui.locals.LocalMeasurementSystem
import de.mm20.launcher2.ui.locals.LocalTimeFormat
import de.mm20.launcher2.ui.utils.formatPercent
import de.mm20.launcher2.ui.utils.formatPrecipitation
import de.mm20.launcher2.ui.utils.formatTemperature
import de.mm20.launcher2.ui.utils.formatWindSpeed
import de.mm20.launcher2.ui.utils.isTwentyFourHours
import de.mm20.launcher2.weather.DailyForecast
import de.mm20.launcher2.weather.Forecast
import de.mm20.launcher2.widgets.WeatherWidget
import java.time.Instant
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun WeatherWidget(widget: WeatherWidget) {
    val viewModel: WeatherWidgetVM = viewModel(key = "weather-widget-${widget.id}")
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(Unit) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.selectNow()
        }
    }

    val isProviderAvailable by viewModel.isProviderAvailable.collectAsStateWithLifecycle(true)
    var showLocationDialog by remember { mutableStateOf(false) }

    WeatherLocationSearchDialog(
        expanded = showLocationDialog,
        onDismissRequest = { showLocationDialog = false }
    )

    Column {
        if (!isProviderAvailable) {
            Banner(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                text = stringResource(R.string.weather_widget_no_provider),
                icon = R.drawable.error_24px,
                primaryAction = {
                    Button(
                        onClick = { viewModel.openSettings(context) },
                        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                    ) {
                        Text(stringResource(R.string.settings))
                    }
                }
            )
        }

        val current = viewModel.current
        val day = viewModel.selectedDay
        if (current == null || day == null) {
            val hasPermission by viewModel.hasLocationPermission.collectAsState()
            val autoLocation by viewModel.autoLocation.collectAsState()
            AnimatedVisibility(hasPermission == false && autoLocation == true) {
                MissingPermissionBanner(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .padding(top = 16.dp),
                    text = stringResource(id = R.string.missing_permission_auto_location),
                    onClick = {
                        viewModel.requestLocationPermission(context as AppCompatActivity)
                    },
                    secondaryAction = {
                        OutlinedButton(onClick = { showLocationDialog = true }) {
                            Text(stringResource(R.string.weather_widget_set_location))
                        }
                    }
                )
            }
            NoData()
            return@Column
        }

        val hours = viewModel.hours
        val isToday = viewModel.isToday
        var scrubbed by remember(hours) { mutableStateOf<Int?>(null) }
        val scrubbedHour = scrubbed?.let { hours.getOrNull(it) }

        WeatherHeadline(
            shown = scrubbedHour ?: if (isToday) current else day.representative(),
            day = day,
            hours = hours,
            moment = when {
                scrubbedHour != null -> Moment.Hour
                isToday -> Moment.Now
                else -> Moment.Day
            },
            showDetails = widget.config.showDetails,
        )

        if (widget.config.showForecast) {
            WeatherTimeline(
                hours = hours,
                marked = scrubbed ?: if (isToday) 0 else null,
                startsNow = isToday,
                twentyFourHours = LocalTimeFormat.current.isTwentyFourHours(context),
                measurementSystem = LocalMeasurementSystem.current,
                onScrub = { scrubbed = it },
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp),
            )
            if (widget.config.showDays && viewModel.upcomingDays.size > 1) {
                WeatherDays(
                    days = viewModel.upcomingDays,
                    selected = day,
                    onSelect = { viewModel.selectDay(it) },
                    modifier = Modifier.padding(top = 14.dp),
                )
            }
        }

        WeatherSource(current)
    }
}

/** De qué momento habla el título. */
private enum class Moment { Now, Hour, Day }

/** La hora que mejor cuenta cómo va a estar el día. */
private fun DailyForecast.representative(): Forecast {
    val hour = hourlyForecasts.firstOrNull { it.icon == icon && !it.night }
        ?: hourlyForecasts.firstOrNull { it.icon == icon }
        ?: hourlyForecasts[hourlyForecasts.size / 2]
    return hour.copy(temperature = maxTemp, night = false)
}

@Composable
private fun WeatherHeadline(
    shown: Forecast,
    day: DailyForecast,
    hours: List<Forecast>,
    moment: Moment,
    showDetails: Boolean,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val view = LocalView.current
    val measurementSystem = LocalMeasurementSystem.current
    val timeFormat = LocalTimeFormat.current

    val weatherApp = remember {
        context.packageManager.resolveActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_WEATHER), 0
        )?.activityInfo?.let { ComponentName(it.packageName, it.name) }
    }
    var bounds by remember { mutableStateOf(Rect.Zero) }

    val title = when (moment) {
        Moment.Now -> stringResource(R.string.weather_condition_in, shown.condition, shown.location)
        Moment.Hour -> resources.getQuantityString(
            R.plurals.weather_condition_at,
            clockHour(shown.timestamp, timeFormat.isTwentyFourHours(context)),
            shown.condition,
            formatTime(context, shown.timestamp, timeFormat),
        )

        Moment.Day -> stringResource(
            R.string.weather_condition_on,
            shown.condition,
            weekday(shown.timestamp, TextStyle.FULL),
        )
    }
    val range = stringResource(
        R.string.weather_high_low,
        formatTemperature(context, day.maxTemp.toFloat(), measurementSystem),
        formatTemperature(context, day.minTemp.toFloat(), measurementSystem),
    )
    val outlook = if (moment == Moment.Now) {
        rainOutlook(resources, context, hours, timeFormat)
    } else null
    val details = if (showDetails) {
        details(resources, context, shown, measurementSystem)
    } else null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onPlaced { bounds = it.boundsInRoot() }
            .clickable(enabled = weatherApp != null) {
                context.tryStartActivity(
                    Intent(Intent.ACTION_MAIN)
                        .setComponent(weatherApp)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    ActivityOptionsCompat.makeClipRevealAnimation(
                        view,
                        bounds.left.toInt(),
                        bounds.top.toInt(),
                        bounds.width.toInt(),
                        bounds.height.toInt()
                    ).toBundle()
                )
            }
            .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatTemperature(context, shown.temperature.toFloat(), measurementSystem),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 76.sp,
                    lineHeight = 64.sp,
                    fontWeight = FontWeight(400),
                    letterSpacing = (-2).sp,
                    lineHeightStyle = LineHeightStyle(
                        LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None
                    ),
                ),
                maxLines = 1,
                // El número tiene aire a la izquierda; así la tinta queda en línea con el texto.
                modifier = Modifier
                    .weight(1f)
                    .offset(x = (-4).dp),
            )
            Crossfade(
                shown.icon to shown.night,
                animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
            ) { (icon, night) ->
                WeatherGlyph(icon = icon, night = night, size = 68.dp)
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight(600)),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
                    )
        if (outlook != null) {
            Text(
                text = outlook,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
        Text(
            text = range,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 3.dp),
        )
        if (details != null) {
            Text(
                text = details,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 1.dp),
            )
        }
    }
}

@Composable
private fun WeatherDays(
    days: List<DailyForecast>,
    selected: DailyForecast,
    onSelect: (DailyForecast) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val measurementSystem = LocalMeasurementSystem.current
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val visible = minOf(days.size, (maxWidth / 66.dp).toInt().coerceAtLeast(3))
        // Si hay más días que lugar, el que sigue asoma por el borde.
        val cell = (maxWidth - 16.dp) / if (days.size > visible) visible + 0.35f else visible.toFloat()
        LazyRow(contentPadding = PaddingValues(horizontal = 8.dp)) {
            items(days, key = { it.timestamp }) { day ->
                val isSelected = day == selected
                val high = formatTemperature(context, day.maxTemp.toFloat(), measurementSystem)
                val low = formatTemperature(context, day.minTemp.toFloat(), measurementSystem)
                val description = "${weekday(day.timestamp, TextStyle.FULL)}. " +
                        stringResource(R.string.weather_high_low, high, low)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .width(cell)
                        .clip(MaterialTheme.shapes.small)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                            else Color.Transparent
                        )
                        .selectable(isSelected, role = Role.Tab) { onSelect(day) }
                        .semantics { contentDescription = description }
                        .padding(vertical = 10.dp)
                ) {
                    Text(
                        text = if (day == days.first()) stringResource(R.string.date_today)
                        else weekday(day.timestamp, TextStyle.SHORT).trimEnd('.')
                            .replaceFirstChar { it.titlecase() },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    WeatherGlyph(icon = day.icon, night = false, size = 26.dp)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(high, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        Text(
                            low,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherSource(forecast: Forecast) {
    val context = LocalContext.current
    Text(
        text = stringResource(
            R.string.weather_source,
            forecast.provider,
            formatTime(context, forecast.updateTime, LocalTimeFormat.current),
        ),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .clickable(enabled = forecast.providerUrl.isNotBlank()) {
                context.tryStartActivity(
                    Intent(Intent.ACTION_VIEW, forecast.providerUrl.toUri())
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 16.dp),
    )
}

/** "Lluvia probable desde las 16", o cuándo afloja si ya está lloviendo. */
private fun rainOutlook(
    resources: Resources,
    context: Context,
    hours: List<Forecast>,
    timeFormat: TimeFormat,
): String? {
    if (hours.isEmpty()) return null
    fun wet(forecast: Forecast) = forecast.rainChance >= 45
    val raining = wet(hours.first())
    val change = hours.firstOrNull { wet(it) != raining } ?: return null
    return resources.getQuantityString(
        if (raining) R.plurals.weather_rain_until else R.plurals.weather_rain_from,
        clockHour(change.timestamp, timeFormat.isTwentyFourHours(context)),
        formatTime(context, change.timestamp, timeFormat),
    )
}

/** Lluvia, viento, humedad y UV en una frase; solo lo que vale la pena mencionar. */
private fun details(
    resources: Resources,
    context: Context,
    forecast: Forecast,
    measurementSystem: MeasurementSystem,
): String? {
    val parts = buildList {
        val chance = forecast.precipProbability
        val amount = forecast.precipitation?.takeIf { it >= 0.1 }?.let {
            formatPrecipitation(context, it.toFloat(), measurementSystem)
        }
        if (chance != null && chance >= 20) {
            val percent = formatPercent(chance.toFloat())
            add(
                if (amount != null) resources.getString(
                    R.string.weather_detail_rain_amount, percent, amount
                ) else resources.getString(R.string.weather_detail_rain, percent)
            )
        } else if (amount != null) {
            add(resources.getString(R.string.weather_detail_rain, amount))
        }
        val wind = forecast.windSpeed
        if (wind != null && wind >= 3) {
            val speed = formatWindSpeed(context, wind.toFloat(), measurementSystem)
            val direction = forecast.windDirection
            add(
                if (direction != null) resources.getString(
                    R.string.weather_detail_wind_from,
                    resources.getString(windName(direction)).lowercase(),
                    speed,
                ) else resources.getString(R.string.weather_detail_wind, speed)
            )
        }
        forecast.humidity?.let {
            add(resources.getString(R.string.weather_detail_humidity, formatPercent(it.toFloat())))
        }
        forecast.uvIndex?.takeIf { it >= 3 && !forecast.night }?.let {
            add(resources.getString(R.string.uv_index, it.roundToInt()))
        }
    }
    if (parts.isEmpty()) return null
    return parts.joinToString(", ").replaceFirstChar { it.titlecase() }
}

/** De dónde viene el viento, en ocho rumbos: "viento norte" se entiende, "nornordeste" no tanto. */
private fun windName(degrees: Double): Int = when (((degrees / 45).roundToInt() % 8 + 8) % 8) {
    1 -> R.string.wind_north_east
    2 -> R.string.wind_east
    3 -> R.string.wind_south_east
    4 -> R.string.wind_south
    5 -> R.string.wind_south_west
    6 -> R.string.wind_west
    7 -> R.string.wind_north_west
    else -> R.string.wind_north
}

private fun weekday(timestamp: Long, style: TextStyle): String =
    Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).dayOfWeek
        .getDisplayName(style, Locale.getDefault())

/** El número de la hora tal como se lee: decide entre "a la 1" y "a las 2". */
private fun clockHour(timestamp: Long, twentyFourHours: Boolean): Int {
    val hour = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).hour
    return if (twentyFourHours) hour else (hour + 11) % 12 + 1
}

private fun formatTime(context: Context, timestamp: Long, timeFormat: TimeFormat): String {
    val flag = when (timeFormat) {
        TimeFormat.TwelveHour -> DateUtils.FORMAT_12HOUR
        TimeFormat.TwentyFourHour -> DateUtils.FORMAT_24HOUR
        else -> 0
    }
    return DateUtils.formatDateTime(context, timestamp, DateUtils.FORMAT_SHOW_TIME or flag)
}

@Composable
private fun NoData() {
    Row(
        modifier = Modifier.padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.light_mode_24px),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = stringResource(R.string.weather_no_data),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
