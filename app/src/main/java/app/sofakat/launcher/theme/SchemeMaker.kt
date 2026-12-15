package app.sofakat.launcher.theme

import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.dynamiccolor.DynamicScheme
import com.materialkolor.dynamiccolor.MaterialDynamicColors
import com.materialkolor.hct.Hct
import com.materialkolor.quantize.QuantizerCelebi
import com.materialkolor.scheme.SchemeTonalSpot
import com.materialkolor.score.Score

/**
 * Colour schemes for a wallpaper the user added, made the way the built-in ones in
 * palettes.json were (DESIGN.md "Colour"): the picture's most suitable colours, each turned
 * into a dark tonal-spot scheme at standard contrast.
 */
object SchemeMaker {
    /** [pixels] are ARGB, from a small copy of the picture (about 128 px wide is plenty). */
    fun fromPixels(pixels: IntArray, options: Int = 4): WallpaperPalettes {
        val counts = QuantizerCelebi.quantize(pixels, 128)
        // Score falls back to Google blue when a picture has no usable colour, e.g. pure grey.
        val seeds = Score.score(counts, options)
        return WallpaperPalettes(default = 0, options = seeds.map { scheme(it) })
    }

    private val roles = MaterialDynamicColors()

    fun scheme(seed: Int): Palette {
        val s: DynamicScheme = SchemeTonalSpot(
            Hct.fromInt(seed),
            true, // dark
            0.0, // standard contrast
            ColorSpec.SpecVersion.SPEC_2021,
            DynamicScheme.Platform.PHONE,
        )
        fun argb(color: com.materialkolor.dynamiccolor.DynamicColor) = color.getArgb(s).toLong() and 0xFFFFFFFFL
        return Palette(
            primary = argb(roles.primary),
            onPrimary = argb(roles.onPrimary),
            onPrimaryContainer = argb(roles.onPrimaryContainer),
            secondaryContainer = argb(roles.secondaryContainer),
            onSecondaryContainer = argb(roles.onSecondaryContainer),
            tertiary = argb(roles.tertiary),
            onTertiary = argb(roles.onTertiary),
            tertiaryContainer = argb(roles.tertiaryContainer),
            surfaceContainer = argb(roles.surfaceContainer),
            surfaceContainerHighest = argb(roles.surfaceContainerHighest),
            onSurface = argb(roles.onSurface),
            onSurfaceVariant = argb(roles.onSurfaceVariant),
        )
    }
}
