package app.sofakat.launcher.media

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackgroundPlayTest {
    private fun playing(pkg: String, playing: Boolean = true) = Playback(pkg, "Song", "Artist", null, playing, 0, 0, 1f, 0)

    @Test fun youTubeMusicGetsTheOverlay() = assertTrue(BackgroundPlay.showOverlay(playing("com.google.android.youtube.tvmusic"), BackgroundPlay.DEFAULT))

    @Test fun spotifyGetsTheOverlay() = assertTrue(BackgroundPlay.showOverlay(playing("com.spotify.tv.android"), BackgroundPlay.DEFAULT))

    @Test fun youTubeGetsTheOverlay() = assertTrue(BackgroundPlay.showOverlay(playing("com.google.android.youtube.tv"), BackgroundPlay.DEFAULT))

    @Test fun primeVideoDoesNot() = assertFalse(BackgroundPlay.showOverlay(playing("com.amazon.amazonvideo.livingroom"), BackgroundPlay.DEFAULT))

    @Test fun netflixDoesNot() = assertFalse(BackgroundPlay.showOverlay(playing("com.netflix.ninja"), BackgroundPlay.DEFAULT))

    @Test fun pausedMusicDoesNot() =
        assertFalse(BackgroundPlay.showOverlay(playing("com.google.android.youtube.tvmusic", playing = false), BackgroundPlay.DEFAULT))

    @Test fun nothingPlayingDoesNot() = assertFalse(BackgroundPlay.showOverlay(null, BackgroundPlay.DEFAULT))

    private val youTube = "com.google.android.youtube.tv"
    private val music = "com.google.android.youtube.tvmusic"

    @Test fun youTubeMusicGoesBackToWhatYouTubePlays() = assertTrue(BackgroundPlay.isPlayingApp(music, youTube))

    @Test fun youTubeGoesBackToWhatYouTubePlays() = assertTrue(BackgroundPlay.isPlayingApp(youTube, youTube))

    @Test fun spotifyGoesBackToSpotify() = assertTrue(BackgroundPlay.isPlayingApp("com.spotify.tv.android", "com.spotify.tv.android"))

    @Test fun youTubeMusicOpensFreshOverSpotify() = assertFalse(BackgroundPlay.isPlayingApp(music, "com.spotify.tv.android"))

    @Test fun otherAppsOpenFresh() = assertFalse(BackgroundPlay.isPlayingApp("com.crunchyroll.crunchyroid", youTube))

    @Test fun youTubeGetsStop() = assertTrue(BackgroundPlay.hasStop(youTube))

    @Test fun spotifyDoesNotGetStop() = assertFalse(BackgroundPlay.hasStop("com.spotify.tv.android"))

    @Test fun aPickedAppGetsTheOverlay() = assertTrue(BackgroundPlay.showOverlay(playing("com.netflix.ninja"), listOf("com.netflix.ninja")))

    @Test fun anUnpickedAppDoesNot() = assertFalse(BackgroundPlay.showOverlay(playing(youTube), listOf("com.spotify.tv.android")))

    // YouTube Music plays under YouTube's name, so picking it keeps YouTube playing too.
    @Test fun youTubeMusicCoversYouTube() =
        assertTrue(BackgroundPlay.showOverlay(playing(youTube), listOf("com.google.android.youtube.tvmusic")))
}
