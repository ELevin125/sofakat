package app.sofakat.launcher.theme

import org.json.JSONObject

/** The Material colour roles we use. Values are ARGB, e.g. 0xFFE0B8F6. See "Colour" in DESIGN.md. */
data class Palette(
    val primary: Long,
    val onPrimary: Long,
    val onPrimaryContainer: Long,
    val secondaryContainer: Long,
    val onSecondaryContainer: Long,
    val tertiary: Long,
    val onTertiary: Long,
    val tertiaryContainer: Long,
    val surfaceContainer: Long,
    val surfaceContainerHighest: Long,
    val onSurface: Long,
    val onSurfaceVariant: Long,
)

/** One wallpaper's ready-made colour options, as in assets/colors/palettes.json. */
data class WallpaperPalettes(val default: Int, val options: List<Palette>) {
    /** The option the user picked, or the wallpaper's default if none or out of range. */
    fun pick(chosen: Int?): Palette = options.getOrNull(chosen ?: default) ?: options[default]
}

object Palettes {
    /** Parses palettes.json into wallpaper name -> options. */
    fun parse(json: String): Map<String, WallpaperPalettes> {
        val wallpapers = JSONObject(json).getJSONObject("wallpapers")
        return wallpapers.keys().asSequence().associateWith { name ->
            val entry = wallpapers.getJSONObject(name)
            val options = entry.getJSONArray("options")
            WallpaperPalettes(
                default = entry.getInt("default"),
                options = (0 until options.length()).map { parsePalette(options.getJSONObject(it)) },
            )
        }
    }

    private fun parsePalette(o: JSONObject) = Palette(
        primary = color(o, "primary"),
        onPrimary = color(o, "onPrimary"),
        onPrimaryContainer = color(o, "onPrimaryContainer"),
        secondaryContainer = color(o, "secondaryContainer"),
        onSecondaryContainer = color(o, "onSecondaryContainer"),
        tertiary = color(o, "tertiary"),
        onTertiary = color(o, "onTertiary"),
        tertiaryContainer = color(o, "tertiaryContainer"),
        surfaceContainer = color(o, "surfaceContainer"),
        surfaceContainerHighest = color(o, "surfaceContainerHighest"),
        onSurface = color(o, "onSurface"),
        onSurfaceVariant = color(o, "onSurfaceVariant"),
    )

    /** "#e0b8f6" -> 0xFFE0B8F6 */
    private fun color(o: JSONObject, key: String): Long =
        0xFF000000L or o.getString(key).removePrefix("#").toLong(16)
}
