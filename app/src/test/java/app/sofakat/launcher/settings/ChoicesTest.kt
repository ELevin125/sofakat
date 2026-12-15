package app.sofakat.launcher.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ChoicesTest {
    @Test fun dateStepsThroughEveryStyleThenWraps() {
        val seen = generateSequence(DateStyle.DAY) { it.next() }.take(5).toList()
        assertEquals(listOf(DateStyle.DAY, DateStyle.WEEK, DateStyle.MONTH, DateStyle.OFF, DateStyle.DAY), seen)
    }

    @Test fun unknownSavedDateIsDay() = assertEquals(DateStyle.DAY, dateStyleOf("FORTNIGHT"))

    @Test fun nothingSavedIsDay() = assertEquals(DateStyle.DAY, dateStyleOf(null))

    @Test fun savedDateIsRead() = assertEquals(DateStyle.MONTH, dateStyleOf("MONTH"))

    @Test fun newWallpaperResetsTheColour() {
        val changed = Choices(colour = 2).withWallpaper("rainy-desk")
        assertEquals("rainy-desk", changed.wallpaper)
        assertNull(changed.colour)
    }

    @Test fun sameWallpaperKeepsTheColour() {
        val c = Choices(colour = 2)
        assertSame(c, c.withWallpaper(c.wallpaper))
    }

    @Test fun firstRunIsDuskCoastWithEverythingOn() {
        val c = Choices()
        assertEquals("dusk-coast", c.wallpaper)
        assertTrue(c.clock && c.weather && c.nowPlaying)
        assertEquals(DateStyle.DAY, c.date)
    }

    @Test fun customWallpapersAreRecognised() {
        assertTrue(Choices.isCustom("custom:abc"))
        assertEquals("abc", Choices.customId("custom:abc"))
        assertFalse(Choices.isCustom("rainy-desk"))
    }
}
