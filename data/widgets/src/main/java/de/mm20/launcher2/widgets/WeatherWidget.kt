package de.mm20.launcher2.widgets

import android.content.Context
import de.mm20.launcher2.database.entities.PartialWidgetEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.UUID


@Serializable
data class WeatherWidgetConfig(
    /** Curva de temperatura de las próximas horas. */
    val showForecast: Boolean = true,
    /** Fila con los próximos días. */
    val showDays: Boolean = true,
    /** Viento, humedad y UV en palabras. */
    val showDetails: Boolean = true,
)

data class WeatherWidget(
    override val id: UUID,
    val config: WeatherWidgetConfig = WeatherWidgetConfig(),
) : Widget() {

    override fun toDatabaseEntity(): PartialWidgetEntity {
        return PartialWidgetEntity(
            id = id,
            type = Type,
            config = Json.encodeToString(config),
        )
    }

    override fun getLabel(context: Context): String {
        return context.getString(R.string.widget_name_weather)
    }

    companion object {
        const val Type = "weather"
    }
}