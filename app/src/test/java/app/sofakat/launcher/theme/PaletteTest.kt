package app.sofakat.launcher.theme

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class PaletteTest {
    // The real file, so the test also checks the JSON we ship. Unit tests run in app/.
    private val palettes = Palettes.parse(File("../assets/colors/palettes.json").readText())

    @Test
    fun bothWallpapersHaveFourOptions() {
        assertEquals(setOf("dusk-coast", "rainy-desk"), palettes.keys)
        palettes.values.forEach { assertEquals(4, it.options.size) }
    }

    @Test
    fun defaultIsTheMockupsPalette() {
        // DESIGN.md / screenshots: dusk coast uses option 1, whose primary is #fab1d9.
        assertEquals(0xFFFAB1D9L, palettes.getValue("dusk-coast").pick(null).primary)
    }

    @Test
    fun userChoiceWins() {
        assertEquals(0xFFE0B8F6L, palettes.getValue("dusk-coast").pick(0).primary)
    }

    @Test
    fun outOfRangeChoiceFallsBackToDefault() {
        val dusk = palettes.getValue("dusk-coast")
        assertEquals(dusk.pick(null), dusk.pick(9))
        assertEquals(dusk.pick(null), dusk.pick(-1))
    }
}
