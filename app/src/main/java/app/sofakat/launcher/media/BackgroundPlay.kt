package app.sofakat.launcher.media

/**
 * Which players Home leaves playing behind the music overlay (DECISIONS.md). For films and
 * series it makes no sense, so those apps get the normal home screen and stop as usual.
 */
object BackgroundPlay {
    private const val YOUTUBE = "com.google.android.youtube.tv"
    private const val YOUTUBE_MUSIC = "com.google.android.youtube.tvmusic"

    /** The first-run list. Settings → Music changes it. */
    val DEFAULT = listOf(
        YOUTUBE_MUSIC,
        "com.spotify.tv.android",
        // A compromise: often music videos. The card gets a Stop button for it instead.
        YOUTUBE,
    )

    /**
     * Whether Home should show the overlay instead of leaving the app that's playing. YouTube
     * Music plays under YouTube's name (PLAN.md), so picking either keeps both playing.
     */
    fun showOverlay(playback: Playback?, keepPlaying: Collection<String>): Boolean {
        if (playback == null || !playback.playing) return false
        val app = playback.packageName
        return app in keepPlaying || (app == YOUTUBE && YOUTUBE_MUSIC in keepPlaying)
    }

    /**
     * Whether opening [tapped] would only bring back the app that's playing. YouTube Music on TV
     * is a thin wrapper that opens YouTube, so its music plays inside YouTube (PLAN.md), and
     * opening YouTube Music again would reload it. Either one just goes back to what's playing.
     */
    fun isPlayingApp(tapped: String, sessionPackage: String): Boolean =
        tapped == sessionPackage || (sessionPackage == YOUTUBE && tapped == YOUTUBE_MUSIC)

    /**
     * Players that get a Stop button as well, for a video left playing behind the overlay.
     * YouTube Music plays under YouTube's name too, so it gets one as well.
     */
    fun hasStop(sessionPackage: String) = sessionPackage == YOUTUBE
}
