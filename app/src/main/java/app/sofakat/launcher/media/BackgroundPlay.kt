package app.sofakat.launcher.media

/**
 * Which players Home leaves playing behind the music overlay (DECISIONS.md). For films and
 * series it makes no sense, so those apps get the normal home screen and stop as usual.
 */
object BackgroundPlay {
    private const val YOUTUBE = "com.google.android.youtube.tv"
    private const val YOUTUBE_MUSIC = "com.google.android.youtube.tvmusic"

    private val keepPlaying = setOf(
        YOUTUBE_MUSIC,
        "com.spotify.tv.android",
        // A compromise: often music videos. The card gets a Stop button for it instead.
        YOUTUBE,
    )

    /** Whether Home should show the overlay instead of leaving the app that's playing. */
    fun showOverlay(playback: Playback?): Boolean =
        playback != null && playback.playing && playback.packageName in keepPlaying

    /**
     * The app the user sees as playing. YouTube Music on TV is a thin wrapper that opens
     * YouTube, so its music plays under YouTube's name (PLAN.md). If YouTube Music was the
     * last app opened from home, that's what is playing.
     */
    fun playingApp(sessionPackage: String, lastOpened: String?): String =
        if (sessionPackage == YOUTUBE && lastOpened == YOUTUBE_MUSIC) YOUTUBE_MUSIC else sessionPackage

    /**
     * Players that get a Stop button as well, for a video left playing behind the overlay.
     * YouTube Music plays under YouTube's name too, so it gets one as well.
     */
    fun hasStop(sessionPackage: String) = sessionPackage == YOUTUBE
}
