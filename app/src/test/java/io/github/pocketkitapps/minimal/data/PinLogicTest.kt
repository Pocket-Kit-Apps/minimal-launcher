package io.github.pocketkitapps.minimal.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinLogicTest {

    @Test
    fun pinAddsToEndAndRejectsDuplicates() {
        val pins = PinLogic()
        assertTrue(pins.pin(PinItem(PinKind.WEB, "https://example.com/", "Example")))
        assertTrue(pins.pin(PinItem(PinKind.ANDROID, "pkg/Act#0", "Camera")))
        assertFalse(pins.pin(PinItem(PinKind.WEB, "https://example.com/", "Example")))
        assertEquals(listOf("Example", "Camera"), pins.snapshot().map { it.label })
    }

    @Test
    fun unpinRemovesOnlyMatchingItem() {
        val pins = PinLogic(
            listOf(
                PinItem(PinKind.WEB, "https://a/", "A"),
                PinItem(PinKind.ANDROID, "pkg/Act#0", "Phone"),
            ),
        )
        assertTrue(pins.unpin(PinKind.WEB, "https://a/"))
        assertEquals(listOf("Phone"), pins.snapshot().map { it.label })
        assertFalse(pins.isPinned(PinKind.WEB, "https://a/"))
        assertTrue(pins.isPinned(PinKind.ANDROID, "pkg/Act#0"))
    }

    @Test
    fun moveUpAndDownReorderWithinBounds() {
        val pins = PinLogic(
            listOf(
                PinItem(PinKind.WEB, "1", "One"),
                PinItem(PinKind.WEB, "2", "Two"),
                PinItem(PinKind.WEB, "3", "Three"),
            ),
        )
        assertFalse(pins.moveUp(0))
        assertTrue(pins.moveDown(0))
        assertEquals(listOf("Two", "One", "Three"), pins.snapshot().map { it.label })
        assertTrue(pins.moveUp(2))
        assertEquals(listOf("Two", "Three", "One"), pins.snapshot().map { it.label })
        assertFalse(pins.moveDown(2))
        assertTrue(pins.move(2, 0))
        assertEquals(listOf("One", "Two", "Three"), pins.snapshot().map { it.label })
    }

    @Test
    fun togglePinsThenUnpins() {
        val pins = PinLogic()
        val item = PinItem(PinKind.WEB, "https://example.com/hours/", "Hours")
        assertTrue(pins.toggle(item))
        assertTrue(pins.isPinned(PinKind.WEB, item.key))
        assertFalse(pins.toggle(item))
        assertTrue(pins.snapshot().isEmpty())
    }

    @Test
    fun pruneDropsMissingAndroidAndWebPins() {
        val pins = PinLogic(
            listOf(
                PinItem(PinKind.ANDROID, "keep/Act#0", "Keep"),
                PinItem(PinKind.ANDROID, "gone/Act#0", "Gone"),
                PinItem(PinKind.WEB, "https://keep/", "Keep Web"),
                PinItem(PinKind.WEB, "https://gone/", "Gone Web"),
            ),
        )
        pins.pruneMissingAndroid(setOf("keep/Act#0"))
        pins.pruneMissingWeb(setOf("https://keep/"))
        assertEquals(listOf("Keep", "Keep Web"), pins.snapshot().map { it.label })
    }

    @Test
    fun replaceAllDropsBlankAndDuplicateKeys() {
        val pins = PinLogic()
        pins.replaceAll(
            listOf(
                PinItem(PinKind.WEB, "https://a/", "A"),
                PinItem(PinKind.WEB, "https://a/", "A again"),
                PinItem(PinKind.WEB, "", "Blank"),
                PinItem(PinKind.ANDROID, "pkg/Act#0", "App"),
            ),
        )
        assertEquals(listOf("A", "App"), pins.snapshot().map { it.label })
    }
}
