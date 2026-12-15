package app.sofakat.launcher.media

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Follows whichever app is playing: YouTube Music, Spotify, or anything else with a media
 * session (DECISIONS.md). Needs notification access for [MediaListener]; without it,
 * [playback] just stays empty.
 */
object MediaSessions {
    private val main = Handler(Looper.getMainLooper())
    private var manager: MediaSessionManager? = null
    private var controller: MediaController? = null

    private val _playback = MutableStateFlow<Playback?>(null)
    /** The followed session's latest report, or null when nothing has a session. */
    val playback: StateFlow<Playback?> = _playback

    private val sessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { sessions -> follow(sessions.orEmpty()) }

    /** The cover for the current metadata. Decoding is the slow part, so it's done once per change. */
    private var art: ImageBitmap? = null

    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            art = artOf(metadata)
            publish()
        }
        override fun onSessionDestroyed() = follow(emptyList())
    }

    /** Safe to call often; does nothing once running, or if notification access is off. */
    fun start(context: Context) {
        if (manager != null) return
        val sessionManager = context.getSystemService(MediaSessionManager::class.java)
        val listener = ComponentName(context, MediaListener::class.java)
        try {
            sessionManager.addOnActiveSessionsChangedListener(sessionsListener, listener, main)
            manager = sessionManager
            follow(sessionManager.getActiveSessions(listener))
        } catch (e: SecurityException) {
            Log.i("Sofakat", "No notification access, so no now playing")
        }
    }

    fun playPause() {
        val c = controller ?: return
        if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause()
        else c.transportControls.play()
    }

    /** Where the last seek went, so quick repeated presses add up before the player reports back. */
    private var lastSeekTarget = 0L
    private var lastSeekAt = 0L

    fun seekBy(deltaMs: Long) {
        val c = controller ?: return
        val p = _playback.value ?: return
        val now = SystemClock.elapsedRealtime()
        val from = if (now - lastSeekAt < 1_500) lastSeekTarget else p.positionAt(now)
        lastSeekTarget = seekTarget(from, deltaMs, p.durationMs)
        lastSeekAt = now
        c.transportControls.seekTo(lastSeekTarget)
    }

    /** The app the user stopped from our card. Its card stays hidden until it plays again. */
    private val stopLatch = StopLatch()

    /** YouTube offers no real stop, so this pauses and hides the card. */
    fun stop() {
        val c = controller ?: return
        stopLatch.stop(c.packageName)
        c.transportControls.pause()
        publish()
    }

    fun next() = controller?.transportControls?.skipToNext()

    fun previous() = controller?.transportControls?.skipToPrevious()

    /** Prefers a session that's playing, otherwise the most recent one. */
    private fun follow(sessions: List<MediaController>) {
        val best = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: sessions.firstOrNull()
        if (best?.sessionToken != controller?.sessionToken) {
            controller?.unregisterCallback(callback)
            controller = best
            art = artOf(best?.metadata)
            best?.registerCallback(callback, main)
        }
        publish()
    }

    private fun publish() {
        val c = controller ?: return run { _playback.value = null }
        val state = c.playbackState
        val metadata = c.metadata
        val playing = state?.state == PlaybackState.STATE_PLAYING
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.description?.title?.toString().orEmpty()
        _playback.value = Playback(
            packageName = c.packageName,
            title = title,
            artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: metadata?.description?.subtitle?.toString().orEmpty(),
            art = art,
            playing = playing,
            positionMs = state?.position ?: 0L,
            reportedAtMs = state?.lastPositionUpdateTime ?: 0L,
            speed = state?.playbackSpeed ?: 1f,
            durationMs = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L,
            stopped = stopLatch.isStopped(c.packageName, playing),
        )
    }

    /** The cover, shrunk to what the card needs. Players often hand over full-size images. */
    private fun artOf(metadata: MediaMetadata?) =
        listOf(MediaMetadata.METADATA_KEY_ALBUM_ART, MediaMetadata.METADATA_KEY_ART, MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            .firstNotNullOfOrNull { metadata?.getBitmap(it) }
            ?.let { Bitmap.createScaledBitmap(it, ART_PX, ART_PX * it.height / it.width.coerceAtLeast(1), true) }
            ?.asImageBitmap()

    /** The card is 400 px wide on the box, and the cover fills it. */
    private const val ART_PX = 400
}
