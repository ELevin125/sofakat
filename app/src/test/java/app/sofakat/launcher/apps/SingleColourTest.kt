package app.sofakat.launcher.apps

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SingleColourTest {
    private val clear = 0x00000000
    private val white = 0xFFFFFFFF.toInt()
    private val offWhite = 0xFFF0F2EE.toInt()
    private val red = 0xFFE50914.toInt()

    /** A 10 x 10 layer whose first [shape] pixels are [colours], repeated, and the rest transparent. */
    private fun layer(shape: Int, vararg colours: Int) =
        IntArray(100) { if (it < shape) colours[it % colours.size] else clear }

    @Test fun whiteLogoIsSingleColour() = assertTrue(SingleColour.isSingleColour(layer(30, white)))

    @Test fun smallShadesCount() = assertTrue(SingleColour.isSingleColour(layer(30, white, offWhite)))

    @Test fun twoColoursAreNot() = assertFalse(SingleColour.isSingleColour(layer(30, white, red)))

    @Test fun softEdgesAreIgnored() {
        val pixels = layer(30, white)
        pixels[50] = 0x40E50914 // a faint red edge pixel
        assertTrue(SingleColour.isSingleColour(pixels))
    }

    @Test fun emptyLayerIsNot() = assertFalse(SingleColour.isSingleColour(layer(0, white)))

    @Test fun fullBackgroundIsNot() = assertFalse(SingleColour.isSingleColour(layer(100, white)))
}
