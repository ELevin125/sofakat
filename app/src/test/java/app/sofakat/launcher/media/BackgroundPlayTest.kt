package app.sofakat.launcher.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackgroundPlayTest {
    private fun playing(pkg: String, playing: Boolean = true) = Playback(pkg, "Song", "Artist", null, playing, 0, 0, 1f, 0)

    @Test fun youTubeMusicGetsTheOverlay() = assertTrue(BackgroundPlay.showOverlay(playing("com.google.android.youtube.tvmusic")))

    @Test fun spotifyGetsTheOverlay() = assertTrue(BackgroundPlay.showOverlay(playing("com.spotify.tv.android")))

    @Test fun youTubeGetsTheOverlay() = assertTrue(BackgroundPlay.showOverlay(playing("com.google.android.youtube.tv")))

    @Test fun primeVideoDoesNot() = assertFalse(BackgroundPlay.showOverlay(playing("com.amazon.amazonvideo.livingroom")))

    @Test fun netflixDoesNot() = assertFalse(BackgroundPlay.showOverlay(playing("com.netflix.ninja")))

    @Test fun pausedMusicDoesNot() =
        assertFalse(BackgroundPlay.showOverlay(playing("com.google.android.youtube.tvmusic", playing = false)))

    @Test fun nothingPlayingDoesNot() = assertFalse(BackgroundPlay.showOverlay(null))

    private val youTube = "com.google.android.youtube.tv"
    private val music = "com.google.android.youtube.tvmusic"

    @Test fun youTubeMusicPlaysUnderYouTubesName() = assertEquals(music, BackgroundPlay.playingApp(youTube, lastOpened = music))

    @Test fun youTubeOpenedIsYouTube() = assertEquals(youTube, BackgroundPlay.playingApp(youTube, lastOpened = youTube))

    @Test fun otherAppsAreThemselves() =
        assertEquals("com.spotify.tv.android", BackgroundPlay.playingApp("com.spotify.tv.android", lastOpened = music))

    @Test fun youTubeGetsStop() = assertTrue(BackgroundPlay.hasStop(youTube))

    @Test fun spotifyDoesNotGetStop() = assertFalse(BackgroundPlay.hasStop("com.spotify.tv.android"))
}
