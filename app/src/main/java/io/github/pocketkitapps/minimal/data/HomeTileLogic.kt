package io.github.pocketkitapps.minimal.data

object HomeTileLogic {
    fun encode(enabled: List<HomeTileId>): String =
        normalize(enabled).joinToString(",") { it.name }

    fun decode(raw: String?): List<HomeTileId> {
        if (raw == null) return HomeTileId.defaultOrder
        if (raw.isBlank()) return emptyList()
        return normalize(raw.split(',').mapNotNull(HomeTileId::fromStorage))
    }

    fun normalize(enabled: List<HomeTileId>): List<HomeTileId> {
        val seen = linkedSetOf<HomeTileId>()
        for (tile in enabled) seen += tile
        return seen.toList()
    }

    fun isEnabled(enabled: List<HomeTileId>, tile: HomeTileId): Boolean = tile in enabled

    fun setEnabled(enabled: List<HomeTileId>, tile: HomeTileId, on: Boolean): List<HomeTileId> {
        val current = normalize(enabled)
        return if (on) {
            if (tile in current) current else current + tile
        } else {
            current.filterNot { it == tile }
        }
    }

    fun moveUp(enabled: List<HomeTileId>, tile: HomeTileId): List<HomeTileId> {
        val current = normalize(enabled).toMutableList()
        val index = current.indexOf(tile)
        if (index <= 0) return current
        current[index] = current[index - 1].also { current[index - 1] = current[index] }
        return current
    }

    fun moveDown(enabled: List<HomeTileId>, tile: HomeTileId): List<HomeTileId> {
        val current = normalize(enabled).toMutableList()
        val index = current.indexOf(tile)
        if (index < 0 || index >= current.lastIndex) return current
        current[index] = current[index + 1].also { current[index + 1] = current[index] }
        return current
    }
}
