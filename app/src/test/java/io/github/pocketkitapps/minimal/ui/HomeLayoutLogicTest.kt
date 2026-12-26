package io.github.pocketkitapps.minimal.ui

import io.github.pocketkitapps.minimal.data.HomeTileId
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeLayoutLogicTest {

    @Test
    fun portraitAnchorsTilesBelowScrollableFavorites() {
        assertEquals(
            listOf(HomeSection.HEADER, HomeSection.FAVORITES, HomeSection.TILES),
            HomeLayoutLogic.portraitSections(showHeader = true, tiles = HomeTileId.defaultOrder),
        )
        assertEquals(
            listOf(HomeSection.FAVORITES, HomeSection.TILES),
            HomeLayoutLogic.portraitSections(showHeader = false, tiles = HomeTileId.defaultOrder),
        )
    }

    @Test
    fun landscapeRightColumnKeepsFavoritesAboveAnchoredTiles() {
        assertEquals(
            listOf(HomeSection.FAVORITES, HomeSection.TILES),
            HomeLayoutLogic.landscapeRightSections(HomeTileId.defaultOrder),
        )
    }

    @Test
    fun disabledTilesHideTheAnchoredAreaSoFavoritesFillTheHeight() {
        assertEquals(
            listOf(HomeSection.HEADER, HomeSection.FAVORITES),
            HomeLayoutLogic.portraitSections(showHeader = true, tiles = emptyList()),
        )
        assertEquals(
            listOf(HomeSection.FAVORITES),
            HomeLayoutLogic.landscapeRightSections(emptyList()),
        )
    }
}
