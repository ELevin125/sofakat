package app.sofakat.probe

import android.content.Context
import android.content.Intent
import android.provider.Settings

/** Opening other apps and Android's settings pages (Phase 1, questions 5 and 8). */
object Launch {
    val settingsPages = listOf(
        "Main" to Settings.ACTION_SETTINGS,
        "Network" to Settings.ACTION_WIFI_SETTINGS,
        "Bluetooth" to Settings.ACTION_BLUETOOTH_SETTINGS,
        "Display" to Settings.ACTION_DISPLAY_SETTINGS,
        "Sound" to Settings.ACTION_SOUND_SETTINGS,
    )

    fun app(context: Context, packageName: String) {
        val pm = context.packageManager
        // TV apps usually register a "leanback" launch entry; fall back to the phone one.
        val intent = pm.getLeanbackLaunchIntentForPackage(packageName)
            ?: pm.getLaunchIntentForPackage(packageName)
            ?: return ProbeLog.i("No launch entry for $packageName")
        start(context, intent, packageName)
    }

    fun settings(context: Context, action: String) = start(context, Intent(action), action)

    private fun start(context: Context, intent: Intent, label: String) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val target = intent.resolveActivity(context.packageManager)
        ProbeLog.i("Open $label -> ${target?.flattenToShortString() ?: "nothing handles it"}")
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            ProbeLog.i("Open $label failed: ${e.javaClass.simpleName} ${e.message}")
        }
    }
}
