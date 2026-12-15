package app.sofakat.launcher.media

import android.service.notification.NotificationListenerService
import app.sofakat.launcher.SelfRepair

/**
 * Exists because Android only lets apps with notification access read other apps' media
 * sessions. The notifications themselves are ignored.
 */
class MediaListener : NotificationListenerService() {
    override fun onListenerConnected() {
        MediaSessions.start(this)
        // Also starts after a restart, so it's a second chance to undo a force-close.
        SelfRepair.ensureHomeServiceOn(this)
    }
}
