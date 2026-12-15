package app.sofakat.launcher.apps

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.util.Log
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import app.sofakat.launcher.R

/** How an app's icon is drawn in its circle. DESIGN.md "Icons" gives the order to try. */
sealed interface AppIcon {
    /** One of our own symbols from assets/icons. Tinted like the rest of the UI. */
    data class Ours(@DrawableRes val res: Int) : AppIcon
    /** The app's themed (single-colour) icon. Also tinted. */
    data class Monochrome(val image: ImageBitmap) : AppIcon
    /** The app's normal full-colour icon. */
    data class Full(val image: ImageBitmap) : AppIcon
    data class Letter(val letter: String) : AppIcon
}

data class InstalledApp(val packageName: String, val label: String, val icon: AppIcon)

data class DockApp(val packageName: String, val label: String, val icon: AppIcon)

object Apps {
    /** docs/DECISIONS.md: the dock apps, in order. Missing ones are skipped. */
    val dock = listOf(
        DockApp("com.google.android.youtube.tv", "YouTube", AppIcon.Ours(R.drawable.ic_app_youtube)),
        DockApp("com.google.android.youtube.tvmusic", "YouTube Music", AppIcon.Ours(R.drawable.ic_app_youtube_music)),
        DockApp("com.crunchyroll.crunchyroid", "Crunchyroll", AppIcon.Ours(R.drawable.ic_app_crunchyroll)),
        DockApp("com.amazon.amazonvideo.livingroom", "Prime Video", AppIcon.Ours(R.drawable.ic_app_prime_video)),
    )

    /** DESIGN.md: focus starts on the last dock app used, or YouTube Music the first time. */
    private const val FIRST_FOCUS = "com.google.android.youtube.tvmusic"
    private const val KEY_LAST_APP = "lastDockApp"

    fun lastDockApp(context: Context): String =
        context.getSharedPreferences("sofakat", Context.MODE_PRIVATE).getString(KEY_LAST_APP, null) ?: FIRST_FOCUS

    /** Opens an app from the home screen, remembering it if it's in the dock. */
    fun launchFromHome(context: Context, packageName: String): Boolean {
        if (dock.any { it.packageName == packageName }) {
            context.getSharedPreferences("sofakat", Context.MODE_PRIVATE).edit().putString(KEY_LAST_APP, packageName).apply()
        }
        return launch(context, packageName)
    }

    private val ourIcons = mapOf(
        "com.google.android.youtube.tv" to R.drawable.ic_app_youtube,
        "com.google.android.youtube.tvmusic" to R.drawable.ic_app_youtube_music,
        "com.crunchyroll.crunchyroid" to R.drawable.ic_app_crunchyroll,
        "com.amazon.amazonvideo.livingroom" to R.drawable.ic_app_prime_video,
        "com.netflix.ninja" to R.drawable.ic_app_netflix,
        "com.spotify.tv.android" to R.drawable.ic_app_spotify,
        "com.plexapp.android" to R.drawable.ic_app_plex,
        "org.videolan.vlc" to R.drawable.ic_app_vlc,
        "tv.twitch.android.app" to R.drawable.ic_app_twitch,
        "tv.twitch.android.viewer" to R.drawable.ic_app_twitch,
        "com.showmax.app" to R.drawable.ic_app_showmax,
        "com.valvesoftware.steamlink" to R.drawable.ic_app_steam_link,
        "com.android.vending" to R.drawable.ic_app_play_store,
        "com.android.tv.settings" to R.drawable.ic_settings,
    )

    /** The dock apps that are installed, with their icons. Slow-ish, call off the main thread. */
    fun installedDock(context: Context): List<DockApp> {
        val pm = context.packageManager
        return dock.mapNotNull { app ->
            val intent = pm.getLeanbackLaunchIntentForPackage(app.packageName) ?: return@mapNotNull null
            val drawable = try { pm.getActivityIcon(intent) } catch (e: Exception) { null }
            app.copy(icon = iconFor(app.packageName, app.label, drawable))
        }
    }

    /** Every app with a TV launch entry: dock apps first in dock order, then A to Z. Slow-ish, call off the main thread. */
    fun installed(context: Context): List<InstalledApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val dockOrder = dock.map { it.packageName }
        return pm.queryIntentActivities(intent, 0)
            .distinctBy { it.activityInfo.packageName }
            .filter { it.activityInfo.packageName != context.packageName }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val label = info.loadLabel(pm).toString()
                InstalledApp(pkg, label, iconFor(pkg, label, info.loadIcon(pm)))
            }
            .sortedWith(
                compareBy<InstalledApp> { dockOrder.indexOf(it.packageName).let { i -> if (i < 0) Int.MAX_VALUE else i } }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.label },
            )
    }

    fun launch(context: Context, packageName: String): Boolean {
        val pm = context.packageManager
        val intent = pm.getLeanbackLaunchIntentForPackage(packageName)
            ?: pm.getLaunchIntentForPackage(packageName)
            ?: return false
        return start(context, intent)
    }

    fun appInfoIntent(packageName: String) =
        Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", packageName, null))

    /** Android shows its own "uninstall this app?" question. */
    fun uninstallIntent(packageName: String) = Intent(Intent.ACTION_DELETE, android.net.Uri.fromParts("package", packageName, null))

    fun start(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: Exception) {
        Log.w("Sofakat", "Couldn't open $intent", e)
        false
    }

    /**
     * DESIGN.md "Icons": the app's own themed icon, or a single-colour foreground that can stand
     * in for one, then ours, then its full-colour icon, then a letter.
     */
    private fun iconFor(packageName: String, label: String, drawable: Drawable?): AppIcon {
        val adaptive = drawable as? AdaptiveIconDrawable
        adaptive?.monochrome?.let { return AppIcon.Monochrome(render(it, 144)) }
        adaptive?.foreground?.let { foreground ->
            val image = render(foreground, 144)
            val pixels = IntArray(144 * 144).also { image.readPixels(it) }
            if (SingleColour.isSingleColour(pixels)) return AppIcon.Monochrome(image)
        }
        ourIcons[packageName]?.let { return AppIcon.Ours(it) }
        if (drawable != null) return AppIcon.Full(render(drawable, 112))
        return AppIcon.Letter(label.take(1).uppercase())
    }

    private fun render(drawable: Drawable, size: Int): ImageBitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(Canvas(bitmap))
        return bitmap.asImageBitmap()
    }
}
