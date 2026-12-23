package io.github.pocketkitapps.minimal.data

data class BadgeNotification(
    val packageName: String,
    val groupKey: String? = null,
    val ongoing: Boolean = false,
    val foregroundService: Boolean = false,
    val clearable: Boolean = true,
    val groupSummary: Boolean = false,
)

/**
 * Pure notification badge counting used by the listener and unit tests.
 */
object NotificationBadgeLogic {
    fun countByPackage(
        notifications: List<BadgeNotification>,
        ownPackage: String,
    ): Map<String, Int> {
        val eligible = notifications.filter { notification ->
            notification.packageName.isNotBlank() &&
                notification.packageName != ownPackage &&
                !notification.ongoing &&
                !notification.foregroundService &&
                notification.clearable
        }
        val groupsWithChildren = eligible
            .filter { !it.groupSummary && !it.groupKey.isNullOrBlank() }
            .map { it.packageName to it.groupKey }
            .toSet()
        return eligible
            .filterNot { notification ->
                notification.groupSummary &&
                    (notification.packageName to notification.groupKey) in groupsWithChildren
            }
            .groupingBy { it.packageName }
            .eachCount()
    }

    fun displayCount(count: Int): String = if (count > 99) "99+" else count.toString()
}
