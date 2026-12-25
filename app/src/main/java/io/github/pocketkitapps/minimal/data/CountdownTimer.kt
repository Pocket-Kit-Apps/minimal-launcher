package io.github.pocketkitapps.minimal.data

data class CountdownTimer(
    val durationMs: Long,
    val remainingMs: Long = durationMs,
    val running: Boolean = false,
    val endAtMs: Long = 0L,
    val completedNotified: Boolean = false,
) {
    fun remainingAt(nowMs: Long): Long {
        return if (running) (endAtMs - nowMs).coerceAtLeast(0L) else remainingMs.coerceAtLeast(0L)
    }

    fun isComplete(nowMs: Long): Boolean = remainingAt(nowMs) == 0L && (running || remainingMs == 0L)

    fun start(nowMs: Long): CountdownTimer {
        val remaining = remainingAt(nowMs).let { if (it == 0L) durationMs else it }
        return copy(
            remainingMs = remaining,
            running = true,
            endAtMs = nowMs + remaining,
            completedNotified = false,
        )
    }

    fun pause(nowMs: Long): CountdownTimer {
        val remaining = remainingAt(nowMs)
        return copy(
            remainingMs = remaining,
            running = false,
            endAtMs = 0L,
        )
    }

    fun reset(): CountdownTimer = copy(
        remainingMs = durationMs,
        running = false,
        endAtMs = 0L,
        completedNotified = false,
    )

    fun withDuration(durationMs: Long): CountdownTimer {
        val safe = durationMs.coerceAtLeast(1_000L)
        return CountdownTimer(durationMs = safe)
    }

    fun markNotified(): CountdownTimer = copy(
        remainingMs = 0L,
        running = false,
        endAtMs = 0L,
        completedNotified = true,
    )

    companion object {
        fun minutes(minutes: Int): Long = minutes.coerceIn(1, 180) * 60_000L

        fun format(remainingMs: Long): String {
            val totalSeconds = ((remainingMs + 999L) / 1000L).coerceAtLeast(0L)
            val minutes = totalSeconds / 60L
            val seconds = totalSeconds % 60L
            return "%d:%02d".format(minutes, seconds)
        }
    }
}
