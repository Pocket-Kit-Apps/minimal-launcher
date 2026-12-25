package io.github.pocketkitapps.minimal.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LandscapeDockLogicTest {

    @Test
    fun keepScreenOnRequiresSettingChargingAndLandscape() {
        assertTrue(LandscapeDockLogic.shouldKeepScreenOn(enabled = true, charging = true, landscape = true))
        assertFalse(LandscapeDockLogic.shouldKeepScreenOn(enabled = false, charging = true, landscape = true))
        assertFalse(LandscapeDockLogic.shouldKeepScreenOn(enabled = true, charging = false, landscape = true))
        assertFalse(LandscapeDockLogic.shouldKeepScreenOn(enabled = true, charging = true, landscape = false))
    }

    @Test
    fun burnInOffsetsStaySmallAndCycle() {
        val first = LandscapeDockLogic.burnInOffset(0)
        val later = LandscapeDockLogic.burnInOffset(1)
        assertEquals(0 to 0, first)
        assertTrue(later != first)
        assertEquals(first, LandscapeDockLogic.burnInOffset(8))
        for (tick in 0 until 16) {
            val (x, y) = LandscapeDockLogic.burnInOffset(tick)
            assertTrue(kotlin.math.abs(x) <= 3)
            assertTrue(kotlin.math.abs(y) <= 3)
        }
    }
}
