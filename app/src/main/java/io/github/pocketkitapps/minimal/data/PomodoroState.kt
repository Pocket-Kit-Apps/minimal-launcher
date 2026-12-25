package io.github.pocketkitapps.minimal.data

enum class PomodoroPhase {
    FOCUS,
    BREAK,
}

data class PomodoroState(
    val workMinutes: Int = 25,
    val breakMinutes: Int = 5,
    val phase: PomodoroPhase = PomodoroPhase.FOCUS,
    val timer: CountdownTimer = CountdownTimer(CountdownTimer.minutes(25)),
) {
    fun remainingAt(nowMs: Long): Long = timer.remainingAt(nowMs)

    fun start(nowMs: Long): PomodoroState = copy(timer = timer.start(nowMs))

    fun pause(nowMs: Long): PomodoroState = copy(timer = timer.pause(nowMs))

    fun reset(): PomodoroState = copy(timer = timer.reset())

    fun withWorkMinutes(minutes: Int): PomodoroState {
        val work = minutes.coerceIn(1, 180)
        val next = copy(workMinutes = work)
        return if (phase == PomodoroPhase.FOCUS && !timer.running) {
            next.copy(timer = CountdownTimer(CountdownTimer.minutes(work)))
        } else {
            next
        }
    }

    fun withBreakMinutes(minutes: Int): PomodoroState {
        val brk = minutes.coerceIn(1, 180)
        val next = copy(breakMinutes = brk)
        return if (phase == PomodoroPhase.BREAK && !timer.running) {
            next.copy(timer = CountdownTimer(CountdownTimer.minutes(brk)))
        } else {
            next
        }
    }

    fun completeAndAdvance(): PomodoroState {
        val nextPhase = if (phase == PomodoroPhase.FOCUS) PomodoroPhase.BREAK else PomodoroPhase.FOCUS
        val minutes = if (nextPhase == PomodoroPhase.FOCUS) workMinutes else breakMinutes
        return copy(
            phase = nextPhase,
            timer = CountdownTimer(CountdownTimer.minutes(minutes)),
        )
    }
}
