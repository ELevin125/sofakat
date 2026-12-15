package app.sofakat.launcher

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.sofakat.launcher.apps.Apps
import app.sofakat.launcher.home.ALL_APPS
import app.sofakat.launcher.home.FocusTarget
import app.sofakat.launcher.home.HomeActions
import app.sofakat.launcher.home.HomeContent
import app.sofakat.launcher.media.MediaSessions

/**
 * The home screen as a normal full-screen app. The key service brings it to the front
 * when Home is pressed and nothing is playing. It's "singleTask", so there's only ever one,
 * and apps opened from it stack on top: Back from an app comes back here.
 */
class HomeActivity : ComponentActivity(), HomeActions {
    // Compose redraws whatever reads these when they change.
    private var allAppsOpen by mutableStateOf(false)
    private var focusTarget by mutableStateOf(FocusTarget("", 0))
    private var refreshKey by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // Back closes All apps. On the home screen itself it does nothing, like any launcher.
            BackHandler { if (allAppsOpen) closeAllApps() }
            HomeContent(refreshKey, allAppsOpen, focusTarget, this)
        }
    }

    override fun onResume() {
        super.onResume()
        SelfRepair.ensureHomeServiceOn(this)
        // Usually started by MediaListener already; this covers access being switched on later.
        MediaSessions.start(this)
        refreshKey++
        focusLastApp()
    }

    /** Home pressed while we're already open: back to the plain home screen. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        allAppsOpen = false
        focusLastApp()
    }

    private fun focusLastApp() {
        focusTarget = FocusTarget(Apps.lastDockApp(this), focusTarget.key + 1)
    }

    override fun launch(packageName: String) {
        Apps.launchFromHome(this, packageName)
    }

    override fun openAllApps() {
        allAppsOpen = true
    }

    override fun closeAllApps() {
        allAppsOpen = false
        focusTarget = FocusTarget(ALL_APPS, focusTarget.key + 1)
    }

    /** The full settings screen is Phase 3. Until then this opens Android's settings. */
    override fun openSettings() {
        Apps.start(this, Intent(Settings.ACTION_SETTINGS))
    }

    override fun openNetworkSettings() {
        Apps.start(this, Intent(Settings.ACTION_WIFI_SETTINGS))
    }

    override fun playPause() = MediaSessions.playPause()

    override fun nextTrack() {
        MediaSessions.next()
    }

    override fun previousTrack() {
        MediaSessions.previous()
    }

    override fun seekBy(deltaMs: Long) = MediaSessions.seekBy(deltaMs)

    override fun stopPlayback() {
        MediaSessions.pause()
    }
}
