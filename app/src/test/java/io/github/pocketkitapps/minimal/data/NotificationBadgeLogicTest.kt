package io.github.pocketkitapps.minimal.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationBadgeLogicTest {

    @Test
    fun countsClearableNotificationsPerPackage() {
        val counts = NotificationBadgeLogic.countByPackage(
            listOf(
                BadgeNotification(packageName = "chat.app"),
                BadgeNotification(packageName = "chat.app"),
                BadgeNotification(packageName = "mail.app"),
            ),
            ownPackage = "io.github.pocketkitapps.minimal",
        )
        assertEquals(mapOf("chat.app" to 2, "mail.app" to 1), counts)
    }

    @Test
    fun excludesOngoingForegroundNonClearableAndOwnPackage() {
        val counts = NotificationBadgeLogic.countByPackage(
            listOf(
                BadgeNotification(packageName = "vpn.app", ongoing = true),
                BadgeNotification(packageName = "music.app", foregroundService = true),
                BadgeNotification(packageName = "system.app", clearable = false),
                BadgeNotification(packageName = "io.github.pocketkitapps.minimal"),
                BadgeNotification(packageName = "chat.app"),
            ),
            ownPackage = "io.github.pocketkitapps.minimal",
        )
        assertEquals(mapOf("chat.app" to 1), counts)
        assertFalse(counts.containsKey("vpn.app"))
        assertFalse(counts.containsKey("music.app"))
        assertFalse(counts.containsKey("system.app"))
        assertFalse(counts.containsKey("io.github.pocketkitapps.minimal"))
    }

    @Test
    fun skipsGroupSummaryWhenChildNotificationsExist() {
        val counts = NotificationBadgeLogic.countByPackage(
            listOf(
                BadgeNotification(
                    packageName = "chat.app",
                    groupKey = "chat.app/messages",
                    groupSummary = true,
                ),
                BadgeNotification(packageName = "chat.app", groupKey = "chat.app/messages"),
                BadgeNotification(packageName = "chat.app", groupKey = "chat.app/messages"),
            ),
            ownPackage = "io.github.pocketkitapps.minimal",
        )
        assertEquals(mapOf("chat.app" to 2), counts)
    }

    @Test
    fun keepsLoneGroupSummaryWhenNoChildrenExist() {
        val counts = NotificationBadgeLogic.countByPackage(
            listOf(
                BadgeNotification(
                    packageName = "chat.app",
                    groupKey = "chat.app/messages",
                    groupSummary = true,
                ),
            ),
            ownPackage = "io.github.pocketkitapps.minimal",
        )
        assertEquals(mapOf("chat.app" to 1), counts)
    }

    @Test
    fun displayCountCapsAtNinetyNinePlus() {
        assertEquals("3", NotificationBadgeLogic.displayCount(3))
        assertEquals("99", NotificationBadgeLogic.displayCount(99))
        assertEquals("99+", NotificationBadgeLogic.displayCount(100))
        assertTrue(NotificationBadgeLogic.displayCount(250).endsWith("+"))
    }
}
