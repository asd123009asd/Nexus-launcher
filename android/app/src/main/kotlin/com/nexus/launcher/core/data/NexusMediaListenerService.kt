package com.nexus.launcher.core.data

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.nexus.launcher.NexusApplication

/**
 * Optional NotificationListenerService powering both:
 * 1) Active MediaSessionManager playback controls (Media Center)
 * 2) In-memory Notification Center when explicitly enabled by the user
 *
 * Privacy guarantees:
 * - Never enabled automatically; requires explicit grant in Android Notification Access settings.
 * - Never writes notification bodies to disk.
 * - Never transmits notification content to any external server.
 */
class NexusMediaListenerService : NotificationListenerService() {

    private val notificationRepository: NotificationCenterRepository?
        get() = (applicationContext as? NexusApplication)?.notificationRepository

    override fun onListenerConnected() {
        super.onListenerConnected()
        notificationRepository?.attachService(this)
    }

    override fun onListenerDisconnected() {
        notificationRepository?.detachService(this)
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn != null) {
            notificationRepository?.onNotificationChanged()
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        if (sbn != null) {
            notificationRepository?.onNotificationChanged()
        }
    }
}
