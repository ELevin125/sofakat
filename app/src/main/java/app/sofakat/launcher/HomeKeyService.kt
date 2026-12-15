package app.sofakat.launcher

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

/**
 * Makes Home open Sofakat instead of Google TV's home screen.
 *
 * An accessibility service sees remote keys before anything else does (Phase 1, question 1).
 * Android starts it by itself whenever it's enabled, including after a restart.
 * Google's launcher stays installed and untouched: if this service is off, or opening
 * our screen fails, Home goes through to Google TV as usual.
 */
class HomeKeyService : AccessibilityService() {
    private var homeHandled = false
    private var lastOpened = 0L

    override fun onServiceConnected() {
        // Shortly after the box starts, show our home instead of Google's.
        if (SystemClock.elapsedRealtime() < BOOT_WINDOW_MS) openHome("start-up")
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_HOME) return false
        // Decide on the press; the release gets the same answer.
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) homeHandled = openHome("Home key")
        return homeHandled
    }

    /**
     * Some apps send you "home" without the Home key (an exit button, for example),
     * which opens Google TV's home. When that appears, show ours on top.
     */
    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        if (event.packageName == GOOGLE_HOME_PACKAGE && event.className == GOOGLE_HOME_ACTIVITY) {
            openHome("Google TV home appeared")
        }
    }

    override fun onInterrupt() = Unit

    private fun openHome(reason: String): Boolean {
        val now = SystemClock.elapsedRealtime()
        // Guard against a loop if our screen keeps failing and Google's keeps reappearing.
        if (now - lastOpened < 1500 && reason != "Home key") return false
        lastOpened = now
        return try {
            startActivity(Intent(this, HomeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e: Exception) {
            Log.w("Sofakat", "Couldn't open home ($reason)", e)
            false
        }
    }

    private companion object {
        const val BOOT_WINDOW_MS = 3 * 60 * 1000L
        const val GOOGLE_HOME_PACKAGE = "com.google.android.apps.tv.launcherx"
        const val GOOGLE_HOME_ACTIVITY = "com.google.android.apps.tv.launcherx.home.HomeActivity"
    }
}
