package app.sofakat.launcher.media

import androidx.compose.ui.graphics.ImageBitmap

/** What a player reported last. Plain data, so the rules below can be tested off the box. */
data class Playback(
    val packageName: String,
    val title: String,
    val artist: String,
    val art: ImageBitmap?,
    val playing: Boolean,
    /** Position at [reportedAtMs], on the elapsedRealtime clock. */
    val positionMs: Long,
    val reportedAtMs: Long,
    val speed: Float,
    val durationMs: Long,
    /** Stopped from our card: hide it now, without the skip hold. */
    val stopped: Boolean = false,
) {
    fun positionAt(nowMs: Long) = estimatePosition(positionMs, reportedAtMs, nowMs, speed, playing, durationMs)
}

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

/**
 * Where a seek of [deltaMs] from [positionMs] lands, kept inside the song. An unknown
 * duration (0) only stops it going below zero.
 */
fun seekTarget(positionMs: Long, deltaMs: Long, durationMs: Long): Long {
    val target = (positionMs + deltaMs).coerceAtLeast(0L)
    return if (durationMs > 0) target.coerceAtMost(durationMs) else target
}

/**
 * Keeps the card hidden after Stop until the app plays again. The player can still report
 * "playing" for a moment after the pause is sent, so only playing after a pause counts as
 * playing again. Keyed by app, as one app can swap media sessions mid-stop.
 */
class StopLatch {
    private var stoppedApp: String? = null
    private var pauseSeen = false

    fun stop(packageName: String) {
        stoppedApp = packageName
        pauseSeen = false
    }

    fun isStopped(packageName: String, playing: Boolean): Boolean {
        if (packageName != stoppedApp) return false
        if (!playing) {
            pauseSeen = true
            return true
        }
        if (!pauseSeen) return true // the pause hasn't landed yet
        stoppedApp = null // played again
        return false
    }
}

/**
 * PLAN.md "Skips blink": on a skip, YouTube drops its session for about 0.6 s and reports
 * a blank title. Keep showing the last song through that, so the card doesn't flash empty.
 */
object SkipBlink {
    /**
     * Phase 1 measured 0.6 s, but skips on the remote took up to 2 s, and so did a song
     * ending on its own (0.7 s without a session, then 1.3 s without a title). Doubled for
     * slow loads.
     */
    const val HOLD_MS = 6_000L

    /** What the card shows now, and since when the player has gone quiet, if it has. */
    data class Shown(val playback: Playback, val quietSinceMs: Long? = null)

    fun next(shown: Shown?, latest: Playback?, nowMs: Long): Shown? {
        if (latest != null && latest.stopped) return null
        if (latest != null && latest.title.isNotBlank()) return Shown(latest)
        if (shown == null) return null
        val quietSince = shown.quietSinceMs ?: nowMs
        return if (nowMs - quietSince < HOLD_MS) shown.copy(quietSinceMs = quietSince) else null
    }
}
