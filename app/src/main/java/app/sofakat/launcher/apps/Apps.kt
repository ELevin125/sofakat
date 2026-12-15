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

data class DockApp(val packageName: String, val label: String, @DrawableRes val icon: Int)

object Apps {
    /** docs/DECISIONS.md: the dock apps, in order. Missing ones are skipped. */
    val dock = listOf(
        DockApp("com.google.android.youtube.tv", "YouTube", R.drawable.ic_app_youtube),
        DockApp("com.google.android.youtube.tvmusic", "YouTube Music", R.drawable.ic_app_youtube_music),
        DockApp("com.crunchyroll.crunchyroid", "Crunchyroll", R.drawable.ic_app_crunchyroll),
        DockApp("com.amazon.amazonvideo.livingroom", "Prime Video", R.drawable.ic_app_prime_video),
    )

    /** DESIGN.md: focus starts on the last app used, or YouTube Music the first time. */
    const val FIRST_FOCUS = "com.google.android.youtube.tvmusic"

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

    fun installedDock(context: Context): List<DockApp> =
        dock.filter { context.packageManager.getLeanbackLaunchIntentForPackage(it.packageName) != null }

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
                InstalledApp(pkg, label, iconFor(pkg, label, info.activityInfo.applicationInfo.loadIcon(pm)))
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

    fun start(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: Exception) {
        Log.w("Sofakat", "Couldn't open $intent", e)
        false
    }

    /** The app's own themed icon first, then ours, then its full-colour icon, then a letter. */
    private fun iconFor(packageName: String, label: String, drawable: Drawable?): AppIcon {
        val mono = (drawable as? AdaptiveIconDrawable)?.monochrome
        if (mono != null) return AppIcon.Monochrome(render(mono, 144))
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
