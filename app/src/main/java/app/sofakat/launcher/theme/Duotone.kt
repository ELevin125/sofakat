package app.sofakat.launcher.theme

/**
 * A 4 x 5 colour matrix that turns a picture grey, then paints its darkest parts [dark] and its
 * lightest parts [light]. Colours are red, green and blue from 0 to 1. Used to draw album covers
 * in the palette's own colours (DESIGN.md "Now playing").
 */
fun duotoneMatrix(dark: FloatArray, light: FloatArray): FloatArray {
    // How bright each channel looks to the eye (Rec. 709).
    val weights = floatArrayOf(0.2126f, 0.7152f, 0.0722f)
    val m = FloatArray(20)
    for (c in 0..2) {
        val range = light[c] - dark[c]
        for (i in 0..2) m[c * 5 + i] = range * weights[i]
        m[c * 5 + 4] = dark[c] * 255f // offsets are in 0 to 255
    }
    m[18] = 1f // alpha unchanged
    return m
}
