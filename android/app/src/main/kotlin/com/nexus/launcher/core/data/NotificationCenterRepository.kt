package com.nexus.launcher.core.data

import android.app.Notification
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap

/**
 * Privacy-first in-memory Notification Center repository.
 * - Requires explicit Notification Access grant AND user opt-in toggle.
 * - Never persists notification bodies to disk.
 * - Never transmits notification content off-device.
 * - Respects redaction for sensitive notification content.
 */
class NotificationCenterRepository(private val context: Context) {
    private val maxStoredNotifications = 40
    private val pendingIntents = ConcurrentHashMap<String, android.app.PendingIntent>()
    private var serviceRef: WeakReference<NexusMediaListenerService>? = null
    private var enabledByUser: Boolean = false
    private var redactSensitive: Boolean = true

    private val _state = MutableStateFlow(NotificationFeedState())
    val state: StateFlow<NotificationFeedState> = _state.asStateFlow()

    fun hasNotificationListenerAccess(): Boolean =
        context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)

    fun createNotificationAccessIntent(): Intent =
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)

    fun updatePrivacySettings(enabled: Boolean, redact: Boolean) {
        enabledByUser = enabled
        redactSensitive = redact
        if (!enabled) {
            pendingIntents.clear()
            _state.update {
                it.copy(
                    hasPermission = hasNotificationListenerAccess(),
                    isEnabledByUser = false,
                    items = emptyList(),
                    lastUpdatedMillis = System.currentTimeMillis()
                )
            }
        } else {
            refreshFromActiveService()
        }
    }

    fun attachService(service: NexusMediaListenerService) {
        serviceRef = WeakReference(service)
        refreshFromActiveService()
    }

    fun detachService(service: NexusMediaListenerService) {
        if (serviceRef?.get() === service) {
            serviceRef = null
        }
        pendingIntents.clear()
        _state.update {
            it.copy(
                hasPermission = hasNotificationListenerAccess(),
                isConnected = false,
                items = emptyList(),
                lastUpdatedMillis = System.currentTimeMillis()
            )
        }
    }

    fun refreshFromActiveService() {
        val hasPerm = hasNotificationListenerAccess()
        val service = serviceRef?.get()
        if (!hasPerm || !enabledByUser || service == null) {
            pendingIntents.clear()
            _state.update {
                it.copy(
                    hasPermission = hasPerm,
                    isConnected = service != null && hasPerm,
                    isEnabledByUser = enabledByUser,
                    items = emptyList(),
                    lastUpdatedMillis = System.currentTimeMillis()
                )
            }
            return
        }

        val active = runCatching { service.activeNotifications.orEmpty().toList() }
            .getOrDefault(emptyList())
        val mapped = active
            .filterNot { it.packageName == context.packageName }
            .sortedByDescending { it.postTime }
            .take(maxStoredNotifications)
            .map { sbn -> mapNotification(sbn) }

        val validKeys = mapped.mapTo(HashSet()) { it.key }
        pendingIntents.keys.retainAll(validKeys)

        _state.value = NotificationFeedState(
            hasPermission = true,
            isConnected = true,
            isEnabledByUser = true,
            items = mapped,
            lastUpdatedMillis = System.currentTimeMillis()
        )
    }

    fun onNotificationChanged() {
        if (!enabledByUser) return
        refreshFromActiveService()
    }

    fun dismissNotification(key: String): Boolean {
        val service = serviceRef?.get() ?: return false
        if (!hasNotificationListenerAccess() || !enabledByUser) return false
        return runCatching {
            service.cancelNotification(key)
            pendingIntents.remove(key)
            _state.update { cur -> cur.copy(items = cur.items.filterNot { it.key == key }) }
            true
        }.getOrDefault(false)
    }

    fun clearAllClearable(): Boolean {
        val service = serviceRef?.get() ?: return false
        if (!hasNotificationListenerAccess() || !enabledByUser) return false
        return runCatching {
            service.cancelAllNotifications()
            pendingIntents.clear()
            refreshFromActiveService()
            true
        }.getOrDefault(false)
    }

    fun openNotification(key: String): Boolean {
        val intent = pendingIntents[key] ?: return false
        return runCatching {
            intent.send()
            true
        }.getOrDefault(false)
    }

    private fun mapNotification(sbn: StatusBarNotification): LauncherNotificationItem {
        val notification = sbn.notification
        val extras = notification.extras
        val isPrivate = notification.visibility == Notification.VISIBILITY_PRIVATE ||
            notification.visibility == Notification.VISIBILITY_SECRET
        val shouldRedact = redactSensitive && isPrivate

        val rawTitle = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val rawText = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()

        val appLabel = runCatching {
            val pm = context.packageManager
            val info = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(sbn.packageName, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(sbn.packageName, 0)
            }
            pm.getApplicationLabel(info).toString()
        }.getOrElse {
            sbn.packageName.substringAfterLast('.')
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }

        val contentIntent = notification.contentIntent
        if (contentIntent != null) {
            pendingIntents[sbn.key] = contentIntent
        }

        return LauncherNotificationItem(
            key = sbn.key,
            packageName = sbn.packageName,
            appLabel = appLabel,
            title = if (shouldRedact) "Hidden notification" else rawTitle.ifBlank { appLabel },
            body = if (shouldRedact) "Sensitive content redacted by privacy setting." else rawText.take(220),
            postTimeMillis = sbn.postTime,
            groupKey = sbn.groupKey ?: sbn.packageName,
            isClearable = sbn.isClearable,
            isOngoing = sbn.isOngoing,
            category = notification.category.orEmpty(),
            hasContentIntent = contentIntent != null
        )
    }
}
