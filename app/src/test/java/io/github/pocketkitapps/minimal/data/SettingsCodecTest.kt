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
}
