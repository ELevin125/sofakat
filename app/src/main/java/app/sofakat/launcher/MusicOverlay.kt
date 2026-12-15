package app.sofakat.launcher

import app.sofakat.launcher.screensaver.MusicMode
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.KeyEvent
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import app.sofakat.launcher.apps.Apps
import app.sofakat.launcher.home.ALL_APPS
import app.sofakat.launcher.home.AppMenu
import app.sofakat.launcher.home.FocusTarget
import app.sofakat.launcher.home.HomeActions
import app.sofakat.launcher.home.HomeContent
import app.sofakat.launcher.home.SETTINGS
import app.sofakat.launcher.settings.SettingsNav
import app.sofakat.launcher.settings.SettingsPage
import app.sofakat.launcher.media.BackgroundPlay
import app.sofakat.launcher.media.MediaSessions

/**
 * The home screen drawn over the app that's playing (PLAN.md Phase 4).
 *
 * It's an accessibility overlay, so Android still counts the app underneath as the one on
 * screen and lets it keep playing (Phase 1, questions 2 and 3). Back closes it and returns
 * to that app. Opening another app closes it once the new app's window appears, so the
 * playing app doesn't flash up in between.
 */
class MusicOverlay(private val context: Context) : HomeActions {
    private val windowManager = context.getSystemService(WindowManager::class.java)
    private val main = Handler(Looper.getMainLooper())

    private var root: FrameLayout? = null
    private var owner: OverlayOwner? = null

    private var allAppsOpen by mutableStateOf(false)
    private val appMenu = AppMenu()
    private val musicMode = MusicMode()
    private var focusTarget by mutableStateOf(FocusTarget("", 0))
    private var refreshKey by mutableIntStateOf(0)
    private val settings = SettingsNav()

    /** The app that was playing underneath when we opened. */
    private var underneath: String? = null
    /** Set after opening something: which window to wait for before closing. */
    private var waitingFor: ((String) -> Boolean)? = null
    private val closeAnyway = Runnable { hide("the opened app took too long") }

    val isShowing get() = root != null

    fun show(appUnderneath: String?) {
        if (root != null) return
        underneath = appUnderneath
        waitingFor = null
        allAppsOpen = false
        appMenu.close()
        settings.close()
        musicMode.stop()
        musicMode.hostVisible = true
        refreshKey++
        focusTarget = FocusTarget(Apps.lastDockApp(context), focusTarget.key + 1)

        val lifecycleOwner = OverlayOwner().also { it.start() }
        val compose = ComposeView(context).apply {
            setContent { HomeContent(refreshKey, allAppsOpen, appMenu, settings, musicMode, focusTarget, this@MusicOverlay) }
        }
        // A window outside an activity has no Back handling, so catch Back here.
        val frame = object : FrameLayout(context) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (musicMode.onKey(event)) return true
                if (event.keyCode == KeyEvent.KEYCODE_BACK) {
                    if (event.action == KeyEvent.ACTION_UP) {
                        when {
                            settings.back() -> Unit
                            appMenu.close() -> Unit
                            allAppsOpen -> closeAllApps()
                            else -> hide("Back")
                        }
                    }
                    return true
                }
                return super.dispatchKeyEvent(event)
            }
        }
        frame.setViewTreeLifecycleOwner(lifecycleOwner)
        frame.setViewTreeSavedStateRegistryOwner(lifecycleOwner)
        frame.addView(compose, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))

        // Focusable, so the D-pad drives our screen. Phase 1 showed music keeps playing.
        val params = WindowManager.LayoutParams(
            MATCH_PARENT, MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.OPAQUE,
        )
        windowManager.addView(frame, params)
        root = frame
        owner = lifecycleOwner
        compose.requestFocus()
    }

    fun hide(reason: String) {
        val view = root ?: return
        main.removeCallbacks(closeAnyway)
        windowManager.removeView(view)
        owner?.stop()
        root = null
        owner = null
        waitingFor = null
        musicMode.hostVisible = false
        musicMode.stop()
        Log.i("Sofakat", "Overlay closed: $reason")
    }

    /** Home pressed while we're up: back to the plain home screen. */
    fun reset() {
        allAppsOpen = false
        musicMode.stop()
        appMenu.close()
        settings.close()
        focusTarget = FocusTarget(Apps.lastDockApp(context), focusTarget.key + 1)
    }

    /** From the key service: another app's window came to the front. */
    fun onWindowAppeared(packageName: String) {
        if (waitingFor?.invoke(packageName) != true) return
        waitingFor = null
        // The window exists but may not have drawn yet. Closing at once flashed the app underneath.
        main.removeCallbacks(closeAnyway)
        main.postDelayed({ hide("$packageName opened") }, DRAW_DELAY_MS)
    }

    /** Opens something, then closes once a window [isIt] accepts appears, or after 4 seconds. */
    private fun openThenClose(
        isIt: (String) -> Boolean = { it != context.packageName && it != underneath },
        open: () -> Boolean,
    ) {
        if (!open()) return
        waitingFor = isIt
        main.removeCallbacks(closeAnyway)
        main.postDelayed(closeAnyway, 4_000)
    }

    override fun launch(packageName: String) {
        // The app that's playing is already underneath us. Opening it again would restart it.
        val playing = MediaSessions.playback.value?.packageName
        if (playing != null && BackgroundPlay.isPlayingApp(packageName, playing)) {
            hide("back to $packageName")
            return
        }
        openThenClose { Apps.launchFromHome(context, packageName) }
    }

    override fun openAllApps() {
        allAppsOpen = true
    }

    override fun closeAllApps() {
        allAppsOpen = false
        focusTarget = FocusTarget(ALL_APPS, focusTarget.key + 1)
    }

    override fun openSettings(page: SettingsPage) {
        allAppsOpen = false
        appMenu.close()
        settings.open(page)
        focusTarget = FocusTarget(SETTINGS, focusTarget.key + 1)
    }

    /** An overlay can't show Android's permission dialog, so this opens Sofakat's permissions page. */
    override fun requestPhotoAccess() = openThenClose {
        Apps.start(context, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", context.packageName, null)))
    }

    override fun previewScreensaver() = musicMode.startPreview()

    override fun openAndroidSettings() = openThenClose { Apps.start(context, Intent(Settings.ACTION_SETTINGS)) }

    override fun openAppInfo(packageName: String) = openThenClose { Apps.start(context, Apps.appInfoIntent(packageName)) }

    override fun uninstall(packageName: String) = openThenClose { Apps.start(context, Apps.uninstallIntent(packageName)) }

    override fun openNetworkSettings() = openThenClose { Apps.start(context, Intent(Settings.ACTION_WIFI_SETTINGS)) }

    override fun playPause() = MediaSessions.playPause()

    override fun nextTrack() {
        MediaSessions.next()
    }

    override fun previousTrack() {
        MediaSessions.previous()
    }

    override fun seekBy(deltaMs: Long) = MediaSessions.seekBy(deltaMs)

    override fun stopPlayback() {
        // The card goes at once; the swap to the home activity underneath happens unseen.
        MediaSessions.stop()
        openThenClose({ it == context.packageName }) {
            Apps.start(context, Intent(context, HomeActivity::class.java))
        }
    }
}

private const val DRAW_DELAY_MS = 400L

/** Compose needs a lifecycle to run in. An activity has one; an overlay window needs its own. */
internal class OverlayOwner : SavedStateRegistryOwner {
    private val registry = LifecycleRegistry(this)
    private val savedState = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry get() = savedState.savedStateRegistry

    fun start() {
        savedState.performRestore(null)
        registry.currentState = Lifecycle.State.RESUMED
    }

    fun stop() {
        registry.currentState = Lifecycle.State.DESTROYED
    }
}
