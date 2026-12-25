package io.github.pocketkitapps.minimal.data

/**
 * Local persistence for Home tile runtime state. Pure encode/decode for tests.
 */
object HomeTileStoreCodec {
    fun encodePomodoro(state: PomodoroState): String = buildString {
        append("workMinutes=").append(state.workMinutes).append('\n')
        append("breakMinutes=").append(state.breakMinutes).append('\n')
        append("phase=").append(state.phase.name).append('\n')
        appendTimer(state.timer)
    }

    fun decodePomodoro(raw: String?): PomodoroState {
        if (raw.isNullOrBlank()) return PomodoroState()
        var work = 25
        var brk = 5
        var phase = PomodoroPhase.FOCUS
        val values = parseLines(raw)
        work = values["workMinutes"]?.toIntOrNull()?.coerceIn(1, 180) ?: 25
        brk = values["breakMinutes"]?.toIntOrNull()?.coerceIn(1, 180) ?: 5
        phase = runCatching { PomodoroPhase.valueOf(values["phase"].orEmpty()) }.getOrDefault(PomodoroPhase.FOCUS)
        val duration = CountdownTimer.minutes(if (phase == PomodoroPhase.FOCUS) work else brk)
        return PomodoroState(
            workMinutes = work,
            breakMinutes = brk,
            phase = phase,
            timer = decodeTimer(values, duration),
        )
    }

    fun encodeQuickTimer(minutes: Int, timer: CountdownTimer): String = buildString {
        append("minutes=").append(minutes.coerceIn(1, 180)).append('\n')
        appendTimer(timer)
    }

    fun decodeQuickTimer(raw: String?): Pair<Int, CountdownTimer> {
        if (raw.isNullOrBlank()) {
            return 5 to CountdownTimer(CountdownTimer.minutes(5))
        }
        val values = parseLines(raw)
        val minutes = values["minutes"]?.toIntOrNull()?.coerceIn(1, 180) ?: 5
        return minutes to decodeTimer(values, CountdownTimer.minutes(minutes))
    }

    private fun StringBuilder.appendTimer(timer: CountdownTimer) {
        append("durationMs=").append(timer.durationMs).append('\n')
        append("remainingMs=").append(timer.remainingMs).append('\n')
        append("running=").append(timer.running).append('\n')
        append("endAtMs=").append(timer.endAtMs).append('\n')
        append("completedNotified=").append(timer.completedNotified).append('\n')
    }

    private fun decodeTimer(values: Map<String, String>, fallbackDuration: Long): CountdownTimer {
        val duration = values["durationMs"]?.toLongOrNull()?.coerceAtLeast(1_000L) ?: fallbackDuration
        return CountdownTimer(
            durationMs = duration,
            remainingMs = values["remainingMs"]?.toLongOrNull()?.coerceAtLeast(0L) ?: duration,
            running = values["running"].equals("true", ignoreCase = true),
            endAtMs = values["endAtMs"]?.toLongOrNull() ?: 0L,
            completedNotified = values["completedNotified"].equals("true", ignoreCase = true),
        )
    }

    private fun parseLines(raw: String): Map<String, String> {
        val values = mutableMapOf<String, String>()
        for (line in raw.lineSequence()) {
            val split = line.split('=', limit = 2)
            if (split.size == 2) values[split[0].trim()] = split[1].trim()
        }
        return values
    }
}
