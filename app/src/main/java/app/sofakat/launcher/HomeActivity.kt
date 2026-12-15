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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import app.sofakat.launcher.apps.Apps
import app.sofakat.launcher.apps.InstalledApp
import app.sofakat.launcher.home.ALL_APPS
import app.sofakat.launcher.home.FocusTarget
import app.sofakat.launcher.home.HomeActions
import app.sofakat.launcher.home.HomeScreen
import app.sofakat.launcher.home.Wallpapers
import app.sofakat.launcher.theme.Palettes
import app.sofakat.launcher.theme.SofakatTheme
import app.sofakat.launcher.theme.googleSansFlex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The home screen as a normal full-screen app. The key service brings it to the front
 * when Home is pressed. It's "singleTask", so there's only ever one, and apps opened
 * from it stack on top: Back from an app comes back here.
 */
class HomeActivity : ComponentActivity(), HomeActions {
    private val prefs by lazy { getSharedPreferences("sofakat", MODE_PRIVATE) }

    // Compose redraws whatever reads these when they change.
    private var allAppsOpen by mutableStateOf(false)
    private var focusTarget by mutableStateOf(FocusTarget(Apps.FIRST_FOCUS, 0))
    private var refreshKey by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Wallpaper and colour choice arrive with settings in Phase 3.
        val wallpaperName = Wallpapers.DUSK_COAST
        val palette = Palettes.parse(assets.open("palettes.json").bufferedReader().use { it.readText() })
            .getValue(wallpaperName)
            .pick(null)
        val fonts = googleSansFlex(assets)

        setContent {
            val wallpaper by produceState<ImageBitmap?>(null) {
                value = withContext(Dispatchers.IO) {
                    Wallpapers.load(this@HomeActivity, wallpaperName)?.asImageBitmap()
                }
            }
            // Reloaded each time home comes back, in case apps were installed or removed.
            val allApps by produceState(emptyList<InstalledApp>(), refreshKey) {
                value = withContext(Dispatchers.Default) { Apps.installed(this@HomeActivity) }
            }
            val dockApps by produceState(Apps.dock, refreshKey) {
                value = withContext(Dispatchers.Default) { Apps.installedDock(this@HomeActivity) }
            }

            // Back closes All apps. On the home screen itself it does nothing, like any launcher.
            BackHandler { if (allAppsOpen) closeAllApps() }

            SofakatTheme(palette, fonts) {
                HomeScreen(
                    wallpaper = wallpaper,
                    dockApps = dockApps,
                    allApps = allApps,
                    allAppsOpen = allAppsOpen,
                    focus = focusTarget,
                    actions = this,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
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
        val last = prefs.getString(KEY_LAST_APP, null) ?: Apps.FIRST_FOCUS
        focusTarget = FocusTarget(last, focusTarget.key + 1)
    }

    override fun launch(packageName: String) {
        if (Apps.dock.any { it.packageName == packageName }) {
            prefs.edit().putString(KEY_LAST_APP, packageName).apply()
        }
        Apps.launch(this, packageName)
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

    private companion object {
        const val KEY_LAST_APP = "lastDockApp"
    }
}
