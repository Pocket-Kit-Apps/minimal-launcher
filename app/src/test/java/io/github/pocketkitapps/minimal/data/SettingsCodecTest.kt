package io.github.pocketkitapps.minimal.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsCodecTest {

    @Test
    fun defaultsShowWebAppsTabAndEmptyHubUrl() {
        val settings = SettingsCodec.decode(null)
        assertTrue(settings.showWebAppsTab)
        assertEquals("", settings.hubUrl)
        assertFalse(settings.hideStatusBar)
        assertTrue(settings.showHeader)
        assertTrue(settings.showHeaderBattery)
        assertEquals(NotificationBadgeMode.OFF, settings.notificationBadgeMode)
        assertTrue(settings.openWebAppsInWebView)
        assertEquals(HomeTileId.defaultOrder, settings.homeTiles)
        assertTrue(settings.allowLandscape)
        assertFalse(settings.keepScreenOnWhileChargingLandscape)
    }

    @Test
    fun toggleAndHubUrlRoundTripThroughPersistence() {
        var settings = LauncherSettings()
        settings = SettingsCodec.withShowWebAppsTab(settings, false)
        settings = SettingsCodec.withHubUrl(settings, " https://pocket-kit-apps.github.io/ ")

        val restored = SettingsCodec.decode(SettingsCodec.encode(settings))
        assertFalse(restored.showWebAppsTab)
        assertEquals("https://pocket-kit-apps.github.io/", restored.hubUrl)
    }

    @Test
    fun turningTabBackOnKeepsHubUrl() {
        val hidden = SettingsCodec.decode(
            SettingsCodec.encode(LauncherSettings(showWebAppsTab = false, hubUrl = "https://example.com/hub/")),
        )
        val shown = SettingsCodec.withShowWebAppsTab(hidden, true)
        val restored = SettingsCodec.decode(SettingsCodec.encode(shown))
        assertTrue(restored.showWebAppsTab)
        assertEquals("https://example.com/hub/", restored.hubUrl)
    }

    @Test
    fun clearingHubUrlPersistsManualMode() {
        val cleared = SettingsCodec.withHubUrl(
            LauncherSettings(showWebAppsTab = true, hubUrl = "https://example.com/"),
            "",
        )
        val restored = SettingsCodec.decode(SettingsCodec.encode(cleared))
        assertEquals("", restored.hubUrl)
        assertTrue(restored.showWebAppsTab)
    }

    @Test
    fun olderSavedSettingsKeepHeaderDefaultsAndVisibleStatusBar() {
        val restored = SettingsCodec.decode(
            """
            showWebAppsTab=false
            hubUrl=https://example.com/hub/
            """.trimIndent(),
        )
        assertFalse(restored.showWebAppsTab)
        assertEquals("https://example.com/hub/", restored.hubUrl)
        assertFalse(restored.hideStatusBar)
        assertTrue(restored.showHeader)
        assertTrue(restored.showHeaderBattery)
        assertEquals(NotificationBadgeMode.OFF, restored.notificationBadgeMode)
        assertTrue(restored.openWebAppsInWebView)
        assertEquals(HomeTileId.defaultOrder, restored.homeTiles)
        assertTrue(restored.allowLandscape)
        assertFalse(restored.keepScreenOnWhileChargingLandscape)
    }

    @Test
    fun headerAndStatusBarTogglesRoundTripThroughPersistence() {
        var settings = LauncherSettings()
        settings = SettingsCodec.withHideStatusBar(settings, true)
        settings = SettingsCodec.withShowHeader(settings, false)
        settings = SettingsCodec.withShowHeaderBattery(settings, false)

        val restored = SettingsCodec.decode(SettingsCodec.encode(settings))
        assertTrue(restored.hideStatusBar)
        assertFalse(restored.showHeader)
        assertFalse(restored.showHeaderBattery)
        assertTrue(restored.showWebAppsTab)
        assertEquals("", restored.hubUrl)
    }

    @Test
    fun turningHeaderBackOnKeepsBatteryPreference() {
        val hiddenHeader = SettingsCodec.decode(
            SettingsCodec.encode(
                LauncherSettings(showHeader = false, showHeaderBattery = false, hideStatusBar = true),
            ),
        )
        val shown = SettingsCodec.withShowHeader(hiddenHeader, true)
        val restored = SettingsCodec.decode(SettingsCodec.encode(shown))
        assertTrue(restored.showHeader)
        assertFalse(restored.showHeaderBattery)
        assertTrue(restored.hideStatusBar)
    }

    @Test
    fun notificationBadgeModeRoundTripThroughPersistence() {
        val dotted = SettingsCodec.withNotificationBadgeMode(LauncherSettings(), NotificationBadgeMode.DOT)
        val counted = SettingsCodec.withNotificationBadgeMode(dotted, NotificationBadgeMode.COUNT)
        val restored = SettingsCodec.decode(SettingsCodec.encode(counted))
        assertEquals(NotificationBadgeMode.COUNT, restored.notificationBadgeMode)

        val off = SettingsCodec.decode(
            SettingsCodec.encode(SettingsCodec.withNotificationBadgeMode(restored, NotificationBadgeMode.OFF)),
        )
        assertEquals(NotificationBadgeMode.OFF, off.notificationBadgeMode)
    }

    @Test
    fun unknownNotificationBadgeModeFallsBackToOff() {
        val restored = SettingsCodec.decode("notificationBadgeMode=sparkle\n")
        assertEquals(NotificationBadgeMode.OFF, restored.notificationBadgeMode)
    }

    @Test
    fun openWebAppsInWebViewRoundTripThroughPersistence() {
        val browserMode = SettingsCodec.withOpenWebAppsInWebView(LauncherSettings(), false)
        val restored = SettingsCodec.decode(SettingsCodec.encode(browserMode))
        assertFalse(restored.openWebAppsInWebView)

        val fullscreen = SettingsCodec.decode(
            SettingsCodec.encode(SettingsCodec.withOpenWebAppsInWebView(restored, true)),
        )
        assertTrue(fullscreen.openWebAppsInWebView)
    }

    @Test
    fun homeTilesAndLandscapeTogglesRoundTripThroughPersistence() {
        var settings = LauncherSettings()
        settings = SettingsCodec.withHomeTiles(
            settings,
            HomeTileLogic.moveUp(
                HomeTileLogic.setEnabled(settings.homeTiles, HomeTileId.SCRATCHPAD, false),
                HomeTileId.TODAY_TASKS,
            ),
        )
        settings = SettingsCodec.withAllowLandscape(settings, false)
        settings = SettingsCodec.withKeepScreenOnWhileChargingLandscape(settings, true)

        val restored = SettingsCodec.decode(SettingsCodec.encode(settings))
        assertEquals(
            listOf(HomeTileId.POMODORO, HomeTileId.TODAY_TASKS, HomeTileId.QUICK_TIMER),
            restored.homeTiles,
        )
        assertFalse(restored.allowLandscape)
        assertTrue(restored.keepScreenOnWhileChargingLandscape)
    }
}
