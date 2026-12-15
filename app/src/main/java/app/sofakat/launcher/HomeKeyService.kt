package app.sofakat.launcher

import app.sofakat.launcher.settings.LauncherSettings
import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import app.sofakat.launcher.media.BackgroundPlay
import app.sofakat.launcher.media.MediaSessions
import app.sofakat.launcher.weather.WeatherReports

/**
 * Makes Home open Sofakat instead of Google TV's home screen.
 *
 * An accessibility service sees remote keys before anything else does (Phase 1, question 1).
 * Android starts it by itself whenever it's enabled, including after a restart.
 * Google's launcher stays installed and untouched: if this service is off, or opening
 * our screen fails, Home goes through to Google TV as usual.
 *
 * While music plays, Home shows [MusicOverlay] over it instead, so it keeps playing.
 * Apps on this box stop when they leave the screen. [BackgroundPlay] says which apps count.
 */
class HomeKeyService : AccessibilityService() {
    private lateinit var overlay: MusicOverlay
    private var homeHandled = false
    private var lastOpened = 0L
    /** The package of the window in front, ours included. */
    private var frontPackage: String? = null

    override fun onServiceConnected() {
        overlay = MusicOverlay(this)
        MediaSessions.start(this)
        // Keeps the weather fresh while other apps are in front too.
        WeatherReports.start(this)
        // Shortly after the box starts, show our home instead of Google's.
        if (SystemClock.elapsedRealtime() < BOOT_WINDOW_MS) openHome("start-up")
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_HOME) return false
        // Decide on the press; the release gets the same answer.
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) homeHandled = onHome()
        return homeHandled
    }

    private fun onHome(): Boolean {
        if (overlay.isShowing) {
            overlay.reset()
            return true
        }
        val keepPlaying = LauncherSettings.choices(this).value?.keepPlaying ?: BackgroundPlay.DEFAULT
        if (BackgroundPlay.showOverlay(MediaSessions.playback.value, keepPlaying) && frontPackage != packageName) {
            try {
                overlay.show(frontPackage)
                return true
            } catch (e: Exception) {
                // Fall back to the normal home screen; the music stops, but Home still works.
                Log.w("Sofakat", "Couldn't show the overlay", e)
            }
        }
        return openHome("Home key")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        // Our own overlay sends these too. Only our home activity counts as us being in front.
        if (pkg != packageName || event.className == HomeActivity::class.java.name) frontPackage = pkg
        overlay.onWindowAppeared(pkg)
        // Some apps send you "home" without the Home key (an exit button, for example),
        // which opens Google TV's home. When that appears, show ours on top.
        if (pkg == GOOGLE_HOME_PACKAGE && event.className == GOOGLE_HOME_ACTIVITY) {
            overlay.hide("Google TV home appeared")
            openHome("Google TV home appeared")
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (::overlay.isInitialized) overlay.hide("service stopped")
        super.onDestroy()
    }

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
