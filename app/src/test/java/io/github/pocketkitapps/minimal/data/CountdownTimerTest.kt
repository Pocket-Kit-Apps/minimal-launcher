package io.github.pocketkitapps.minimal.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CountdownTimerTest {

    @Test
    fun startPauseResumeUsesPersistedEndTimestamp() {
        val started = CountdownTimer(CountdownTimer.minutes(5)).start(nowMs = 1_000L)
        assertEquals(300_000L, started.remainingAt(1_000L))
        assertEquals(240_000L, started.remainingAt(61_000L))

        val paused = started.pause(nowMs = 61_000L)
        assertFalse(paused.running)
        assertEquals(240_000L, paused.remainingAt(90_000L))

        val resumed = paused.start(nowMs = 90_000L)
        assertTrue(resumed.running)
        assertEquals(330_000L, resumed.endAtMs)
        assertEquals(180_000L, resumed.remainingAt(150_000L))
    }

    @Test
    fun backgroundExpiryCompletesFromEndTimestamp() {
        val started = CountdownTimer(CountdownTimer.minutes(1)).start(nowMs = 10_000L)
        assertFalse(started.isComplete(69_000L))
        assertTrue(started.isComplete(70_000L))
        assertEquals(0L, started.remainingAt(80_000L))
        assertEquals("0:00", CountdownTimer.format(started.remainingAt(80_000L)))
    }

    @Test
    fun resetRestoresFullDuration() {
        val paused = CountdownTimer(CountdownTimer.minutes(10)).start(1_000L).pause(21_000L)
        val reset = paused.reset()
        assertEquals(600_000L, reset.remainingAt(50_000L))
        assertFalse(reset.running)
        assertEquals("10:00", CountdownTimer.format(reset.remainingMs))
    }

    @Test
    fun pomodoroAdvancesPhaseAfterCompletion() {
        val focus = PomodoroState().start(0L)
        assertEquals(PomodoroPhase.FOCUS, focus.phase)
        assertTrue(focus.timer.isComplete(25 * 60_000L))

        val brk = focus.completeAndAdvance()
        assertEquals(PomodoroPhase.BREAK, brk.phase)
        assertEquals(5 * 60_000L, brk.timer.durationMs)
        assertFalse(brk.timer.running)

        val custom = PomodoroState().withWorkMinutes(30).withBreakMinutes(8)
        assertEquals(30, custom.workMinutes)
        assertEquals(8, custom.breakMinutes)
        assertEquals(30 * 60_000L, custom.timer.durationMs)
    }

    @Test
    fun pomodoroAndQuickTimerRoundTripThroughPersistence() {
        val pomodoro = PomodoroState().withWorkMinutes(20).start(5_000L).pause(15_000L)
        val restoredPomodoro = HomeTileStoreCodec.decodePomodoro(HomeTileStoreCodec.encodePomodoro(pomodoro))
        assertEquals(20, restoredPomodoro.workMinutes)
        assertEquals(pomodoro.timer.remainingMs, restoredPomodoro.timer.remainingMs)
        assertFalse(restoredPomodoro.timer.running)

        val quick = CountdownTimer(CountdownTimer.minutes(15)).start(1_000L)
        val restoredQuick = HomeTileStoreCodec.decodeQuickTimer(HomeTileStoreCodec.encodeQuickTimer(15, quick))
        assertEquals(15, restoredQuick.first)
        assertTrue(restoredQuick.second.running)
        assertEquals(quick.endAtMs, restoredQuick.second.endAtMs)
        assertEquals(14 * 60_000L, restoredQuick.second.remainingAt(61_000L))
    }
}
