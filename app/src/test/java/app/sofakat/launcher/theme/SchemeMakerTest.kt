package app.sofakat.launcher.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SchemeMakerTest {
    private val builtIn = Palettes.parse(File("../assets/colors/palettes.json").readText())

    /** Every role within a few shades, channel by channel. */
    private fun assertClose(expected: Palette, actual: Palette) {
        fun channels(c: Long) = listOf((c shr 16) and 0xFF, (c shr 8) and 0xFF, c and 0xFF)
        val roles = Palette::class.java.declaredFields.filter { it.type == Long::class.javaPrimitiveType }
        roles.forEach { f ->
            f.isAccessible = true
            channels(f.getLong(expected)).zip(channels(f.getLong(actual))).forEach { (e, a) ->
                assertTrue("${f.name}: ${f.getLong(expected).toString(16)} vs ${f.getLong(actual).toString(16)}", kotlin.math.abs(e - a) <= 8)
            }
        }
    }

    /**
     * palettes.json records each scheme's seed, rounded ("seed_approx"), so the same seed should
     * give nearly the same colours.
     */
    @Test fun matchesTheBuiltInSchemes() {
        val json = org.json.JSONObject(File("../assets/colors/palettes.json").readText())
        val option = json.getJSONObject("wallpapers").getJSONObject("dusk-coast").getJSONArray("options").getJSONObject(1)
        val seed = option.getString("seed_approx").removePrefix("#").toLong(16).toInt() or 0xFF000000.toInt()
        assertClose(builtIn.getValue("dusk-coast").options[1], SchemeMaker.scheme(seed))
    }

    @Test fun aColourfulPictureGivesSeveralSchemes() {
        val pixels = IntArray(4_000) { i ->
            when (i % 4) {
                0 -> 0xFFD03030.toInt()
                1 -> 0xFF3050D0.toInt()
                2 -> 0xFF30A040.toInt()
                else -> 0xFFE0B020.toInt()
            }
        }
        val schemes = SchemeMaker.fromPixels(pixels)
        assertEquals(4, schemes.options.size)
        assertEquals(0, schemes.default)
    }

    @Test fun aGreyPictureStillGetsAScheme() =
        assertTrue(SchemeMaker.fromPixels(IntArray(1_000) { 0xFF808080.toInt() }).options.isNotEmpty())

    @Test fun schemesSurviveSaving() {
        val saved = builtIn.getValue("rainy-desk")
        assertEquals(saved, Palettes.parseEntry(Palettes.toJson(saved)))
    }
}
