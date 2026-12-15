package app.sofakat.probe

import org.junit.Assert.assertEquals
import org.junit.Test

class EstimatePositionTest {
    @Test
    fun countsForwardWhilePlaying() {
        assertEquals(40_000L, estimatePosition(10_000, 1_000, 31_000, 1f, playing = true, durationMs = 200_000))
    }

    @Test
    fun staysPutWhilePaused() {
        assertEquals(10_000L, estimatePosition(10_000, 1_000, 31_000, 1f, playing = false, durationMs = 200_000))
    }

    @Test
    fun followsPlaybackSpeed() {
        assertEquals(25_000L, estimatePosition(10_000, 0, 10_000, 1.5f, playing = true, durationMs = 0))
    }

    @Test
    fun neverPassesTheEnd() {
        assertEquals(180_000L, estimatePosition(170_000, 0, 60_000, 1f, playing = true, durationMs = 180_000))
    }

    @Test
    fun unknownDurationIsNotACap() {
        assertEquals(230_000L, estimatePosition(170_000, 0, 60_000, 1f, playing = true, durationMs = 0))
    }
}
