package de.mm20.launcher2.ui.launcher.widgets.weather

import android.content.Context
import android.content.Intent
import android.icu.util.LocaleData
import android.icu.util.ULocale
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.mm20.launcher2.ktx.isAtLeastApiLevel
import de.mm20.launcher2.permissions.PermissionGroup
import de.mm20.launcher2.permissions.PermissionsManager
import de.mm20.launcher2.preferences.MeasurementSystem
import de.mm20.launcher2.preferences.TimeFormat
import de.mm20.launcher2.preferences.weather.WeatherSettings
import de.mm20.launcher2.ui.settings.SettingsActivity
import de.mm20.launcher2.weather.DailyForecast
import de.mm20.launcher2.weather.Forecast
import de.mm20.launcher2.weather.WeatherRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class WeatherWidgetVM : ViewModel(), KoinComponent {
    private val weatherRepository: WeatherRepository by inject()
    private val weatherSettings: WeatherSettings by inject()

    private val permissionsManager: PermissionsManager by inject()

    /** Pronóstico agrupado por día. */
    var days by mutableStateOf<List<DailyForecast>>(emptyList())
        private set

    private var now by mutableLongStateOf(System.currentTimeMillis())

    /** Comienzo del día elegido, o null si se está mirando hoy. */
    private var pickedDay by mutableStateOf<Long?>(null)

    private val today: Int by derivedStateOf {
        days.indexOfLast { it.timestamp <= now }.coerceAtLeast(0)
    }

    /** Días para elegir, desde hoy. */
    val upcomingDays: List<DailyForecast> by derivedStateOf { days.drop(today) }

    val selectedDay: DailyForecast? by derivedStateOf {
        days.find { it.timestamp == pickedDay } ?: days.getOrNull(today)
    }

    val isToday: Boolean by derivedStateOf { selectedDay == days.getOrNull(today) }

    /** Pronóstico del momento actual. */
    val current: Forecast? by derivedStateOf {
        val all = days.flatMap { it.hourlyForecasts }
        all.lastOrNull { it.timestamp <= now } ?: all.firstOrNull()
    }

    /**
     * Lo que muestra la curva: las próximas 24 horas, o el día elegido entero.
     */
    val hours: List<Forecast> by derivedStateOf {
        val all = days.flatMap { it.hourlyForecasts }
        if (isToday) {
            val from = all.indexOfLast { it.timestamp <= now }.coerceAtLeast(0)
            val start = all.getOrNull(from)?.timestamp ?: 0L
            all.drop(from).takeWhile { it.timestamp <= start + DayMillis }
        } else {
            selectedDay?.hourlyForecasts.orEmpty()
        }
    }

    init {
        viewModelScope.launch {
            weatherRepository.getDailyForecasts().collectLatest {
                days = it
                selectNow()
            }
        }
    }

    fun selectDay(day: DailyForecast) {
        pickedDay = day.timestamp.takeIf { day != days.getOrNull(today) }
    }

    fun selectNow() {
        now = System.currentTimeMillis()
        pickedDay = null
    }

    val hasLocationPermission = permissionsManager.hasPermission(PermissionGroup.Location)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)

    fun requestLocationPermission(context: AppCompatActivity) {
        permissionsManager.requestPermission(context, PermissionGroup.Location)
    }

    val autoLocation = weatherSettings.autoLocation
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)

    fun openSettings(context: Context) {
        context.startActivity(
            Intent(context, SettingsActivity::class.java).apply {
                putExtra(SettingsActivity.EXTRA_ROUTE, SettingsActivity.ROUTE_WEATHER_INTEGRATION)
            }
        )
    }

    val isProviderAvailable: Flow<Boolean> = weatherRepository.getActiveProvider().map {
        it != null
    }
}

private const val DayMillis = 24 * 60 * 60 * 1000L
