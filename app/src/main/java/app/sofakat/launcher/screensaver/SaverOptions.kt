package app.sofakat.launcher.screensaver

/** The screensaver's timing choices and where its clock sits. Plain rules, so they can be tested. */
object SaverOptions {
    /** How long the box sits idle before the screensaver starts. */
    val START_AFTER_MINUTES = listOf(1, 5, 10, 15, 30, 60)

    /** How often the screensaver moves to the next wallpaper; 0 never does. */
    val CYCLE_MINUTES = listOf(0, 1, 5, 15, 30, 60)

    /** The option after [current] in [options], back to the first after the last. An unknown value goes to the first. */
    fun next(options: List<Int>, current: Int): Int {
        val at = options.indexOf(current)
        return options[if (at < 0) 0 else (at + 1) % options.size]
    }

    /** The option closest to [minutes], for a value set somewhere else, such as Android's own settings. */
    fun nearest(options: List<Int>, minutes: Int): Int = options.minBy { kotlin.math.abs(it - minutes) }

    fun label(minutes: Int): String = when {
        minutes <= 0 -> "Off"
        minutes % 60 == 0 -> if (minutes == 60) "1 hour" else "${minutes / 60} hours"
        else -> "$minutes min"
    }

    fun cycleLabel(minutes: Int) = if (minutes <= 0) "Off" else "Every ${label(minutes)}"

    /** The wallpaper after [current]; the first if [current] has gone. */
    fun nextWallpaper(wallpapers: List<String>, current: String): String {
        if (wallpapers.isEmpty()) return current
        val at = wallpapers.indexOf(current)
        return wallpapers[(at + 1) % wallpapers.size]
    }

    /**
     * The clock steps between these offsets (in dp, x then y) every few minutes, so nothing sits
     * on the same pixels for hours. Some TVs keep a faint image of anything left too long.
     */
    val SPOTS = listOf(0 to 0, 28 to -18, 56 to 0, 28 to 14, 0 to -10, 44 to -26)

    fun spot(step: Long): Pair<Int, Int> = SPOTS[(step % SPOTS.size).toInt()]
}
