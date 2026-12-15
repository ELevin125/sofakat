package app.sofakat.launcher.weather

/** The weather icons. Clear and partly cloudy have night versions; the rest look the same at night. */
enum class WeatherIcon {
    CLEAR_DAY, CLEAR_NIGHT, PARTLY_CLOUDY_DAY, PARTLY_CLOUDY_NIGHT, CLOUDY,
    FOG, DRIZZLE, RAIN, SNOW, STORM,
}

data class Condition(val words: String, val icon: WeatherIcon)

/**
 * Open-Meteo reports WMO weather codes (https://open-meteo.com/en/docs, "WMO Weather
 * interpretation codes"). Words are kept short: the card's text column is about 100 dp wide.
 */
fun conditionOf(code: Int, isDay: Boolean): Condition {
    val clear = if (isDay) WeatherIcon.CLEAR_DAY else WeatherIcon.CLEAR_NIGHT
    val partly = if (isDay) WeatherIcon.PARTLY_CLOUDY_DAY else WeatherIcon.PARTLY_CLOUDY_NIGHT
    return when (code) {
        0 -> Condition("Clear", clear)
        1 -> Condition("Mostly clear", partly)
        2 -> Condition("Partly cloudy", partly)
        3 -> Condition("Cloudy", WeatherIcon.CLOUDY)
        45, 48 -> Condition("Fog", WeatherIcon.FOG)
        51, 53, 55 -> Condition("Drizzle", WeatherIcon.DRIZZLE)
        56, 57 -> Condition("Icy drizzle", WeatherIcon.DRIZZLE)
        61 -> Condition("Light rain", WeatherIcon.RAIN)
        63 -> Condition("Rain", WeatherIcon.RAIN)
        65 -> Condition("Heavy rain", WeatherIcon.RAIN)
        66, 67 -> Condition("Icy rain", WeatherIcon.RAIN)
        71, 73, 75, 77 -> Condition("Snow", WeatherIcon.SNOW)
        80, 81, 82 -> Condition("Showers", WeatherIcon.RAIN)
        85, 86 -> Condition("Snow showers", WeatherIcon.SNOW)
        95, 96, 99 -> Condition("Thunderstorm", WeatherIcon.STORM)
        else -> Condition("", WeatherIcon.CLOUDY)
    }
}
