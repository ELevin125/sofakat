package app.sofakat.launcher

import app.sofakat.launcher.screensaver.MusicMode
import android.view.KeyEvent
import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.sofakat.launcher.apps.Apps
import app.sofakat.launcher.home.ALL_APPS
import app.sofakat.launcher.home.AppMenu
import app.sofakat.launcher.home.FocusTarget
import app.sofakat.launcher.home.HomeActions
import app.sofakat.launcher.home.HomeContent
import app.sofakat.launcher.home.SETTINGS
import app.sofakat.launcher.settings.SettingsNav
import app.sofakat.launcher.settings.SettingsPage
import app.sofakat.launcher.media.MediaSessions
import app.sofakat.launcher.weather.WeatherReports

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
    private val settings = SettingsNav()
    private val appMenu = AppMenu()
    private val musicMode = MusicMode()

    // Android's permission dialog. Its answer comes back here; a yes starts the weather.
    private val askLocation = registerForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (allowed) WeatherReports.start(this)
    }

    private val askPhotos = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        settings.accessKey++
    }

    override fun requestPhotoAccess() = askPhotos.launch(Manifest.permission.READ_MEDIA_IMAGES)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        askForLocationOnce()
        setContent {
            // Back goes up a settings page or closes All apps. On the home screen itself it does
            // nothing, like any launcher.
            BackHandler { if (!settings.back() && !appMenu.close() && allAppsOpen) closeAllApps() }
            HomeContent(refreshKey, allAppsOpen, appMenu, settings, musicMode, focusTarget, this)
        }
    }

    override fun onResume() {
        super.onResume()
        SelfRepair.ensureHomeServiceOn(this)
        // Usually started by MediaListener already; this covers access being switched on later.
        MediaSessions.start(this)
        WeatherReports.start(this)
        refreshKey++
        focusLastApp()
        musicMode.stop()
        musicMode.hostVisible = true
    }

    override fun onPause() {
        super.onPause()
        musicMode.hostVisible = false
        musicMode.stop()
    }

    // Every key goes to music mode first, so a key that ends it does nothing else.
    override fun dispatchKeyEvent(event: KeyEvent): Boolean = musicMode.onKey(event) || super.dispatchKeyEvent(event)

    /** Home pressed while we're already open: back to the plain home screen. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        allAppsOpen = false
        appMenu.close()
        settings.close()
        musicMode.stop()
        focusLastApp()
    }

    /**
     * The weather needs the box's rough location. Asked once, on first launch; after a no, the
     * card stays empty until settings can search for a town instead (PLAN.md).
     */
    private fun askForLocationOnce() {
        if (WeatherReports.hasLocationPermission(this)) return
        val prefs = getSharedPreferences("sofakat", MODE_PRIVATE)
        if (prefs.getBoolean(KEY_ASKED_LOCATION, false)) return
        prefs.edit().putBoolean(KEY_ASKED_LOCATION, true).apply()
        askLocation.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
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

    override fun openSettings(page: SettingsPage) {
        allAppsOpen = false
        appMenu.close()
        settings.open(page)
        // When the panel closes and the dock comes back, focus lands on its Settings button.
        focusTarget = FocusTarget(SETTINGS, focusTarget.key + 1)
    }

    override fun previewScreensaver() = musicMode.startPreview()

    /** Settings stay open underneath, so Back from Android's settings returns to them. */
    override fun openAndroidSettings() {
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

    override fun openAppInfo(packageName: String) {
        Apps.start(this, Apps.appInfoIntent(packageName))
    }

    override fun uninstall(packageName: String) {
        Apps.start(this, Apps.uninstallIntent(packageName))
    }

    override fun stopPlayback() {
        MediaSessions.stop()
    }
}

private const val KEY_ASKED_LOCATION = "askedLocation"
