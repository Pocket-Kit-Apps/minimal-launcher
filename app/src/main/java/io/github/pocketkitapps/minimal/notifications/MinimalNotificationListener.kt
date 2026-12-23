package io.github.pocketkitapps.minimal.notifications

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import io.github.pocketkitapps.minimal.data.BadgeNotification
import io.github.pocketkitapps.minimal.data.NotificationBadgeLogic

class MinimalNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        publishActiveNotifications()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        publishActiveNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        publishActiveNotifications()
    }

    override fun onListenerDisconnected() {
        NotificationBadgeStore.clear()
    }

    private fun publishActiveNotifications() {
        val active = try {
            activeNotifications?.toList().orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
        val snapshots = active.mapNotNull(::toSnapshot)
        NotificationBadgeStore.update(
            NotificationBadgeLogic.countByPackage(snapshots, packageName),
        )
    }

    private fun toSnapshot(sbn: StatusBarNotification): BadgeNotification? {
        val notification = sbn.notification ?: return null
        val flags = notification.flags
        return BadgeNotification(
            packageName = sbn.packageName.orEmpty(),
            groupKey = sbn.groupKey,
            ongoing = flags and Notification.FLAG_ONGOING_EVENT != 0,
            foregroundService = flags and Notification.FLAG_FOREGROUND_SERVICE != 0,
            clearable = sbn.isClearable,
            groupSummary = flags and Notification.FLAG_GROUP_SUMMARY != 0,
        )
    }
}
