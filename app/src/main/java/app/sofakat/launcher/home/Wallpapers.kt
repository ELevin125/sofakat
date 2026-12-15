package app.sofakat.launcher.home

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import app.sofakat.launcher.settings.Choices
import java.io.File
import java.io.InputStream

/**
 * Built-in wallpapers live in assets/wallpapers; ones the user adds are saved as
 * files/wallpapers/<id>.jpg, already cropped to the screen.
 */
object Wallpapers {
    /** File names in assets/wallpapers, without ".jpg". Same keys as palettes.json. */
    const val DUSK_COAST = "dusk-coast"
    const val RAINY_DESK = "rainy-desk"

    fun customDir(context: Context) = File(context.filesDir, "wallpapers").apply { mkdirs() }

    /** The user's own wallpapers, newest first, as [Choices.wallpaper] values. */
    fun custom(context: Context): List<String> =
        customDir(context).listFiles { f -> f.extension == "jpg" }.orEmpty()
            .sortedByDescending { it.lastModified() }
            .map { Choices.CUSTOM_PREFIX + it.nameWithoutExtension }

    fun displayName(wallpaper: String) = when (wallpaper) {
        DUSK_COAST -> "Dusk coast"
        RAINY_DESK -> "Rainy desk"
        else -> "Your picture"
    }

    private fun open(context: Context, wallpaper: String): InputStream? =
        if (Choices.isCustom(wallpaper)) {
            File(customDir(context), Choices.customId(wallpaper) + ".jpg").takeIf { it.exists() }?.inputStream()
        } else {
            runCatching { context.assets.open("$wallpaper.jpg") }.getOrNull()
        }

    /**
     * Decodes straight to screen width (1920 on the box) rather than the file's 2560,
     * which roughly halves the memory (PLAN.md risks: 2 GB of RAM).
     */
    fun load(context: Context, wallpaper: String): Bitmap? = decode(context, wallpaper, context.resources.displayMetrics.widthPixels)

    /** A small copy for the settings page, about 360 px wide. */
    fun thumbnail(context: Context, wallpaper: String): Bitmap? = decode(context, wallpaper, 360)

    private fun decode(context: Context, wallpaper: String, width: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // Reading only the size returns no bitmap, so check the size, not the result.
        val stream = open(context, wallpaper) ?: return null
        stream.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0) return null
        val options = BitmapFactory.Options().apply {
            // Halve while still at least twice too big (cheap), then scale the rest of the way.
            inSampleSize = 1 // Android's default is 0, which means 1 but would divide by zero here
            while (bounds.outWidth / (inSampleSize * 2) >= width) inSampleSize *= 2
            val sampled = bounds.outWidth / inSampleSize
            if (sampled > width) {
                inScaled = true
                inDensity = sampled
                inTargetDensity = width
            }
        }
        return open(context, wallpaper)?.use { BitmapFactory.decodeStream(it, null, options) }
    }
}
