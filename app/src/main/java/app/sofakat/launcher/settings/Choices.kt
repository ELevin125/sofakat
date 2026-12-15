package app.sofakat.launcher.settings

import app.sofakat.launcher.media.BackgroundPlay

/** How the date under the clock looks (DESIGN.md "Date"). Selecting the tile steps through these. */
enum class DateStyle(val label: String) {
    DAY("Day"), WEEK("Week"), MONTH("Month"), OFF("Off");

    fun next(): DateStyle = entries[(ordinal + 1) % entries.size]
}

/** Everything the user has chosen in settings. The defaults are the first-run look. */
data class Choices(
    /** A built-in wallpaper's name, or [CUSTOM_PREFIX] and the id of one the user added. */
    val wallpaper: String = BUILT_IN_WALLPAPERS.first(),
    /** Which of the wallpaper's colour schemes, or null for its default. */
    val colour: Int? = null,
    val clock: Boolean = true,
    val weather: Boolean = true,
    val nowPlaying: Boolean = true,
    val date: DateStyle = DateStyle.DAY,
    /** The dock's apps by package name, in order. */
    val dock: List<String> = DockOrder.DEFAULT,
    /** What the screensaver shows. Whether it's on, and when it starts, live in Android's settings. */
    val saverClock: Boolean = true,
    val saverWeather: Boolean = true,
    val saverNowPlaying: Boolean = true,
    /** Minutes between wallpapers in the screensaver; 0 keeps the chosen one. */
    val saverCycleMinutes: Int = 15,
    /** The town's name on the weather card. */
    val weatherTown: Boolean = true,
    /** The album cover, tinted, behind the now-playing card. */
    val cover: Boolean = true,
    /** Apps that Home leaves playing behind it, by package name (DECISIONS.md). */
    val keepPlaying: List<String> = BackgroundPlay.DEFAULT,
    /** Apps left out of All apps, by package name. */
    val hidden: List<String> = emptyList(),
) {
    /** A new wallpaper brings its own colours, so the colour goes back to its default. */
    fun withWallpaper(name: String) = if (name == wallpaper) this else copy(wallpaper = name, colour = null)

    companion object {
        /** Same names as assets/wallpapers and palettes.json. */
        val BUILT_IN_WALLPAPERS = listOf("dusk-coast", "rainy-desk")
        const val CUSTOM_PREFIX = "custom:"

        fun isCustom(wallpaper: String) = wallpaper.startsWith(CUSTOM_PREFIX)
        fun customId(wallpaper: String) = wallpaper.removePrefix(CUSTOM_PREFIX)
    }
}

/** Reads a saved date style, falling back to Day for anything unknown (an older or newer version's value). */
fun dateStyleOf(saved: String?): DateStyle = DateStyle.entries.firstOrNull { it.name == saved } ?: DateStyle.DAY
