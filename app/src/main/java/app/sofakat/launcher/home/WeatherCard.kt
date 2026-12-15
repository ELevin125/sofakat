package app.sofakat.launcher.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.sofakat.launcher.R
import app.sofakat.launcher.theme.Label
import app.sofakat.launcher.theme.LocalPalette
import app.sofakat.launcher.theme.Scallop
import app.sofakat.launcher.theme.color
import app.sofakat.launcher.weather.Weather
import app.sofakat.launcher.weather.WeatherIcon
import app.sofakat.launcher.weather.isShowable
import kotlinx.coroutines.delay

/** [latest], or null once it's too old to say much about now. Checked once a minute. */
@Composable
fun rememberShowableWeather(latest: Weather?): Weather? {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            now = System.currentTimeMillis()
        }
    }
    return latest?.takeIf { it.isShowable(maxOf(now, System.currentTimeMillis())) }
}

/** DESIGN.md "Weather": town, temperature, condition and today's range, with an icon on a scallop. */
@Composable
fun WeatherCard(weather: Weather, showTown: Boolean = true, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    val condition = weather.condition
    Row(
        modifier
            .size(200.dp, 122.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(palette.surfaceContainer.color)
            .padding(start = 16.dp, top = 13.dp, end = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        val secondary = palette.onSurfaceVariant.color
        Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
            // Always takes its line, so the card doesn't change shape when the name is missing.
            Label(weather.place.takeIf { showTown }.orEmpty().ifEmpty { " " }, 12.5.sp, secondary, weight = 500)
            // The font's own line is much taller than its digits, so the temperature gets a box
            // the height of the digits and spills its empty top and bottom outside it.
            Box(Modifier.height(36.dp), contentAlignment = Alignment.CenterStart) {
                Label(
                    "${weather.temperature}°",
                    44.sp,
                    palette.onPrimaryContainer.color,
                    modifier = Modifier.wrapContentHeight(unbounded = true),
                    weight = 700,
                    style = TextStyle(letterSpacing = (-0.04).em),
                )
            }
            Column {
                if (condition.words.isNotEmpty()) Label(condition.words, 12.5.sp, secondary)
                Label(weather.range, 12.5.sp, secondary)
            }
        }
        Box(
            Modifier.align(Alignment.CenterVertically).size(66.dp).clip(Scallop).background(palette.tertiaryContainer.color),
            contentAlignment = Alignment.Center,
        ) {
            TintedIcon(iconOf(condition.icon), 42.dp, palette.tertiary.color)
        }
    }
}

internal fun iconOf(icon: WeatherIcon) = when (icon) {
    WeatherIcon.CLEAR_DAY -> R.drawable.ic_weather_clear_day
    WeatherIcon.CLEAR_NIGHT -> R.drawable.ic_weather_clear_night
    WeatherIcon.PARTLY_CLOUDY_DAY -> R.drawable.ic_weather_partly_cloudy_day
    WeatherIcon.PARTLY_CLOUDY_NIGHT -> R.drawable.ic_weather_partly_cloudy_night
    WeatherIcon.CLOUDY -> R.drawable.ic_weather_cloudy
    WeatherIcon.FOG -> R.drawable.ic_weather_fog
    WeatherIcon.DRIZZLE -> R.drawable.ic_weather_drizzle
    WeatherIcon.RAIN -> R.drawable.ic_weather_rain
    WeatherIcon.SNOW -> R.drawable.ic_weather_snow
    WeatherIcon.STORM -> R.drawable.ic_weather_storm
}
