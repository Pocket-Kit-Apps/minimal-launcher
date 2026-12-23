package io.github.pocketkitapps.minimal.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebAppUrlRouterTest {

    private val notes = "https://pocket-kit-apps.github.io/notes/"

    @Test
    fun sameOriginAppPathsStayInWebView() {
        assertEquals(
            WebAppUrlRouter.Destination.WEBVIEW,
            WebAppUrlRouter.route(notes, "https://pocket-kit-apps.github.io/notes/"),
        )
        assertEquals(
            WebAppUrlRouter.Destination.WEBVIEW,
            WebAppUrlRouter.route(notes, "https://pocket-kit-apps.github.io/notes/settings?tab=backup"),
        )
        assertFalse(WebAppUrlRouter.shouldOpenExternally(notes, "https://pocket-kit-apps.github.io/notes/#export"))
    }

    @Test
    fun differentOriginAndSiblingPathsOpenExternally() {
        assertTrue(WebAppUrlRouter.shouldOpenExternally(notes, "https://github.com/pocket-kit-apps/notes"))
        assertTrue(WebAppUrlRouter.shouldOpenExternally(notes, "https://pocket-kit-apps.github.io/hours/"))
        assertTrue(WebAppUrlRouter.shouldOpenExternally(notes, "https://example.com/notes/"))
    }

    @Test
    fun mailtoTelAndApkOpenExternally() {
        assertTrue(WebAppUrlRouter.shouldOpenExternally(notes, "mailto:help@example.com"))
        assertTrue(WebAppUrlRouter.shouldOpenExternally(notes, "tel:+15555550100"))
        assertTrue(
            WebAppUrlRouter.shouldOpenExternally(
                notes,
                "https://github.com/example/app/releases/download/v1/app.apk",
            ),
        )
    }

    @Test
    fun rootHostedAppsKeepSameHostNavigationInside() {
        val root = "https://example.com/"
        assertEquals(
            WebAppUrlRouter.Destination.WEBVIEW,
            WebAppUrlRouter.route(root, "https://example.com/inbox"),
        )
        assertTrue(WebAppUrlRouter.shouldOpenExternally(root, "https://other.example/inbox"))
    }
}
