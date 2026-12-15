package app.sofakat.probe

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/**
 * The full-screen test window drawn on top of whatever app is open (Phase 1, questions 2 and 3).
 *
 * It's an accessibility overlay, so the app underneath is never left: Android still
 * treats it as the app on screen and keeps it running.
 *
 * Two input modes, switchable on screen:
 * - Focusable: our window takes input focus like a normal window. Simplest, but the
 *   app underneath loses focus, which might make YouTube pause.
 * - Pass keys: our window never takes focus. The service catches D-pad keys and moves
 *   focus inside our window by hand, so the app underneath keeps focus.
 */
class Overlay(private val service: AccessibilityService) {
    private val windowManager = service.getSystemService(WindowManager::class.java)
    private val prefs = service.getSharedPreferences("probe", Context.MODE_PRIVATE)
    private val main = Handler(Looper.getMainLooper())

    private var root: FrameLayout? = null
    private lateinit var firstButton: View
    private lateinit var mediaText: TextView
    private lateinit var logText: TextView
    private var shownAt = 0L

    val isShowing get() = root != null

    var passKeysMode: Boolean
        get() = prefs.getBoolean("passKeys", false)
        private set(value) = prefs.edit().putBoolean("passKeys", value).apply()

    private var seeThrough: Boolean
        get() = prefs.getBoolean("seeThrough", false)
        set(value) = prefs.edit().putBoolean("seeThrough", value).apply()

    private val logListener = { refreshLog() }

    private val tick = object : Runnable {
        override fun run() {
            refreshMedia()
            main.postDelayed(this, 1000)
        }
    }

    fun show() {
        if (root != null) return
        val view = build()
        var flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        if (passKeysMode) flags = flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        val params = WindowManager.LayoutParams(
            MATCH_PARENT, MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT,
        )
        windowManager.addView(view, params)
        root = view
        shownAt = SystemClock.elapsedRealtime()
        ProbeLog.addListener(logListener)
        refreshLog()
        main.post(tick)
        firstButton.requestFocus()
        ProbeLog.i("Overlay shown, input mode: ${modeName()}")
    }

    fun hide(reason: String) {
        val view = root ?: return
        main.removeCallbacks(tick)
        ProbeLog.removeListener(logListener)
        windowManager.removeView(view)
        root = null
        val seconds = (SystemClock.elapsedRealtime() - shownAt) / 1000
        ProbeLog.i("Overlay hidden ($reason) after ${formatTime(seconds * 1000)}")
    }

    /**
     * Pass-keys mode only: the service hands us remote keys and we move focus ourselves.
     * Returns true for keys we used, so they don't reach the app underneath.
     */
    fun handleKey(event: KeyEvent): Boolean {
        val direction = when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> View.FOCUS_UP
            KeyEvent.KEYCODE_DPAD_DOWN -> View.FOCUS_DOWN
            KeyEvent.KEYCODE_DPAD_LEFT -> View.FOCUS_LEFT
            KeyEvent.KEYCODE_DPAD_RIGHT -> View.FOCUS_RIGHT
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                if (event.action == KeyEvent.ACTION_UP) root?.findFocus()?.performClick()
                return true
            }
            KeyEvent.KEYCODE_BACK -> {
                if (event.action == KeyEvent.ACTION_UP) hide("Back")
                return true
            }
            else -> return false // media and volume keys go through to the app
        }
        if (event.action == KeyEvent.ACTION_DOWN) {
            val current = root?.findFocus()
            if (current == null) firstButton.requestFocus()
            else current.focusSearch(direction)?.requestFocus()
        }
        return true
    }

    private fun modeName() = if (passKeysMode) "pass keys" else "focusable"

    private fun background() = if (seeThrough) 0xB0000000.toInt() else SURFACE

    private fun build(): FrameLayout {
        val c: Context = service

        // In focusable mode Back arrives here like in any window.
        val frame = object : FrameLayout(c) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK) {
                    if (event.action == KeyEvent.ACTION_UP) hide("Back")
                    return true
                }
                return super.dispatchKeyEvent(event)
            }
        }
        frame.setBackgroundColor(background())

        val left = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            clipChildren = false
            clipToPadding = false
        }
        fun section(title: String, vararg buttons: TextView) {
            left.addView(c.label(title, 14f))
            left.addView(c.buttonRow(*buttons))
        }

        val modeButton = c.probeButton("Input: ${modeName()}") {
            passKeysMode = !passKeysMode
            // Rebuild the window with the new focus flag.
            main.post { hide("switching input mode"); show() }
        }
        firstButton = modeButton
        section(
            "Window",
            modeButton,
            c.probeButton("Background: ${if (seeThrough) "see-through" else "solid"}") {
                seeThrough = !seeThrough
                frame.setBackgroundColor(background())
                ProbeLog.i("Background now ${if (seeThrough) "see-through" else "solid"}")
            },
            c.probeButton("Hide") { hide("Hide button") },
        )
        section(
            "Music",
            c.probeButton("Previous") { MediaWatcher.previous() },
            c.probeButton("Play / pause") { MediaWatcher.playPause() },
            c.probeButton("Next") { MediaWatcher.next() },
        )
        section(
            "Open app",
            c.probeButton("Crunchyroll") { openApp("com.crunchyroll.crunchyroid") },
            c.probeButton("YouTube Music") { openApp("com.google.android.youtube.tvmusic") },
            c.probeButton("YouTube") { openApp("com.google.android.youtube.tv") },
        )
        section(
            "Open settings",
            *Launch.settingsPages.map { (name, action) ->
                c.probeButton(name) {
                    hide("opened $name settings")
                    Launch.settings(service, action)
                }
            }.toTypedArray(),
        )

        mediaText = c.label("", 18f, ON_PILL)
        logText = c.label("", 13f)
        val right = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            addView(c.label("Now playing", 14f))
            addView(mediaText, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                bottomMargin = c.dp(16)
            })
            addView(c.label("Log", 14f))
            addView(logText)
        }

        val columns = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL
            clipChildren = false
            addView(left, LinearLayout.LayoutParams(WRAP_CONTENT, MATCH_PARENT))
            addView(right, LinearLayout.LayoutParams(0, MATCH_PARENT, 1f).apply {
                marginStart = c.dp(32)
            })
        }

        val page = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            clipChildren = false
            clipToPadding = false
            setPadding(c.dp(48), c.dp(27), c.dp(48), c.dp(27))
            addView(c.label("Sofakat probe. Back hides this screen.", 20f, ON_PILL))
            addView(columns, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f).apply {
                topMargin = c.dp(12)
            })
        }
        frame.addView(page, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        return frame
    }

    private fun openApp(packageName: String) {
        hide("opened $packageName")
        Launch.app(service, packageName)
    }

    private fun refreshMedia() {
        val upFor = formatTime(SystemClock.elapsedRealtime() - shownAt)
        val playing = MediaWatcher.nowPlaying()
        mediaText.text = if (playing == null) {
            "Nothing playing, or notification access is off\n\nScreen up for $upFor"
        } else {
            listOf(
                playing.title ?: "(no title)",
                playing.artist ?: "(no artist)",
                "${playing.state}  ${formatTime(playing.positionMs)} / ${formatTime(playing.durationMs)}",
                playing.packageName,
                "",
                "Screen up for $upFor",
            ).joinToString("\n")
        }
    }

    private fun refreshLog() {
        if (root == null) return
        logText.text = ProbeLog.recent(14).joinToString("\n")
    }
}
