package io.github.pocketkitapps.minimal.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebIconDiscoveryTest {

    @Test
    fun resolvesRelativeIconUrlsAgainstGithubPagesSubpath() {
        val page = "https://example.github.io/my-app/"
        assertEquals(
            "https://example.github.io/my-app/favicon.svg",
            WebIconDiscovery.resolveUrl("./favicon.svg", page),
        )
        assertEquals(
            "https://example.github.io/my-app/apple-touch-icon.png",
            WebIconDiscovery.resolveUrl("apple-touch-icon.png", page),
        )
        assertEquals(
            "https://example.github.io/my-app/icons/icon-192.png",
            WebIconDiscovery.resolveUrl("/my-app/icons/icon-192.png", page),
        )
        assertEquals(
            "https://example.github.io/my-app/",
            WebIconDiscovery.directoryOf("https://example.github.io/my-app"),
        )
        assertEquals(
            "https://example.github.io/",
            WebIconDiscovery.originOf(page),
        )
    }

    @Test
    fun parsesAppleTouchIconAndRelIconFromHtml() {
        val html = """
            <html><head>
              <link rel="icon" href="./favicon.svg" type="image/svg+xml" />
              <link rel="apple-touch-icon" href="./apple-touch-icon.png" />
              <link rel="shortcut icon" href="/my-app/favicon.ico" />
              <link rel="manifest" href="./manifest.webmanifest" />
            </head></html>
        """.trimIndent()
        val parsed = WebIconDiscovery.parseHtml(html, "https://example.github.io/my-app/")
        assertEquals("https://example.github.io/my-app/manifest.webmanifest", parsed.manifestUrl)
        assertEquals("https://example.github.io/my-app/apple-touch-icon.png", parsed.appleTouch.single().url)
        assertTrue(parsed.icons.any { it.url.endsWith("/favicon.svg") })
        assertTrue(parsed.icons.any { it.url.endsWith("/favicon.ico") })
    }

    @Test
    fun parsesManifestIconsAndPrefersPngNear192() {
        val json = """
            {
              "icons": [
                {"src": "/my-app/pwa-512.png", "sizes": "512x512", "type": "image/png", "purpose": "any"},
                {"src": "pwa-192.png", "sizes": "192x192", "type": "image/png", "purpose": "any"},
                {"src": "maskable-192.png", "sizes": "192x192", "type": "image/png", "purpose": "maskable"},
                {"src": "icon.svg", "sizes": "any", "type": "image/svg+xml"}
              ]
            }
        """.trimIndent()
        val icons = WebIconDiscovery.parseManifest(json, "https://example.github.io/my-app/manifest.webmanifest")
        assertEquals("https://example.github.io/my-app/pwa-192.png", icons.first().url)
        assertTrue(icons.any { it.url.endsWith("/pwa-512.png") })
        assertTrue(icons.any { it.url.endsWith("/icon.svg") })
    }

    @Test
    fun fallbackPathsCoverAppDirectoryAndOrigin() {
        val fallbacks = WebIconDiscovery.fallbackUrls("https://example.github.io/my-app/")
        assertTrue(fallbacks.contains("https://example.github.io/my-app/apple-touch-icon.png"))
        assertTrue(fallbacks.contains("https://example.github.io/my-app/icon-192.png"))
        assertTrue(fallbacks.contains("https://example.github.io/my-app/favicon.ico"))
        assertTrue(fallbacks.contains("https://example.github.io/my-app/favicon.svg"))
        assertTrue(fallbacks.contains("https://example.github.io/apple-touch-icon.png"))
        assertTrue(fallbacks.contains("https://example.github.io/favicon.png"))
        assertTrue(fallbacks.contains("https://example.github.io/favicon.svg"))
    }

    @Test
    fun orderedCandidatesPreferRasterOverSvg() {
        val html = """
            <link rel="icon" href="./favicon.svg" type="image/svg+xml" />
            <link rel="apple-touch-icon" href="./apple-touch-icon.png" />
            <link rel="manifest" href="./manifest.json" />
        """.trimIndent()
        val manifest = """
            {"icons":[{"src":"icons/icon-192.png","sizes":"192x192","type":"image/png"}]}
        """.trimIndent()
        val ordered = WebIconDiscovery.orderedCandidates(
            pageUrl = "https://example.github.io/my-app/",
            html = html,
            manifestJson = manifest,
            manifestUrl = "https://example.github.io/my-app/manifest.json",
        )
        val apple = ordered.indexOf("https://example.github.io/my-app/apple-touch-icon.png")
        val manifestIcon = ordered.indexOf("https://example.github.io/my-app/icons/icon-192.png")
        val svg = ordered.indexOf("https://example.github.io/my-app/favicon.svg")
        assertTrue(apple >= 0)
        assertTrue(manifestIcon >= 0)
        assertTrue(svg >= 0)
        assertTrue(apple < svg)
        assertTrue(manifestIcon < svg)
        assertFalse(ordered.any { it.contains("google.com") })
    }

    @Test
    fun cacheKeyIsStableHashOfUrl() {
        val a = WebIconDiscovery.cacheKey("https://example.github.io/my-app/")
        val b = WebIconDiscovery.cacheKey("https://example.github.io/my-app/")
        val c = WebIconDiscovery.cacheKey("https://example.github.io/other/")
        assertEquals(64, a.length)
        assertEquals(a, b)
        assertTrue(a != c)
    }
}
