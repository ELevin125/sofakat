package app.sofakat.launcher.settings

import app.sofakat.launcher.screensaver.SaverOptions
import org.junit.Assert.assertEquals
import org.junit.Test

class SaverOptionsTest {
    private val start = SaverOptions.START_AFTER_MINUTES

    @Test fun nextSteps() = assertEquals(15, SaverOptions.next(start, 10))
    @Test fun nextWrapsAround() = assertEquals(1, SaverOptions.next(start, 60))
    @Test fun nextFromAnUnknownValueStartsOver() = assertEquals(1, SaverOptions.next(start, 7))
    @Test fun nearestPicksTheClosest() = assertEquals(10, SaverOptions.nearest(start, 11))

    @Test fun labels() {
        assertEquals("Off", SaverOptions.label(0))
        assertEquals("1 min", SaverOptions.label(1))
        assertEquals("15 min", SaverOptions.label(15))
        assertEquals("1 hour", SaverOptions.label(60))
        assertEquals("2 hours", SaverOptions.label(120))
        assertEquals("Every 5 min", SaverOptions.cycleLabel(5))
        assertEquals("Off", SaverOptions.cycleLabel(0))
    }

    @Test fun wallpapersCycle() {
        val all = listOf("a", "b", "c")
        assertEquals("b", SaverOptions.nextWallpaper(all, "a"))
        assertEquals("a", SaverOptions.nextWallpaper(all, "c"))
        assertEquals("a", SaverOptions.nextWallpaper(all, "gone"))
    }

    @Test fun clockSpotsRepeat() = assertEquals(SaverOptions.spot(0), SaverOptions.spot(SaverOptions.SPOTS.size.toLong()))
}
