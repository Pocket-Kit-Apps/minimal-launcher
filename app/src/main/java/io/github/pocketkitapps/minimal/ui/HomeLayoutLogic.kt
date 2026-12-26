package io.github.pocketkitapps.minimal.ui

import io.github.pocketkitapps.minimal.data.HomeTileId

enum class HomeSection {
    HEADER,
    FAVORITES,
    TILES,
}

object HomeLayoutLogic {
    fun portraitSections(showHeader: Boolean, tiles: List<HomeTileId>): List<HomeSection> {
        return buildList {
            if (showHeader) add(HomeSection.HEADER)
            add(HomeSection.FAVORITES)
            if (tiles.isNotEmpty()) add(HomeSection.TILES)
        }
    }

    fun landscapeRightSections(tiles: List<HomeTileId>): List<HomeSection> {
        return buildList {
            add(HomeSection.FAVORITES)
            if (tiles.isNotEmpty()) add(HomeSection.TILES)
        }
    }
}
