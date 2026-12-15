package app.sofakat.launcher.apps

/**
 * Whether an icon layer is one flat colour on a transparent background, like Prime Video's
 * white logo. Such a layer can stand in for a themed icon. Pixels are ARGB, as from Bitmap.getPixels.
 */
object SingleColour {
    /** Each colour channel may vary this much across the shape, for anti-aliasing and compression. */
    private const val TOLERANCE = 40

    fun isSingleColour(pixels: IntArray): Boolean {
        var count = 0
        var minR = 255; var minG = 255; var minB = 255
        var maxR = 0; var maxG = 0; var maxB = 0
        for (p in pixels) {
            if ((p ushr 24) < 128) continue // transparent, or a soft edge
            val r = (p shr 16) and 0xFF; val g = (p shr 8) and 0xFF; val b = p and 0xFF
            minR = minOf(minR, r); maxR = maxOf(maxR, r)
            minG = minOf(minG, g); maxG = maxOf(maxG, g)
            minB = minOf(minB, b); maxB = maxOf(maxB, b)
            count++
        }
        // An empty layer has no shape, and one that covers most of the canvas is a
        // background, which would turn into a plain square.
        if (count < pixels.size / 100 || count > pixels.size * 6 / 10) return false
        return maxR - minR <= TOLERANCE && maxG - minG <= TOLERANCE && maxB - minB <= TOLERANCE
    }
}
