package io.github.pocketkitapps.minimal.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HiddenWebAppsTest {

    private val notes = WebApp(name = "Notes", url = "https://pocket-kit-apps.github.io/notes/")
    private val hours = WebApp(name = "Hours", url = "https://pocket-kit-apps.github.io/hours/")
    private val custom = WebApp(name = "Mine", url = "https://example.com/app", custom = true)

    @Test
    fun hideAndUnhideRoundTripNormalizedUrls() {
        var hidden = emptySet<String>()
        hidden = HiddenWebApps.hide(hidden, "https://Pocket-Kit-Apps.github.io/notes/")
        assertTrue(HiddenWebApps.isHidden(hidden, notes.url))
        assertEquals(setOf("https://pocket-kit-apps.github.io/notes"), hidden)

        hidden = HiddenWebApps.unhide(hidden, notes.url)
        assertFalse(HiddenWebApps.isHidden(hidden, notes.url))
        assertTrue(hidden.isEmpty())
    }

    @Test
    fun restoreAllClearsEveryHiddenUrl() {
        val hidden = HiddenWebApps.hide(
            HiddenWebApps.hide(emptySet(), notes.url),
            hours.url,
        )
        assertEquals(2, hidden.size)
        assertTrue(HiddenWebApps.restoreAll().isEmpty())
    }

    @Test
    fun visibleAppsOmitsHiddenEntries() {
        val hidden = HiddenWebApps.hide(emptySet(), notes.url)
        val visible = HiddenWebApps.visibleApps(listOf(notes, hours, custom), hidden)
        assertEquals(listOf(hours, custom), visible)
    }

    @Test
    fun hubRefreshKeepsHiddenAppsFiltered() {
        val hidden = HiddenWebApps.hide(emptySet(), notes.url)
        val refreshedHub = listOf(
            notes.copy(name = "Notes refreshed"),
            hours,
            WebApp(name = "Clock", url = "https://pocket-kit-apps.github.io/clock/"),
        )
        val visible = HiddenWebApps.visibleApps(refreshedHub, hidden)
        assertEquals(
            listOf("Hours", "Clock"),
            visible.map { it.name },
        )
        assertTrue(HiddenWebApps.isHidden(hidden, "https://pocket-kit-apps.github.io/notes"))
    }

    @Test
    fun persistenceKeepsNormalizedHiddenSet() {
        val hidden = HiddenWebApps.hide(
            HiddenWebApps.hide(emptySet(), "HTTPS://Example.com/app/"),
            notes.url,
        )
        val restored = HiddenWebApps.decode(HiddenWebApps.encode(hidden))
        assertEquals(hidden, restored)
        assertTrue(HiddenWebApps.isHidden(restored, custom.url))
        assertTrue(HiddenWebApps.isHidden(restored, notes.url))
    }

    @Test
    fun hiddenItemsPreferKnownAppNames() {
        val hidden = HiddenWebApps.hide(emptySet(), notes.url)
        val items = HiddenWebApps.hiddenItems(hidden, listOf(notes, hours))
        assertEquals(listOf(HiddenWebAppItem(url = "https://pocket-kit-apps.github.io/notes", title = "Notes")), items)
    }
}
