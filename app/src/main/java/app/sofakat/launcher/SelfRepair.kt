package app.sofakat.launcher

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import android.util.Log

/**
 * Force-closing Sofakat makes Android switch its Home service off, so Home goes to
 * Google TV until it's switched back on. With WRITE_SECURE_SETTINGS, granted once over
 * adb (PLAN.md), Sofakat switches it back on by itself whenever it starts.
 */
object SelfRepair {
    fun ensureHomeServiceOn(context: Context) {
        if (context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) != PackageManager.PERMISSION_GRANTED) return
        val resolver = context.contentResolver
        val ours = ComponentName(context, HomeKeyService::class.java).flattenToString()
        val current = Settings.Secure.getString(resolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        val wanted = withService(current, ours)
        if (wanted == current) return
        try {
            Settings.Secure.putString(resolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, wanted)
            Settings.Secure.putInt(resolver, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
            Log.i("Sofakat", "Switched the Home service back on")
        } catch (e: SecurityException) {
            Log.w("Sofakat", "Couldn't switch the Home service back on", e)
        }
    }

    /**
     * The enabled-services list with [ours] added, keeping anyone else's. The list is
     * colon-separated, and Android may write our entry in its short form ("pkg/.Class").
     */
    fun withService(current: String?, ours: String): String {
        val entries = current.orEmpty().split(':').filter { it.isNotBlank() }
        val shortForm = ours.replace("/${ours.substringBefore('/')}.", "/.")
        if (entries.any { it == ours || it == shortForm }) return current.orEmpty()
        return (entries + ours).joinToString(":")
    }
}
