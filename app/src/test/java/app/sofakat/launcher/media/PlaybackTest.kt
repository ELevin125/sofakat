package app.sofakat.launcher.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackTest {
    @Test fun countsForwardWhilePlaying() =
        assertEquals(40_000L, estimatePosition(10_000, 1_000, 31_000, 1f, playing = true, durationMs = 200_000))

    @Test fun staysPutWhilePaused() =
        assertEquals(10_000L, estimatePosition(10_000, 1_000, 31_000, 1f, playing = false, durationMs = 200_000))

    @Test fun followsPlaybackSpeed() =
        assertEquals(25_000L, estimatePosition(10_000, 0, 10_000, 1.5f, playing = true, durationMs = 0))

    @Test fun neverPassesTheEnd() =
        assertEquals(180_000L, estimatePosition(170_000, 0, 60_000, 1f, playing = true, durationMs = 180_000))

    @Test fun unknownDurationIsNotACap() =
        assertEquals(230_000L, estimatePosition(170_000, 0, 60_000, 1f, playing = true, durationMs = 0))

    private fun song(title: String) = Playback("music", title, "Artist", null, true, 0, 0, 1f, 200_000)

    @Test fun newSongIsShown() {
        val shown = SkipBlink.next(null, song("One"), nowMs = 1_000)
        assertEquals("One", shown?.playback?.title)
    }

    @Test fun blankTitleKeepsTheLastSong() {
        val shown = SkipBlink.next(null, song("One"), nowMs = 1_000)
        assertEquals("One", SkipBlink.next(shown, song(""), nowMs = 1_600)?.playback?.title)
    }

    @Test fun droppedSessionKeepsTheLastSongBriefly() {
        val shown = SkipBlink.next(null, song("One"), nowMs = 1_000)
        val quiet = SkipBlink.next(shown, null, nowMs = 2_000)
        assertEquals("One", SkipBlink.next(quiet, null, nowMs = 4_900)?.playback?.title)
    }

    @Test fun droppedSessionHidesAfterTheHold() {
        val shown = SkipBlink.next(null, song("One"), nowMs = 1_000)
        val quiet = SkipBlink.next(shown, null, nowMs = 2_000)
        assertNull(SkipBlink.next(quiet, null, nowMs = 2_000 + SkipBlink.HOLD_MS))
    }

    /** The remote test: the last report was minutes ago, then a skip. */
    @Test fun holdCountsFromTheSkipNotTheLastReport() {
        val shown = SkipBlink.next(null, song("One"), nowMs = 1_000)
        assertEquals("One", SkipBlink.next(shown, null, nowMs = 200_000)?.playback?.title)
    }

    @Test fun nextSongReplacesTheHeldOne() {
        val held = SkipBlink.next(SkipBlink.next(null, song("One"), 1_000), song(""), 1_300)
        assertEquals("Two", SkipBlink.next(held, song("Two"), 1_700)?.playback?.title)
    }

    @Test fun seekForward() = assertEquals(70_000L, seekTarget(60_000, 10_000, 200_000))

    @Test fun seekStopsAtTheStart() = assertEquals(0L, seekTarget(4_000, -10_000, 200_000))

    @Test fun seekStopsAtTheEnd() = assertEquals(200_000L, seekTarget(195_000, 10_000, 200_000))

    @Test fun seekWithUnknownDuration() = assertEquals(1_010_000L, seekTarget(1_000_000, 10_000, 0))

    @Test fun stopHidesAtOnce() {
        val shown = SkipBlink.next(null, song("One"), nowMs = 1_000)
        assertNull(SkipBlink.next(shown, song("One").copy(playing = false, stopped = true), nowMs = 1_100))
    }

    private val yt = "com.google.android.youtube.tv"

    @Test fun stoppedWhileThePauseLands() {
        val latch = StopLatch().apply { stop(yt) }
        assert(latch.isStopped(yt, playing = true))
        assert(latch.isStopped(yt, playing = false))
    }

    @Test fun playingAfterThePauseShowsAgain() {
        val latch = StopLatch().apply { stop(yt) }
        latch.isStopped(yt, playing = false)
        assert(!latch.isStopped(yt, playing = true))
        assert(!latch.isStopped(yt, playing = false))
    }

    @Test fun otherAppsAreNotStopped() {
        val latch = StopLatch().apply { stop(yt) }
        assert(!latch.isStopped("com.spotify.tv.android", playing = true))
    }

    @Test fun nothingPlayingShowsNothing() = assertNull(SkipBlink.next(null, null, nowMs = 1_000))
}
