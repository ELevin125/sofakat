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
        return wallpapers.keys().asSequence().associateWith { name -> parseEntry(wallpapers.getJSONObject(name)) }
    }

    /** One wallpaper's entry: {"default": 0, "options": [...]}. Custom wallpapers save the same shape. */
    fun parseEntry(entry: JSONObject): WallpaperPalettes {
        val options = entry.getJSONArray("options")
        return WallpaperPalettes(
            default = entry.getInt("default"),
            options = (0 until options.length()).map { parsePalette(options.getJSONObject(it)) },
        )
    }

    fun toJson(palettes: WallpaperPalettes): JSONObject = JSONObject()
        .put("default", palettes.default)
        .put("options", org.json.JSONArray(palettes.options.map { toJson(it) }))

    private fun toJson(p: Palette) = JSONObject()
        .put("primary", hex(p.primary)).put("onPrimary", hex(p.onPrimary)).put("onPrimaryContainer", hex(p.onPrimaryContainer))
        .put("secondaryContainer", hex(p.secondaryContainer)).put("onSecondaryContainer", hex(p.onSecondaryContainer))
        .put("tertiary", hex(p.tertiary)).put("onTertiary", hex(p.onTertiary)).put("tertiaryContainer", hex(p.tertiaryContainer))
        .put("surfaceContainer", hex(p.surfaceContainer)).put("surfaceContainerHighest", hex(p.surfaceContainerHighest))
        .put("onSurface", hex(p.onSurface)).put("onSurfaceVariant", hex(p.onSurfaceVariant))

    /** 0xFFE0B8F6 -> "#e0b8f6" */
    private fun hex(argb: Long) = "#%06x".format(argb and 0xFFFFFF)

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
