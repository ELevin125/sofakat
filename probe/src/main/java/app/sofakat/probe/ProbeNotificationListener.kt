package app.sofakat.probe

import android.service.notification.NotificationListenerService

/** Exists so Android lets us read media sessions. We ignore the notifications themselves. */
class ProbeNotificationListener : NotificationListenerService() {
    override fun onListenerConnected() {
        ProbeLog.init(this)
        ProbeLog.i("Notification listener connected")
        MediaWatcher.start(this)
    }

    override fun onListenerDisconnected() {
        ProbeLog.i("Notification listener disconnected")
    }
}
