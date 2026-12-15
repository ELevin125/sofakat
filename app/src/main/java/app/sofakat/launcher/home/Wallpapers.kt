package app.sofakat.launcher.home

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory

object Wallpapers {
    /** File names in assets/wallpapers, without ".jpg". Same keys as palettes.json. */
    const val DUSK_COAST = "dusk-coast"
    const val RAINY_DESK = "rainy-desk"

    /**
     * Decodes straight to screen width (1920 on the box) rather than the file's 2560,
     * which roughly halves the memory (PLAN.md risks: 2 GB of RAM).
     */
    fun load(context: Context, name: String): Bitmap? {
        val path = "$name.jpg"
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.assets.open(path).use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0) return null

        val screenWidth = context.resources.displayMetrics.widthPixels
        val options = BitmapFactory.Options().apply {
            if (bounds.outWidth > screenWidth) {
                inScaled = true
                inDensity = bounds.outWidth
                inTargetDensity = screenWidth
            }
        }
        return context.assets.open(path).use { BitmapFactory.decodeStream(it, null, options) }
    }
}
