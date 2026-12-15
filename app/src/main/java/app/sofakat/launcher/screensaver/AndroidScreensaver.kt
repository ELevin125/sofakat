package app.sofakat.launcher.screensaver

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import android.util.Log
import app.sofakat.launcher.SofakatDream

/**
 * Android's own screensaver settings. Only one screensaver runs at a time; choosing ours
 * replaces Google's Ambient mode, and switching it off puts back whatever was there before.
 * Changing them needs the secure-settings permission from INSTALL.md.
 */
object AndroidScreensaver {
    // Android's names for these settings. They're hidden from apps' public API but stable.
    private const val COMPONENTS = "screensaver_components"
    private const val ENABLED = "screensaver_enabled"
    private const val PREFS = "screensaver"
    private const val KEY_PREVIOUS = "previousComponents"

    private fun ours(context: Context) = ComponentName(context, SofakatDream::class.java).flattenToString()

    fun canChange(context: Context) =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    fun isOurs(context: Context): Boolean =
        Settings.Secure.getString(context.contentResolver, COMPONENTS)?.split(',')?.firstOrNull() == ours(context)

    /** Returns whether it worked. */
    fun setOurs(context: Context, on: Boolean): Boolean = try {
        val resolver = context.contentResolver
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (on) {
            if (!isOurs(context)) {
                prefs.edit().putString(KEY_PREVIOUS, Settings.Secure.getString(resolver, COMPONENTS)).apply()
            }
            Settings.Secure.putString(resolver, COMPONENTS, ours(context))
            Settings.Secure.putInt(resolver, ENABLED, 1)
        } else {
            // Null puts back Android's default, Google's Ambient mode.
            Settings.Secure.putString(resolver, COMPONENTS, prefs.getString(KEY_PREVIOUS, null))
        }
        true
    } catch (e: SecurityException) {
        Log.w("Sofakat", "Couldn't change the screensaver", e)
        false
    }

    /** Idle minutes before any screensaver starts; on a TV that's Android's screen timeout. */
    fun startAfterMinutes(context: Context): Int =
        Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 10 * 60_000) / 60_000

    /** Returns whether it worked. */
    fun setStartAfterMinutes(context: Context, minutes: Int): Boolean = try {
        Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, minutes * 60_000)
    } catch (e: Exception) {
        Log.w("Sofakat", "Couldn't change when the screensaver starts", e)
        false
    }
}
