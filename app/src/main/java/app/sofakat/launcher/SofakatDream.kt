package app.sofakat.launcher

import android.service.dreams.DreamService
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import app.sofakat.launcher.media.MediaSessions
import app.sofakat.launcher.screensaver.ScreensaverContent
import app.sofakat.launcher.weather.WeatherReports

/**
 * Sofakat's screensaver. Android starts it after the box has been idle for a while, if it's
 * chosen as the screensaver (Settings → Screensaver, or Android's own settings). Any key ends it.
 */
class SofakatDream : DreamService() {
    // Compose needs a lifecycle to run in; a screensaver window has none of its own.
    private val owner = OverlayOwner()

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        MediaSessions.start(this)
        WeatherReports.start(this)
        owner.start()
        setContentView(
            ComposeView(this).apply {
                setViewTreeLifecycleOwner(owner)
                setViewTreeSavedStateRegistryOwner(owner)
                setContent { ScreensaverContent() }
            },
        )
    }

    override fun onDetachedFromWindow() {
        owner.stop()
        super.onDetachedFromWindow()
    }
}
