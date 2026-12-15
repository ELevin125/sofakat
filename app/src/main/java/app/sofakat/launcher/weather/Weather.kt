package app.sofakat.launcher.weather

import kotlin.math.roundToInt

/** One Open-Meteo report. Temperatures are whole degrees Celsius. */
data class Weather(
    val temperature: Int,
    val code: Int,
    val isDay: Boolean,
    val low: Int,
    val high: Int,
    /** Wall-clock time, since it's saved across restarts. */
    val fetchedAtMs: Long,
    /** The town, or empty if Android couldn't name the place. */
    val place: String = "",
) {
    val condition get() = conditionOf(code, isDay)
    val range get() = "$low° to $high°"

    companion object {
        /** Fetch again after this long. */
        const val REFRESH_MS = 30 * 60_000L

        /** Older than this, the reading says too little about now, so the card hides. */
        const val SHOW_FOR_MS = 3 * 60 * 60_000L
    }
}

fun Weather?.needsRefresh(nowMs: Long) = this == null || nowMs - fetchedAtMs !in 0 until Weather.REFRESH_MS

/** A clock set backwards (negative age) counts as stale too. */
fun Weather?.isShowable(nowMs: Long) = this != null && nowMs - fetchedAtMs in 0 until Weather.SHOW_FOR_MS

/**
 * Coordinates rounded to 2 decimals, about a kilometre: plenty for weather, and all that
 * leaves the box.
 */
fun coarse(degrees: Double) = (degrees * 100).roundToInt() / 100.0

fun Double.toDegrees() = roundToInt()
