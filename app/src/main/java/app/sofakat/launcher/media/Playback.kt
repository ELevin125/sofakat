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
 * PLAN.md "Skips blink": on a skip, YouTube drops its session for about 0.6 s and reports
 * a blank title. Keep showing the last song through that, so the card doesn't flash empty.
 */
object SkipBlink {
    /** Phase 1 measured 0.6 s, but skips on the remote took up to 2 s. */
    const val HOLD_MS = 3_000L

    /** What the card shows now, and since when the player has gone quiet, if it has. */
    data class Shown(val playback: Playback, val quietSinceMs: Long? = null)

    fun next(shown: Shown?, latest: Playback?, nowMs: Long): Shown? {
        if (latest != null && latest.title.isNotBlank()) return Shown(latest)
        if (shown == null) return null
        val quietSince = shown.quietSinceMs ?: nowMs
        return if (nowMs - quietSince < HOLD_MS) shown.copy(quietSinceMs = quietSince) else null
    }
}
