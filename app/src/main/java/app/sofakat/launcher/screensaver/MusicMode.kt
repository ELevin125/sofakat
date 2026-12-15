package app.sofakat.launcher.screensaver

import android.os.SystemClock
import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Sofakat's screensaver drawn inside the home screen, for when music plays underneath.
 * Android's own screensaver opens as a screen of its own, which sends the music app to the
 * background and pauses it. So while music plays on Home, the screen is kept awake and this
 * takes over after a minute instead. Held by the home activity and the overlay, which pass it
 * every key first.
 */
class MusicMode {
    var active by mutableStateOf(false)
        private set

    /** When a key was last pressed, on the elapsedRealtime clock. */
    var lastKeyMs by mutableLongStateOf(SystemClock.elapsedRealtime())
        private set

    /** Opened from settings to see the screensaver: stays up without music. */
    var preview by mutableStateOf(false)
        private set

    /** Whether the home screen is on screen at all. Set by its host. */
    var hostVisible by mutableStateOf(false)

    /** The key that ended music mode: its repeats and release are dropped too. */
    private var swallowing = false

    /** Returns true if the key was used up waking from music mode. */
    fun onKey(event: KeyEvent): Boolean {
        lastKeyMs = SystemClock.elapsedRealtime()
        if (swallowing) {
            if (event.action == KeyEvent.ACTION_UP) swallowing = false
            return true
        }
        if (active && event.action == KeyEvent.ACTION_DOWN) {
            active = false
            preview = false
            swallowing = true
            return true
        }
        return false
    }

    fun start() {
        active = true
    }

    fun startPreview() {
        preview = true
        active = true
    }

    /** Back to the home screen, with the idle minute starting over. */
    fun stop() {
        active = false
        preview = false
        swallowing = false
        lastKeyMs = SystemClock.elapsedRealtime()
    }

    companion object {
        const val IDLE_MS = 60_000L
        /** A short gap between songs isn't the music stopping. */
        const val STOPPED_GRACE_MS = 10_000L
    }
}
