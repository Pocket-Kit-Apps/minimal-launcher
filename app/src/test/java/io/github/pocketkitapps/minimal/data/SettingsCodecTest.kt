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
}
