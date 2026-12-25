package io.github.pocketkitapps.minimal.data

enum class HomeTileId {
    POMODORO,
    QUICK_TIMER,
    TODAY_TASKS,
    SCRATCHPAD,
    ;

    companion object {
        val defaultOrder: List<HomeTileId> = listOf(POMODORO, QUICK_TIMER, TODAY_TASKS, SCRATCHPAD)

        fun fromStorage(raw: String?): HomeTileId? {
            return entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
        }
    }
}
