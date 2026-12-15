package app.sofakat.probe

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

/**
 * Sees every remote key before the app in front does (Phase 1, questions 1, 3 and 7).
 *
 * Android starts this service by itself whenever it's enabled in accessibility settings,
 * including after a restart, so there's no boot receiver.
 */
class ProbeAccessibilityService : AccessibilityService() {
    private var overlay: Overlay? = null
    private var homeHandled = false

    override fun onServiceConnected() {
        ProbeLog.init(this)
        overlay = Overlay(this)
        instance = this
        ProbeLog.i("Accessibility service connected, ${SystemClock.elapsedRealtime() / 1000}s after boot")
        MediaWatcher.start(this)
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val overlay = overlay ?: return false
        val showing = overlay.isShowing
        ProbeLog.i(describe(event) + if (showing) "  [on our screen]" else "")

        if (event.keyCode in HOME_KEYS) {
            // Decide on the first press; the matching key-up gets the same answer.
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                homeHandled = showOverlay()
            }
            // If the overlay failed, let Home through so the TV is never stuck.
            return homeHandled
        }

        if (showing && overlay.passKeysMode) return overlay.handleKey(event)
        return false
    }

    /** Logs which app comes to the front, e.g. whether Google TV's home still appears. */
    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            ProbeLog.i("Window: ${event.packageName}/${event.className}")
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        ProbeLog.i("Accessibility service stopped")
        overlay?.hide("service stopped")
        instance = null
        super.onDestroy()
    }

    fun showOverlay(): Boolean = try {
        overlay?.show()
        true
    } catch (e: Exception) {
        ProbeLog.i("Couldn't show overlay: ${e.javaClass.simpleName} ${e.message}")
        false
    }

    private fun describe(event: KeyEvent): String {
        val action = when (event.action) {
            KeyEvent.ACTION_DOWN -> "down"
            KeyEvent.ACTION_UP -> "up"
            else -> "action ${event.action}"
        }
        val repeat = if (event.repeatCount > 0) " repeat ${event.repeatCount}" else ""
        return "Key ${KeyEvent.keyCodeToString(event.keyCode)} (${event.keyCode}) $action$repeat" +
            ", scan ${event.scanCode}, from ${event.device?.name ?: "unknown"}"
    }

    companion object {
        /** Some Xiaomi remotes send ALL_APPS for their Home button. */
        val HOME_KEYS = setOf(KeyEvent.KEYCODE_HOME, KeyEvent.KEYCODE_ALL_APPS)

        /** Set while the service is running, so the probe's own screen can open the overlay. */
        var instance: ProbeAccessibilityService? = null
            private set
    }
}
