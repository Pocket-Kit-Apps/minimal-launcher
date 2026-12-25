package io.github.pocketkitapps.minimal.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeTileLogicTest {

    @Test
    fun defaultsEnableAllFourTilesInOrder() {
        assertEquals(HomeTileId.defaultOrder, HomeTileLogic.decode(null))
        assertEquals("POMODORO,QUICK_TIMER,TODAY_TASKS,SCRATCHPAD", HomeTileLogic.encode(HomeTileId.defaultOrder))
    }

    @Test
    fun disableAndReorderRoundTripThroughPersistence() {
        var tiles = HomeTileId.defaultOrder
        tiles = HomeTileLogic.setEnabled(tiles, HomeTileId.QUICK_TIMER, false)
        tiles = HomeTileLogic.moveUp(tiles, HomeTileId.SCRATCHPAD)
        tiles = HomeTileLogic.moveDown(tiles, HomeTileId.POMODORO)

        val restored = HomeTileLogic.decode(HomeTileLogic.encode(tiles))
        assertEquals(
            listOf(HomeTileId.SCRATCHPAD, HomeTileId.POMODORO, HomeTileId.TODAY_TASKS),
            restored,
        )
        assertFalse(HomeTileLogic.isEnabled(restored, HomeTileId.QUICK_TIMER))
    }

    @Test
    fun disablingEveryTilePersistsAnEmptyHomeCard() {
        var tiles = HomeTileId.defaultOrder
        for (tile in HomeTileId.defaultOrder) {
            tiles = HomeTileLogic.setEnabled(tiles, tile, false)
        }
        assertTrue(HomeTileLogic.decode(HomeTileLogic.encode(tiles)).isEmpty())
        assertTrue(HomeTileLogic.decode("").isEmpty())
    }

    @Test
    fun enablingATileAppendsItWithoutDuplicates() {
        val tiles = HomeTileLogic.setEnabled(listOf(HomeTileId.SCRATCHPAD), HomeTileId.POMODORO, true)
        assertEquals(listOf(HomeTileId.SCRATCHPAD, HomeTileId.POMODORO), tiles)
        assertEquals(tiles, HomeTileLogic.setEnabled(tiles, HomeTileId.POMODORO, true))
    }
}
