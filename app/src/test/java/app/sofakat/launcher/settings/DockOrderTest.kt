package app.sofakat.launcher.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class DockOrderTest {
    private val dock = listOf("a", "b", "c")

    @Test fun pinAddsToTheEnd() = assertEquals(listOf("a", "b", "c", "d"), DockOrder.pin(dock, "d"))
    @Test fun pinningTwiceChangesNothing() = assertEquals(dock, DockOrder.pin(dock, "b"))

    @Test fun aFullDockTakesNoMore() {
        val full = (1..DockOrder.MAX).map { "app$it" }
        assertEquals(full, DockOrder.pin(full, "extra"))
    }

    @Test fun unpinRemoves() = assertEquals(listOf("a", "c"), DockOrder.unpin(dock, "b"))
    @Test fun moveLeft() = assertEquals(listOf("a", "c", "b"), DockOrder.move(dock, "c", -1))
    @Test fun moveRight() = assertEquals(listOf("b", "a", "c"), DockOrder.move(dock, "a", 1))
    @Test fun moveStopsAtTheEnds() = assertEquals(dock, DockOrder.move(dock, "a", -1))
    @Test fun movingAnAppNotThereChangesNothing() = assertEquals(dock, DockOrder.move(dock, "z", 1))

    @Test fun neverSavedMeansTheDefault() = assertEquals(DockOrder.DEFAULT, DockOrder.load(null))
    @Test fun anEmptiedDockStaysEmpty() = assertEquals(emptyList<String>(), DockOrder.load(""))
    @Test fun savingRoundTrips() = assertEquals(dock, DockOrder.load(DockOrder.save(dock)))
    @Test fun loadDropsRepeats() = assertEquals(listOf("a", "b"), DockOrder.load("a,b,a"))
}
