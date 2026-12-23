package io.github.pocketkitapps.minimal.data

import org.junit.Assert.assertEquals
import org.junit.Test

class WebAppSortTest {

    @Test
    fun sortsMixedHubAndCustomAppsCaseInsensitivelyByNameThenUrl() {
        val hubNotes = WebApp(name = "notes", url = "https://pocket-kit-apps.github.io/notes/")
        val customClock = WebApp(name = "Clock", url = "https://example.com/clock", custom = true)
        val hubHours = WebApp(name = "Hours", url = "https://pocket-kit-apps.github.io/hours/")
        val customHours = WebApp(name = "hours", url = "https://example.com/hours", custom = true)
        val hubAlpha = WebApp(name = "alpha", url = "https://pocket-kit-apps.github.io/alpha/")

        val sorted = WebAppSort.alphabetical(
            listOf(hubNotes, customClock, hubHours, customHours, hubAlpha),
        )

        assertEquals(
            listOf(
                "https://pocket-kit-apps.github.io/alpha/",
                "https://example.com/clock",
                "https://example.com/hours",
                "https://pocket-kit-apps.github.io/hours/",
                "https://pocket-kit-apps.github.io/notes/",
            ),
            sorted.map { it.url },
        )
        assertEquals(
            listOf("alpha", "Clock", "hours", "Hours", "notes"),
            sorted.map { it.name },
        )
    }
}
