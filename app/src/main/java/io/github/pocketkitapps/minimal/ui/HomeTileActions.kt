package io.github.pocketkitapps.minimal.ui

data class HomeTileActions(
    val onPomodoroStart: () -> Unit = {},
    val onPomodoroPause: () -> Unit = {},
    val onPomodoroReset: () -> Unit = {},
    val onPomodoroWorkMinutes: (Int) -> Unit = {},
    val onPomodoroBreakMinutes: (Int) -> Unit = {},
    val onQuickTimerStart: () -> Unit = {},
    val onQuickTimerPause: () -> Unit = {},
    val onQuickTimerReset: () -> Unit = {},
    val onQuickTimerMinutes: (Int) -> Unit = {},
    val onTodayTaskToggle: (Int) -> Unit = {},
    val onTodayTaskAdd: (String) -> Unit = {},
    val onTodayTaskEdit: (Int, String) -> Unit = { _, _ -> },
    val onTodayTasksClear: () -> Unit = {},
    val onScratchpadChanged: (String) -> Unit = {},
    val onScratchpadClear: () -> Unit = {},
)
