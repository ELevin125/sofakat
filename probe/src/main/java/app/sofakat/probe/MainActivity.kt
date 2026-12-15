package app.sofakat.probe

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.ComponentName
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.widget.LinearLayout
import android.widget.TextView

/** The probe's own screen: shows whether its services are on and the live log. */
class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var log: TextView
    private val logListener = { log.text = ProbeLog.recent(18).joinToString("\n") }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProbeLog.init(this)

        status = label("", 18f, ON_PILL)
        log = label("", 13f)
        val buttons = buttonRow(
            probeButton("Show test screen") {
                val service = ProbeAccessibilityService.instance
                if (service == null) ProbeLog.i("Accessibility service isn't running")
                else service.showOverlay()
            },
            probeButton("Accessibility settings") {
                Launch.settings(this, Settings.ACTION_ACCESSIBILITY_SETTINGS)
            },
            probeButton("Notification access") {
                Launch.settings(this, Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            },
            probeButton("Check location") { checkLocation() },
            probeButton("Refresh") { refresh() },
        )

        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            clipChildren = false
            clipToPadding = false
            setBackgroundColor(SURFACE)
            setPadding(dp(48), dp(27), dp(48), dp(27))
            addView(label("Sofakat probe", 28f, PRIMARY))
            addView(status)
            addView(buttons)
            addView(label("Log", 14f))
            addView(log)
        })
        buttons.getChildAt(0).requestFocus()
    }

    override fun onResume() {
        super.onResume()
        ProbeLog.addListener(logListener)
        MediaWatcher.start(this)
        refresh()
        logListener()
    }

    override fun onPause() {
        ProbeLog.removeListener(logListener)
        super.onPause()
    }

    /**
     * Phase 1, question 9: can the box tell us roughly where it is, for the weather?
     * Logs only whether a location came back and how good it is, never the coordinates.
     */
    private fun checkLocation() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ProbeLog.i("Asking for location permission")
            requestPermissions(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION), LOCATION_REQUEST)
            return
        }
        val manager = getSystemService(LocationManager::class.java)
        val enabled = manager.getProviders(true)
        ProbeLog.i("Location switched on: ${manager.isLocationEnabled}. Providers ${manager.allProviders}, enabled $enabled")

        for (provider in manager.allProviders) {
            val last = try {
                manager.getLastKnownLocation(provider)
            } catch (e: SecurityException) {
                ProbeLog.i("Last known from $provider: not allowed (${e.message})")
                continue
            }
            ProbeLog.i("Last known from $provider: ${describe(last)}")
        }

        val provider = enabled.firstOrNull { it != LocationManager.PASSIVE_PROVIDER }
            ?: return ProbeLog.i("No active provider to ask for a fresh location")
        ProbeLog.i("Asking $provider for a fresh location")
        manager.getCurrentLocation(provider, null, mainExecutor) { location ->
            ProbeLog.i("Fresh from $provider: ${describe(location)}")
        }
    }

    private fun describe(location: Location?): String {
        if (location == null) return "none"
        val ageMinutes = (SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos) / 60_000_000_000
        return "found, accurate to ${location.accuracy.toInt()} m, $ageMinutes min old"
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != LOCATION_REQUEST) return
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) checkLocation()
        else ProbeLog.i("Location permission refused")
    }

    private fun refresh() {
        val listener = ComponentName(this, ProbeNotificationListener::class.java)
        val notificationAccess = getSystemService(NotificationManager::class.java)
            .isNotificationListenerAccessGranted(listener)
        val serviceRunning = ProbeAccessibilityService.instance != null
        status.text = listOf(
            "Accessibility service: ${if (serviceRunning) "running" else "off"}",
            "Notification access: ${if (notificationAccess) "on" else "off"}",
        ).joinToString("\n")
    }

    private companion object {
        const val LOCATION_REQUEST = 1
    }
}
