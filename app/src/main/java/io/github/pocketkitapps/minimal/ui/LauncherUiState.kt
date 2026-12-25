package io.github.pocketkitapps.minimal.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.pocketkitapps.minimal.data.CountdownTimer
import io.github.pocketkitapps.minimal.data.HiddenWebAppItem
import io.github.pocketkitapps.minimal.data.HomeTileId
import io.github.pocketkitapps.minimal.data.NotificationBadgeMode
import io.github.pocketkitapps.minimal.data.PomodoroState
import io.github.pocketkitapps.minimal.data.TodayTask

class LauncherUiState {
    var time by mutableStateOf("")
    var date by mutableStateOf("")
    var battery by mutableStateOf("")
    var homeRows by mutableStateOf<List<AppRow>>(emptyList())
    var webRows by mutableStateOf<List<AppRow>>(emptyList())
    var appRows by mutableStateOf<List<AppRow>>(emptyList())
    var searchQuery by mutableStateOf("")
    var showWebApps by mutableStateOf(true)
    var hideStatusBar by mutableStateOf(false)
    var showHeader by mutableStateOf(true)
    var showHeaderBattery by mutableStateOf(true)
    var notificationBadgeMode by mutableStateOf(NotificationBadgeMode.OFF)
    var notificationAccessGranted by mutableStateOf(false)
    var openWebAppsInWebView by mutableStateOf(true)
    var hubUrl by mutableStateOf("")
    var configuredHubUrl by mutableStateOf("")
    var settingsOpen by mutableStateOf(false)
    var refreshing by mutableStateOf(false)
    var currentTab by mutableStateOf(LauncherTab.HOME)
    var homeEmptyText by mutableStateOf("")
    var hiddenWebApps by mutableStateOf<List<HiddenWebAppItem>>(emptyList())
    var homeTiles by mutableStateOf(HomeTileId.defaultOrder)
    var allowLandscape by mutableStateOf(true)
    var keepScreenOnWhileChargingLandscape by mutableStateOf(false)
    var landscape by mutableStateOf(false)
    var charging by mutableStateOf(false)
    var burnInTick by mutableStateOf(0)
    var nowMs by mutableStateOf(System.currentTimeMillis())
    var pomodoro by mutableStateOf(PomodoroState())
    var quickTimerMinutes by mutableStateOf(5)
    var quickTimer by mutableStateOf(CountdownTimer(CountdownTimer.minutes(5)))
    var todayTasks by mutableStateOf<List<TodayTask>>(emptyList())
    var scratchpad by mutableStateOf("")
}
