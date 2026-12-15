package app.sofakat.probe

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock

/**
 * Where playback is now. Players only report a position when something changes
 * (play, pause, seek), and readers count forward from that report.
 */
fun estimatePosition(
    reportedMs: Long,
    reportedAtMs: Long,
    nowMs: Long,
    speed: Float,
    playing: Boolean,
    durationMs: Long,
): Long {
    val elapsed = if (playing) ((nowMs - reportedAtMs) * speed).toLong() else 0L
    val position = (reportedMs + elapsed).coerceAtLeast(0L)
    return if (durationMs > 0) position.coerceAtMost(durationMs) else position
}

data class NowPlaying(
    val packageName: String,
    val title: String?,
    val artist: String?,
    val state: String,
    val positionMs: Long,
    val durationMs: Long,
)

/**
 * Follows the active media session (Phase 1, question 4).
 * Android only hands out other apps' sessions to apps with an enabled notification listener.
 */
object MediaWatcher {
    private val main = Handler(Looper.getMainLooper())
    private var manager: MediaSessionManager? = null
    private var controller: MediaController? = null

    private val sessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { sessions -> pick(sessions.orEmpty()) }

    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            ProbeLog.i("Media state ${stateName(state?.state)}, position ${state?.position}")
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) = logMetadata(metadata)

        override fun onSessionDestroyed() = ProbeLog.i("Media session ended")
    }

    /** Safe to call repeatedly; does nothing once running. */
    fun start(context: Context) {
        if (manager != null) return
        val sessionManager = context.getSystemService(MediaSessionManager::class.java)
        val listener = ComponentName(context, ProbeNotificationListener::class.java)
        try {
            sessionManager.addOnActiveSessionsChangedListener(sessionsListener, listener, main)
            manager = sessionManager
            ProbeLog.i("Media watcher started")
            pick(sessionManager.getActiveSessions(listener))
        } catch (e: SecurityException) {
            ProbeLog.i("Media watcher can't start: notification access is off")
        }
    }

    fun nowPlaying(): NowPlaying? {
        val c = controller ?: return null
        val state = c.playbackState
        val metadata = c.metadata
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val position = if (state == null) 0L else estimatePosition(
            reportedMs = state.position,
            reportedAtMs = state.lastPositionUpdateTime,
            nowMs = SystemClock.elapsedRealtime(),
            speed = state.playbackSpeed,
            playing = state.state == PlaybackState.STATE_PLAYING,
            durationMs = duration,
        )
        return NowPlaying(
            packageName = c.packageName,
            title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?: metadata?.description?.title?.toString(),
            artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: metadata?.description?.subtitle?.toString(),
            state = stateName(state?.state),
            positionMs = position,
            durationMs = duration,
        )
    }

    fun playPause() {
        val c = controller ?: return ProbeLog.i("Play/pause: no session")
        if (c.playbackState?.state == PlaybackState.STATE_PLAYING) {
            ProbeLog.i("Sending pause to ${c.packageName}")
            c.transportControls.pause()
        } else {
            ProbeLog.i("Sending play to ${c.packageName}")
            c.transportControls.play()
        }
    }

    fun next() {
        val c = controller ?: return ProbeLog.i("Next: no session")
        ProbeLog.i("Sending next to ${c.packageName}")
        c.transportControls.skipToNext()
    }

    fun previous() {
        val c = controller ?: return ProbeLog.i("Previous: no session")
        ProbeLog.i("Sending previous to ${c.packageName}")
        c.transportControls.skipToPrevious()
    }

    private fun pick(sessions: List<MediaController>) {
        val summary = sessions.joinToString { "${it.packageName} ${stateName(it.playbackState?.state)}" }
        ProbeLog.i("Active sessions: ${summary.ifEmpty { "none" }}")

        val best = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: sessions.firstOrNull()
        if (best?.sessionToken == controller?.sessionToken) return

        controller?.unregisterCallback(callback)
        controller = best
        if (best != null) {
            best.registerCallback(callback, main)
            ProbeLog.i("Following ${best.packageName}, actions ${best.playbackState?.actions}")
            logMetadata(best.metadata)
        }
    }

    /** Logs every metadata key, to see what could tell music apart from an ordinary video. */
    private fun logMetadata(metadata: MediaMetadata?) {
        if (metadata == null) return ProbeLog.i("Metadata: none")
        val parts = metadata.keySet().sorted().map { key ->
            val text = metadata.getText(key)
            when {
                text != null -> "$key=$text"
                key.contains("ART") || key.contains("ICON") -> "$key=<image>"
                else -> "$key=${metadata.getLong(key)}"
            }
        }
        ProbeLog.i("Metadata: ${parts.joinToString(", ")}")
    }

    private fun stateName(state: Int?): String = when (state) {
        null -> "NO_STATE"
        PlaybackState.STATE_NONE -> "NONE"
        PlaybackState.STATE_STOPPED -> "STOPPED"
        PlaybackState.STATE_PAUSED -> "PAUSED"
        PlaybackState.STATE_PLAYING -> "PLAYING"
        PlaybackState.STATE_FAST_FORWARDING -> "FAST_FORWARDING"
        PlaybackState.STATE_REWINDING -> "REWINDING"
        PlaybackState.STATE_BUFFERING -> "BUFFERING"
        PlaybackState.STATE_ERROR -> "ERROR"
        PlaybackState.STATE_CONNECTING -> "CONNECTING"
        PlaybackState.STATE_SKIPPING_TO_NEXT -> "SKIPPING_TO_NEXT"
        PlaybackState.STATE_SKIPPING_TO_PREVIOUS -> "SKIPPING_TO_PREVIOUS"
        else -> "STATE_$state"
    }
}
