package io.github.pocketkitapps.minimal.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppsPageParserTest {

    @Test
    fun parseClassAppHubResolvesRootRelativeHrefsAgainstPage() {
        val html = checkNotNull(javaClass.classLoader?.getResource("class-app-hub.html")).readText()
        val apps = AppsPageParser.parse(html, "https://example.github.io/apps/")

        assertEquals(5, apps.size)
        assertEquals("Daybook", apps.first().name)
        assertEquals("https://example.github.io/", apps.first().url)
        assertEquals("Exercise tracker", apps.first().description)

        val flip7 = apps.first { it.name == "Flip 7" }
        assertEquals("https://example.github.io/flip7/", flip7.url)
        assertEquals("Flip 7 scorekeeper", flip7.description)

        val hours = apps.last()
        assertEquals("Hours", hours.name)
        assertEquals("https://example.github.io/hours/", hours.url)
    }

    @Test
    fun parsePocketKitCardHubSkipsSourceCodeLinks() {
        val html = checkNotNull(javaClass.classLoader?.getResource("pocket-kit-hub.html")).readText()
        val apps = AppsPageParser.parse(html, AppsPageParser.POCKET_KIT_HUB)

        assertEquals(17, apps.size)
        assertEquals("To-do", apps.first().name)
        assertEquals("https://pocket-kit-apps.github.io/todo/", apps.first().url)
        assertEquals("Lists and tasks", apps.first().description)
        assertEquals("Backup", apps.last().name)
        assertEquals("https://pocket-kit-apps.github.io/backup/", apps.last().url)
        assertTrue(apps.any { it.name == "Flip 7" && it.url.endsWith("/flip7/") })
        assertFalse(apps.any { it.url.contains("github.com/") })
        assertFalse(apps.any { it.name.equals("Source code", ignoreCase = true) })
    }

    @Test
    fun relativeHrefWithoutLeadingSlashResolvesAgainstPage() {
        val html = """<a class="app" href="notes/"><b>Notes</b><span>Keep</span></a>"""
        val apps = AppsPageParser.parse(html, "https://example.github.io/apps/")
        assertEquals(1, apps.size)
        assertEquals("https://example.github.io/apps/notes/", apps.single().url)
    }

    @Test
    fun absoluteHrefIsPreserved() {
        val html = """<a class="app" href="https://apps.example/tool"><b>Tool</b><span>External</span></a>"""
        val apps = AppsPageParser.parse(html, "https://example.github.io/")
        assertEquals("https://apps.example/tool", apps.single().url)
    }

    @Test
    fun ignoresNonAppAnchorsAndDecodesEntities() {
        val html = """
            <a href="/skip/"><b>Skip</b></a>
            <a class="card app featured" href="/todo/"><b>To-do &amp; Tasks</b><span>Due &lt;dates&gt;</span></a>
        """.trimIndent()
        val apps = AppsPageParser.parse(html, "https://example.github.io/")
        assertEquals(1, apps.size)
        assertEquals("To-do & Tasks", apps.single().name)
        assertEquals("Due <dates>", apps.single().description)
        assertEquals("https://example.github.io/todo/", apps.single().url)
    }

    @Test
    fun cardLayoutSkipsStandaloneSourceLinks() {
        val html = """
            <div class="app">
              <a href="/notes/"><b>Notes</b><span>Quick notes</span></a>
              <small><a href="https://github.com/Pocket-Kit-Apps/notes">Source code</a></small>
            </div>
        """.trimIndent()
        val apps = AppsPageParser.parse(html, "https://pocket-kit-apps.github.io/")
        assertEquals(1, apps.size)
        assertEquals("Notes", apps.single().name)
        assertEquals("https://pocket-kit-apps.github.io/notes/", apps.single().url)
    }

    @Test
    fun normalizeUserUrlAddsHttpsAndRejectsBarePaths() {
        assertEquals("https://example.com/app", AppsPageParser.normalizeUserUrl("example.com/app"))
        assertEquals(null, AppsPageParser.normalizeUserUrl("/hours/"))
        assertEquals("", AppsPageParser.normalizeHubUrl("  "))
        assertEquals(
            "https://pocket-kit-apps.github.io/",
            AppsPageParser.normalizeHubUrl("pocket-kit-apps.github.io"),
        )
    }
}
