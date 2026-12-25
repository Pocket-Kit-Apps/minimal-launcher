package io.github.pocketkitapps.minimal.data

object LandscapeDockLogic {
    fun shouldKeepScreenOn(
        enabled: Boolean,
        charging: Boolean,
        landscape: Boolean,
    ): Boolean = enabled && charging && landscape

    fun burnInOffset(tick: Int): Pair<Int, Int> {
        val offsets = listOf(
            0 to 0,
            2 to 1,
            -2 to 2,
            1 to -2,
            -1 to -1,
            3 to 0,
            0 to 3,
            -3 to 1,
        )
        return offsets[tick.mod(offsets.size)]
    }
}
