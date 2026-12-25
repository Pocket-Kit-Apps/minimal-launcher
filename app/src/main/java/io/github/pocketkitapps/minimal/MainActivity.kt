package io.github.pocketkitapps.minimal

import android.Manifest
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.view.WindowManager
import android.provider.Browser
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import io.github.pocketkitapps.minimal.apps.InstalledAppsRepository
import io.github.pocketkitapps.minimal.data.AppsPageParser
import io.github.pocketkitapps.minimal.data.CountdownTimer
import io.github.pocketkitapps.minimal.data.HiddenWebApps
import io.github.pocketkitapps.minimal.data.HomeTileId
import io.github.pocketkitapps.minimal.data.HomeTileLogic
import io.github.pocketkitapps.minimal.data.InstalledApp
import io.github.pocketkitapps.minimal.data.LandscapeDockLogic
import io.github.pocketkitapps.minimal.data.LauncherSettings
import io.github.pocketkitapps.minimal.data.LauncherStore
import io.github.pocketkitapps.minimal.data.NotificationBadgeMode
import io.github.pocketkitapps.minimal.data.Scratchpad
import io.github.pocketkitapps.minimal.data.TodayTasks
import io.github.pocketkitapps.minimal.data.PinItem
import io.github.pocketkitapps.minimal.data.PinKind
import io.github.pocketkitapps.minimal.data.PinLogic
import io.github.pocketkitapps.minimal.data.SettingsCodec
import io.github.pocketkitapps.minimal.data.WebApp
import io.github.pocketkitapps.minimal.data.WebAppBackup
import io.github.pocketkitapps.minimal.data.WebAppSort
import io.github.pocketkitapps.minimal.data.WebAppsFetcher
import io.github.pocketkitapps.minimal.data.WebIconCache
import io.github.pocketkitapps.minimal.data.WebIconFetcher
import io.github.pocketkitapps.minimal.ui.AppRow
import io.github.pocketkitapps.minimal.ui.IconRenderer
import io.github.pocketkitapps.minimal.ui.LauncherScreen
import io.github.pocketkitapps.minimal.ui.LauncherTab
import io.github.pocketkitapps.minimal.ui.LauncherUiState
import io.github.pocketkitapps.minimal.notifications.NotificationBadgeStore
import io.github.pocketkitapps.minimal.notifications.TimerAlerts
import io.github.pocketkitapps.minimal.ui.HomeTileActions
import io.github.pocketkitapps.minimal.ui.TabPagerLogic
import io.github.pocketkitapps.minimal.web.WebAppActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var store: LauncherStore
    private lateinit var pins: PinLogic
    private lateinit var installedRepo: InstalledAppsRepository
    private lateinit var icons: IconRenderer
    private lateinit var webIcons: WebIconCache
    private lateinit var settings: LauncherSettings

    private val ui = LauncherUiState()

    private var installedApps: List<InstalledApp> = emptyList()
    private var hubApps: List<WebApp> = emptyList()
    private var customApps: List<WebApp> = emptyList()
    private var hiddenWebUrls: Set<String> = emptySet()
    private var badgeCounts: Map<String, Int> = emptyMap()
    private val badgeJob = SupervisorJob()
    private val badgeScope = CoroutineScope(badgeJob + Dispatchers.Main.immediate)

    private val mainHandler = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private val iconIo = Executors.newFixedThreadPool(3)
    private val webIconInFlight = mutableSetOf<String>()

    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val dateFormat = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault())

    private val clockTick = object : Runnable {
        override fun run() {
            updateClock()
            val now = System.currentTimeMillis()
            mainHandler.postDelayed(this, 60_000L - (now % 60_000L) + 50L)
        }
    }

    private val timerTick = object : Runnable {
        override fun run() {
            ui.nowMs = System.currentTimeMillis()
            checkTimerCompletions()
            if (ui.pomodoro.timer.running || ui.quickTimer.running) {
                mainHandler.postDelayed(this, 250L)
            }
        }
    }

    private val burnInTick = object : Runnable {
        override fun run() {
            ui.burnInTick += 1
            if (keepScreenOnActive()) {
                mainHandler.postDelayed(this, 60_000L)
            }
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent != null) updateBattery(intent)
        }
    }

    private val timeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            updateClock()
        }
    }

    private val packageCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = refreshInstalledApps()
        override fun onPackageAdded(packageName: String, user: UserHandle) = refreshInstalledApps()
        override fun onPackageChanged(packageName: String, user: UserHandle) {
            icons.evict(packageName)
            refreshInstalledApps()
        }
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) =
            refreshInstalledApps()
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) =
            refreshInstalledApps()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        @Suppress("DEPRECATION")
        window.statusBarColor = Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.navigationBarColor = Color.TRANSPARENT
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        store = LauncherStore(this)
        pins = store.loadPins()
        installedRepo = InstalledAppsRepository(this)
        icons = IconRenderer(this)
        webIcons = WebIconCache(this)
        settings = store.loadSettings()
        hubApps = if (settings.hubUrl.isBlank()) emptyList() else store.loadCachedHubApps()
        customApps = store.loadCustomWebApps()
        hiddenWebUrls = store.loadHiddenWebAppUrls()
        loadHomeTileState()
        TimerAlerts.ensureChannel(this)

        ui.showWebApps = settings.showWebAppsTab
        ui.hubUrl = settings.hubUrl
        ui.configuredHubUrl = settings.hubUrl
        ui.currentTab = LauncherTab.HOME
        applyDisplaySettings()
        applyWebAppsVisibility()
        applyStatusBarVisibility()
        refreshOrientationState()
        refreshHiddenWebAppsUi()

        setContent {
            LauncherScreen(
                state = ui,
                onTabSelected = { selectTab(it) },
                onOpenSettings = { openSettings() },
                onCloseSettings = { closeSettings() },
                onShowWebAppsChanged = { setShowWebApps(it) },
                onOpenWebAppsInWebViewChanged = { setOpenWebAppsInWebView(it) },
                onBackupWebAppData = { openHubBackup() },
                onHideStatusBarChanged = { setHideStatusBar(it) },
                onShowHeaderChanged = { setShowHeader(it) },
                onShowHeaderBatteryChanged = { setShowHeaderBattery(it) },
                onNotificationBadgeModeChanged = { setNotificationBadgeMode(it) },
                onOpenNotificationAccess = { openNotificationAccess() },
                onOpenOwnAppInfo = { openOwnAppInfo() },
                onHubUrlChanged = { ui.hubUrl = it },
                onUseHubPreset = {
                    ui.hubUrl = AppsPageParser.POCKET_KIT_HUB
                    saveHubUrlAndRefresh(AppsPageParser.POCKET_KIT_HUB)
                },
                onSaveHubUrl = { saveHubUrlFromField() },
                onUnhideWebApp = { unhideWebApp(it) },
                onRestoreHiddenWebApps = { restoreHiddenWebApps() },
                onSearchChanged = {
                    ui.searchQuery = it
                    renderApps()
                },
                onRefreshWeb = { refreshWebTab(showSpinner = true) },
                onAddWebApp = { showAddWebAppDialog() },
                onRowClick = { tab, row -> onRowClick(tab, row) },
                onRowLongClick = { tab, row -> onRowLongClick(tab, row) },
                onAllowLandscapeChanged = { setAllowLandscape(it) },
                onKeepScreenOnWhileChargingLandscapeChanged = { setKeepScreenOnWhileChargingLandscape(it) },
                onHomeTileEnabledChanged = { tile, enabled -> setHomeTileEnabled(tile, enabled) },
                onHomeTileMoved = { tile, up -> moveHomeTile(tile, up) },
                homeTileActions = homeTileActions(),
            )
        }

        setupBack()
        refreshInstalledApps()
        renderHome()
        renderWebApps()
        if (settings.hubUrl.isNotBlank()) {
            refreshHubApps(showSpinner = false)
        } else {
            refreshWebIcons(force = false)
        }
    }

    override fun onStart() {
        super.onStart()
        installedRepo.launcherApps().registerCallback(packageCallback, mainHandler)
        registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), RECEIVER_NOT_EXPORTED)
        val timeFilter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        registerReceiver(timeReceiver, timeFilter, RECEIVER_NOT_EXPORTED)
        updateClock()
        mainHandler.removeCallbacks(clockTick)
        mainHandler.post(clockTick)
        refreshInstalledApps()
        applyStatusBarVisibility()
        refreshNotificationAccess()
        refreshOrientationState()
        applyKeepScreenOn()
        startTimerTicker()
        checkTimerCompletions()
        badgeScope.launch {
            NotificationBadgeStore.counts.collect { counts ->
                badgeCounts = counts
                renderHome()
                renderApps()
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyStatusBarVisibility()
    }

    override fun onStop() {
        super.onStop()
        installedRepo.launcherApps().unregisterCallback(packageCallback)
        unregisterReceiver(batteryReceiver)
        unregisterReceiver(timeReceiver)
        mainHandler.removeCallbacks(clockTick)
        mainHandler.removeCallbacks(timerTick)
        mainHandler.removeCallbacks(burnInTick)
        badgeJob.cancelChildren()
    }

    override fun onResume() {
        super.onResume()
        loadHomeTileState()
        refreshOrientationState()
        applyKeepScreenOn()
        startTimerTicker()
        checkTimerCompletions()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        refreshOrientationState()
        applyKeepScreenOn()
        applyStatusBarVisibility()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            ui.searchQuery = ""
            hideKeyboard()
            closeSettings()
            selectTab(LauncherTab.HOME)
            renderApps()
        }
    }

    override fun onDestroy() {
        io.shutdownNow()
        iconIo.shutdownNow()
        badgeJob.cancel()
        super.onDestroy()
    }

    private fun setupBack() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (ui.settingsOpen) {
                    closeSettings()
                    return
                }
                if (ui.currentTab != LauncherTab.HOME) {
                    ui.searchQuery = ""
                    hideKeyboard()
                    selectTab(LauncherTab.HOME)
                    renderApps()
                }
            }
        })
    }

    private fun openSettings() {
        ui.settingsOpen = true
        ui.showWebApps = settings.showWebAppsTab
        ui.hubUrl = settings.hubUrl
        ui.configuredHubUrl = settings.hubUrl
        applyDisplaySettings()
        refreshNotificationAccess()
        refreshHiddenWebAppsUi()
        hideKeyboard()
    }

    private fun closeSettings() {
        if (!ui.settingsOpen) return
        ui.settingsOpen = false
        selectTab(ui.currentTab)
    }

    private fun setShowWebApps(checked: Boolean) {
        settings = SettingsCodec.withShowWebAppsTab(settings, checked)
        store.saveSettings(settings)
        ui.showWebApps = checked
        applyWebAppsVisibility()
        val (tab, _) = TabPagerLogic.remapAfterToggle(ui.currentTab, checked)
        ui.currentTab = tab
        renderHome()
    }

    private fun setHideStatusBar(hide: Boolean) {
        settings = SettingsCodec.withHideStatusBar(settings, hide)
        store.saveSettings(settings)
        applyDisplaySettings()
        applyStatusBarVisibility()
    }

    private fun setShowHeader(show: Boolean) {
        settings = SettingsCodec.withShowHeader(settings, show)
        store.saveSettings(settings)
        applyDisplaySettings()
    }

    private fun setShowHeaderBattery(show: Boolean) {
        settings = SettingsCodec.withShowHeaderBattery(settings, show)
        store.saveSettings(settings)
        applyDisplaySettings()
    }

    private fun applyDisplaySettings() {
        ui.hideStatusBar = settings.hideStatusBar
        ui.showHeader = settings.showHeader
        ui.showHeaderBattery = settings.showHeaderBattery
        ui.notificationBadgeMode = settings.notificationBadgeMode
        ui.openWebAppsInWebView = settings.openWebAppsInWebView
        ui.homeTiles = settings.homeTiles
        ui.allowLandscape = settings.allowLandscape
        ui.keepScreenOnWhileChargingLandscape = settings.keepScreenOnWhileChargingLandscape
        applyOrientationLock()
        applyKeepScreenOn()
    }

    private fun setAllowLandscape(allow: Boolean) {
        settings = SettingsCodec.withAllowLandscape(settings, allow)
        store.saveSettings(settings)
        applyDisplaySettings()
        refreshOrientationState()
    }

    private fun setKeepScreenOnWhileChargingLandscape(keep: Boolean) {
        settings = SettingsCodec.withKeepScreenOnWhileChargingLandscape(settings, keep)
        store.saveSettings(settings)
        applyDisplaySettings()
    }

    private fun setHomeTileEnabled(tile: HomeTileId, enabled: Boolean) {
        settings = SettingsCodec.withHomeTiles(settings, HomeTileLogic.setEnabled(settings.homeTiles, tile, enabled))
        store.saveSettings(settings)
        applyDisplaySettings()
    }

    private fun moveHomeTile(tile: HomeTileId, up: Boolean) {
        val next = if (up) HomeTileLogic.moveUp(settings.homeTiles, tile) else HomeTileLogic.moveDown(settings.homeTiles, tile)
        settings = SettingsCodec.withHomeTiles(settings, next)
        store.saveSettings(settings)
        applyDisplaySettings()
    }

    private fun setOpenWebAppsInWebView(openInWebView: Boolean) {
        settings = SettingsCodec.withOpenWebAppsInWebView(settings, openInWebView)
        store.saveSettings(settings)
        applyDisplaySettings()
    }

    private fun setNotificationBadgeMode(mode: NotificationBadgeMode) {
        settings = SettingsCodec.withNotificationBadgeMode(settings, mode)
        store.saveSettings(settings)
        applyDisplaySettings()
        refreshNotificationAccess()
        renderHome()
        renderApps()
    }

    private fun refreshNotificationAccess() {
        ui.notificationAccessGranted = isNotificationAccessGranted()
    }

    private fun isNotificationAccessGranted(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners").orEmpty()
        return enabled.split(':').any { component ->
            component.substringBefore('/').equals(packageName, ignoreCase = false) ||
                component.contains(packageName)
        }
    }

    private fun openNotificationAccess() {
        try {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        } catch (_: Exception) {
            openOwnAppInfo()
        }
    }

    private fun openOwnAppInfo() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        startActivity(intent)
    }

    private fun applyStatusBarVisibility() {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        if (settings.hideStatusBar) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
            controller.show(WindowInsetsCompat.Type.statusBars())
        }
    }

    private fun applyWebAppsVisibility() {
        ui.showWebApps = settings.showWebAppsTab
        ui.homeEmptyText = getString(
            if (settings.showWebAppsTab) R.string.home_empty_with_web else R.string.home_empty_apps_only,
        )
    }

    private fun saveHubUrlFromField() {
        val normalized = AppsPageParser.normalizeHubUrl(ui.hubUrl)
        if (normalized == null) {
            Toast.makeText(this, R.string.invalid_hub_url, Toast.LENGTH_SHORT).show()
            return
        }
        saveHubUrlAndRefresh(normalized)
        Toast.makeText(this, R.string.settings_saved, Toast.LENGTH_SHORT).show()
    }

    private fun saveHubUrlAndRefresh(hubUrl: String) {
        settings = SettingsCodec.withHubUrl(settings, hubUrl)
        store.saveSettings(settings)
        ui.hubUrl = settings.hubUrl
        ui.configuredHubUrl = settings.hubUrl
        if (settings.hubUrl.isBlank()) {
            hubApps = emptyList()
            store.clearHubApps()
            applyWebAppsVisibility()
            refreshHiddenWebAppsUi()
            renderWebApps()
            renderHome()
        } else {
            applyWebAppsVisibility()
            refreshHubApps(showSpinner = true)
        }
    }

    private fun selectTab(tab: LauncherTab) {
        if (ui.settingsOpen) {
            ui.settingsOpen = false
        }
        val target = TabPagerLogic.clampTab(tab, settings.showWebAppsTab)
        ui.currentTab = target
        if (target != LauncherTab.APPS) hideKeyboard()
    }

    private fun updateClock() {
        val now = Date()
        ui.time = timeFormat.format(now)
        ui.date = dateFormat.format(now)
    }

    private fun updateBattery(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val percent = if (level >= 0) ((level * 100f) / scale).toInt() else 0
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        val charging = plugged || status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        ui.charging = charging
        ui.battery = if (charging) {
            "$percent%  ·  ${getString(R.string.charging)}"
        } else {
            "$percent%"
        }
        applyKeepScreenOn()
    }

    private fun refreshInstalledApps() {
        io.execute {
            val apps = installedRepo.load()
            mainHandler.post {
                installedApps = apps
                if (apps.isNotEmpty()) {
                    pins.pruneMissingAndroid(apps.map { it.pinKey }.toSet())
                    persistPins()
                }
                renderApps()
                renderHome()
            }
        }
    }

    private fun knownWebApps(): List<WebApp> {
        val hubUrls = hubApps.map { it.url }.toSet()
        return hubApps + customApps.filter { it.url !in hubUrls }
    }

    private fun visibleWebApps(): List<WebApp> =
        WebAppSort.alphabetical(HiddenWebApps.visibleApps(knownWebApps(), hiddenWebUrls))

    private fun persistHiddenWebApps() {
        store.saveHiddenWebAppUrls(hiddenWebUrls)
        refreshHiddenWebAppsUi()
    }

    private fun refreshHiddenWebAppsUi() {
        ui.hiddenWebApps = HiddenWebApps.hiddenItems(hiddenWebUrls, knownWebApps())
    }

    private fun hideWebApp(app: WebApp) {
        hiddenWebUrls = HiddenWebApps.hide(hiddenWebUrls, app.url)
        persistHiddenWebApps()
        renderWebApps()
        renderHome()
    }

    private fun unhideWebApp(url: String) {
        hiddenWebUrls = HiddenWebApps.unhide(hiddenWebUrls, url)
        persistHiddenWebApps()
        renderWebApps()
        renderHome()
        refreshWebIcons(force = false)
    }

    private fun restoreHiddenWebApps() {
        hiddenWebUrls = HiddenWebApps.restoreAll()
        persistHiddenWebApps()
        renderWebApps()
        renderHome()
        refreshWebIcons(force = false)
    }

    private fun renderHome() {
        val webByUrl = knownWebApps().associateBy { it.url }
        val androidByKey = installedApps.associateBy { it.pinKey }
        val rows = pins.snapshot().mapNotNull { pin ->
            when (pin.kind) {
                PinKind.WEB -> {
                    if (HiddenWebApps.isHidden(hiddenWebUrls, pin.key)) return@mapNotNull null
                    val app = webByUrl[pin.key]
                    val title = app?.name ?: pin.label
                    AppRow(id = homeRowId(pin), title = title, icon = webIconFor(pin.key, title))
                }
                PinKind.ANDROID -> {
                    val app = androidByKey[pin.key] ?: return@mapNotNull null
                    val cached = icons.cachedAndroidIcon(app.pinKey)
                    AppRow(
                        id = homeRowId(pin),
                        title = app.label,
                        icon = cached,
                        badgeCount = badgeCountFor(app.packageName),
                    )
                }
            }
        }
        ui.homeRows = rows
        loadMissingHomeIcons()
        refreshWebIcons(force = false)
    }

    private fun renderWebApps() {
        ui.webRows = visibleWebApps().map { app ->
            AppRow(
                id = app.url,
                title = app.name,
                subtitle = app.description.ifBlank { null },
                icon = webIconFor(app.url, app.name),
            )
        }
        refreshWebIcons(force = false)
    }

    private fun badgeCountFor(packageName: String): Int {
        if (settings.notificationBadgeMode == NotificationBadgeMode.OFF) return 0
        if (!ui.notificationAccessGranted) return 0
        return badgeCounts[packageName] ?: 0
    }

    private fun renderApps() {
        val query = ui.searchQuery.trim()
        val filtered = if (query.isEmpty()) {
            installedApps
        } else {
            installedApps.filter { it.label.contains(query, ignoreCase = true) }
        }
        ui.appRows = filtered.map { app ->
            AppRow(
                id = app.pinKey,
                title = app.label,
                icon = icons.cachedAndroidIcon(app.pinKey),
                badgeCount = badgeCountFor(app.packageName),
            )
        }
        loadMissingAppIcons(filtered)
    }

    private fun loadMissingHomeIcons() {
        for (pin in pins.snapshot()) {
            if (pin.kind != PinKind.ANDROID) continue
            val app = installedApps.firstOrNull { it.pinKey == pin.key } ?: continue
            if (icons.cachedAndroidIcon(app.pinKey) != null) continue
            loadAndroidIcon(app) { bitmap ->
                updateHomeIcon(homeRowId(pin), bitmap)
            }
        }
    }

    private fun loadMissingAppIcons(apps: List<InstalledApp>) {
        for (app in apps) {
            if (icons.cachedAndroidIcon(app.pinKey) != null) continue
            loadAndroidIcon(app) { bitmap ->
                updateAppIcon(app.pinKey, bitmap)
                val pin = pins.snapshot().firstOrNull { it.kind == PinKind.ANDROID && it.key == app.pinKey }
                if (pin != null) updateHomeIcon(homeRowId(pin), bitmap)
            }
        }
    }

    private fun loadAndroidIcon(app: InstalledApp, onReady: (Bitmap) -> Unit) {
        val user = installedRepo.userForSerial(app.userSerial) ?: return
        iconIo.execute {
            val bitmap = icons.loadAndroidIcon(app.pinKey, app.packageName, app.activityName, user)
            mainHandler.post { onReady(bitmap) }
        }
    }

    private fun updateHomeIcon(id: String, icon: Bitmap) {
        ui.homeRows = ui.homeRows.map { if (it.id == id) it.copy(icon = icon) else it }
    }

    private fun updateWebIcon(id: String, icon: Bitmap) {
        ui.webRows = ui.webRows.map { if (it.id == id) it.copy(icon = icon) else it }
    }

    private fun updateAppIcon(id: String, icon: Bitmap) {
        ui.appRows = ui.appRows.map { if (it.id == id) it.copy(icon = icon) else it }
    }

    private fun homeRowId(pin: PinItem): String = "${pin.kind.name}:${pin.key}"

    private fun persistPins() {
        store.savePins(pins)
    }

    private fun onRowClick(tab: LauncherTab, row: AppRow) {
        when (tab) {
            LauncherTab.HOME -> openHomeRow(row)
            LauncherTab.WEB -> openWebApp(row.id)
            LauncherTab.APPS -> openInstalled(row.id)
        }
    }

    private fun onRowLongClick(tab: LauncherTab, row: AppRow) {
        when (tab) {
            LauncherTab.HOME -> showHomeMenu(row)
            LauncherTab.WEB -> showWebMenu(row)
            LauncherTab.APPS -> showAppsMenu(row)
        }
    }

    private fun openHomeRow(row: AppRow) {
        val pin = pinFromHomeRow(row.id) ?: return
        when (pin.kind) {
            PinKind.WEB -> openWebApp(pin.key)
            PinKind.ANDROID -> openInstalled(pin.key)
        }
    }

    private fun pinFromHomeRow(id: String): PinItem? {
        val split = id.split(":", limit = 2)
        if (split.size != 2) return null
        val kind = runCatching { PinKind.valueOf(split[0]) }.getOrNull() ?: return null
        return pins.snapshot().firstOrNull { it.kind == kind && it.key == split[1] }
    }

    private fun openInstalled(pinKey: String) {
        val app = installedApps.firstOrNull { it.pinKey == pinKey } ?: return
        val user = installedRepo.userForSerial(app.userSerial) ?: return
        try {
            installedRepo.launcherApps().startMainActivity(
                ComponentName(app.packageName, app.activityName),
                user,
                null,
                null,
            )
        } catch (_: Exception) {
            val launch = packageManager.getLaunchIntentForPackage(app.packageName)
            if (launch != null) startActivity(launch)
        }
    }

    private fun openWebApp(url: String, forceBrowser: Boolean = false, title: String? = null) {
        if (forceBrowser || !settings.openWebAppsInWebView) {
            openWebAppInBrowser(url)
            return
        }
        val app = knownWebApps().firstOrNull { it.url == url }
        val name = title?.ifBlank { null } ?: app?.name?.ifBlank { null } ?: url
        val documentUrl = HiddenWebApps.normalizeUrl(url) ?: url
        val intent = Intent(this, WebAppActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse(documentUrl)
            putExtra(WebAppActivity.EXTRA_URL, url)
            putExtra(WebAppActivity.EXTRA_NAME, name)
            addFlags(Intent.FLAG_ACTIVITY_NEW_DOCUMENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            openWebAppInBrowser(url)
        }
    }

    private fun openHubBackup() {
        if (!settings.openWebAppsInWebView) return
        val backupUrl = WebAppBackup.backupUrl(settings.hubUrl) ?: return
        openWebApp(backupUrl, title = getString(R.string.settings_backup_web_app_data))
    }

    private fun openWebAppInBrowser(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            putExtra(Browser.EXTRA_APPLICATION_ID, packageName)
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, R.string.no_browser, Toast.LENGTH_SHORT).show()
        }
    }

    private fun showHomeMenu(row: AppRow) {
        val pin = pinFromHomeRow(row.id) ?: return
        val index = pins.snapshot().indexOfFirst { it.kind == pin.kind && it.key == pin.key }
        val labels = mutableListOf<String>()
        if (index > 0) labels += getString(R.string.move_up)
        if (index >= 0 && index < pins.snapshot().lastIndex) labels += getString(R.string.move_down)
        labels += getString(R.string.remove_from_home)
        if (pin.kind == PinKind.WEB) labels += getString(R.string.open_in_browser)
        if (pin.kind == PinKind.ANDROID) labels += getString(R.string.app_info)
        AlertDialog.Builder(this)
            .setTitle(row.title)
            .setItems(labels.toTypedArray()) { _, which ->
                when (labels[which]) {
                    getString(R.string.move_up) -> {
                        pins.moveUp(index)
                        persistPins()
                        renderHome()
                    }
                    getString(R.string.move_down) -> {
                        pins.moveDown(index)
                        persistPins()
                        renderHome()
                    }
                    getString(R.string.remove_from_home) -> {
                        pins.unpin(pin.kind, pin.key)
                        persistPins()
                        renderHome()
                    }
                    getString(R.string.open_in_browser) -> openWebApp(pin.key, forceBrowser = true)
                    getString(R.string.app_info) -> openAppInfo(pin.key)
                }
            }
            .show()
    }

    private fun showWebMenu(row: AppRow) {
        val app = visibleWebApps().firstOrNull { it.url == row.id } ?: return
        val pinned = pins.isPinned(PinKind.WEB, app.url)
        val labels = mutableListOf(
            getString(if (pinned) R.string.unpin_from_home else R.string.pin_to_home),
            getString(R.string.open_in_browser),
            getString(R.string.hide),
        )
        if (app.custom) labels += getString(R.string.delete)
        AlertDialog.Builder(this)
            .setTitle(app.name)
            .setItems(labels.toTypedArray()) { _, which ->
                when (labels[which]) {
                    getString(R.string.pin_to_home), getString(R.string.unpin_from_home) -> {
                        pins.toggle(PinItem(PinKind.WEB, app.url, app.name))
                        persistPins()
                        renderHome()
                    }
                    getString(R.string.open_in_browser) -> openWebApp(app.url, forceBrowser = true)
                    getString(R.string.hide) -> hideWebApp(app)
                    getString(R.string.delete) -> deleteCustomWebApp(app)
                }
            }
            .show()
    }

    private fun showAppsMenu(row: AppRow) {
        val app = installedApps.firstOrNull { it.pinKey == row.id } ?: return
        val pinned = pins.isPinned(PinKind.ANDROID, app.pinKey)
        val labels = arrayOf(
            getString(if (pinned) R.string.unpin_from_home else R.string.pin_to_home),
            getString(R.string.app_info),
            getString(R.string.uninstall),
        )
        AlertDialog.Builder(this)
            .setTitle(app.label)
            .setItems(labels) { _, which ->
                when (which) {
                    0 -> {
                        pins.toggle(PinItem(PinKind.ANDROID, app.pinKey, app.label))
                        persistPins()
                        renderHome()
                    }
                    1 -> openAppInfo(app.pinKey)
                    2 -> uninstallApp(app)
                }
            }
            .show()
    }

    private fun openAppInfo(pinKey: String) {
        val app = installedApps.firstOrNull { it.pinKey == pinKey } ?: return
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", app.packageName, null)
        }
        startActivity(intent)
    }

    private fun uninstallApp(app: InstalledApp) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", app.packageName, null)
        }
        startActivity(intent)
    }

    private fun showAddWebAppDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_add_web_app, null)
        val nameInput = view.findViewById<EditText>(R.id.input_name)
        val urlInput = view.findViewById<EditText>(R.id.input_url)
        AlertDialog.Builder(this)
            .setTitle(R.string.add_web_app)
            .setView(view)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.save) { _, _ ->
                val name = nameInput.text?.toString()?.trim().orEmpty()
                val url = AppsPageParser.normalizeUserUrl(urlInput.text?.toString().orEmpty())
                if (name.isBlank() || url == null) {
                    Toast.makeText(this, R.string.invalid_web_app, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val existing = knownWebApps().firstOrNull {
                    it.url == url || HiddenWebApps.normalizeUrl(it.url) == HiddenWebApps.normalizeUrl(url)
                }
                if (existing != null) {
                    if (HiddenWebApps.isHidden(hiddenWebUrls, existing.url)) {
                        unhideWebApp(existing.url)
                    } else {
                        Toast.makeText(this, R.string.invalid_web_app, Toast.LENGTH_SHORT).show()
                    }
                    return@setPositiveButton
                }
                customApps = customApps + WebApp(name = name, url = url, custom = true)
                store.saveCustomWebApps(customApps)
                webIcons.remove(url)
                renderWebApps()
                renderHome()
                refreshWebIcons(force = true, onlyUrl = url)
            }
            .show()
    }

    private fun deleteCustomWebApp(app: WebApp) {
        customApps = customApps.filterNot { it.url == app.url }
        store.saveCustomWebApps(customApps)
        hiddenWebUrls = HiddenWebApps.unhide(hiddenWebUrls, app.url)
        persistHiddenWebApps()
        pins.unpin(PinKind.WEB, app.url)
        persistPins()
        renderWebApps()
        renderHome()
    }

    private fun webIconFor(url: String, name: String): Bitmap {
        val cached = webIcons.get(url)
        return if (cached != null) icons.monochromeWebIcon(cached) else icons.monogram(name)
    }

    private fun refreshWebTab(showSpinner: Boolean) {
        if (settings.hubUrl.isNotBlank()) {
            refreshHubApps(showSpinner)
        } else {
            if (showSpinner) ui.refreshing = true
            refreshWebIcons(force = true)
            ui.refreshing = false
        }
    }

    private fun refreshWebIcons(force: Boolean, onlyUrl: String? = null) {
        val apps = visibleWebApps().filter { onlyUrl == null || it.url == onlyUrl }
        for (app in apps) {
            if (!force && webIcons.get(app.url) != null) continue
            val started = synchronized(webIconInFlight) { webIconInFlight.add(app.url) }
            if (!started) continue
            if (force) webIcons.remove(app.url)
            iconIo.execute {
                val decoded = runCatching { WebIconFetcher.fetchIcon(app.url) }.getOrNull()
                if (decoded != null) webIcons.put(app.url, decoded)
                synchronized(webIconInFlight) { webIconInFlight.remove(app.url) }
                mainHandler.post {
                    val icon = webIconFor(app.url, app.name)
                    updateWebIcon(app.url, icon)
                    val pin = pins.snapshot().firstOrNull { it.kind == PinKind.WEB && it.key == app.url }
                    if (pin != null) updateHomeIcon(homeRowId(pin), icon)
                }
            }
        }
    }

    private fun refreshHubApps(showSpinner: Boolean) {
        val hubUrl = settings.hubUrl
        if (hubUrl.isBlank()) {
            ui.refreshing = false
            refreshWebIcons(force = showSpinner)
            return
        }
        if (showSpinner) ui.refreshing = true
        io.execute {
            val result = runCatching { WebAppsFetcher.fetch(hubUrl) }
            mainHandler.post {
                ui.refreshing = false
                result.onSuccess { apps ->
                    hubApps = apps
                    store.saveHubApps(apps)
                    val urls = knownWebApps().map { it.url }.toSet()
                    pins.pruneMissingWeb(urls)
                    persistPins()
                    refreshHiddenWebAppsUi()
                    renderWebApps()
                    renderHome()
                    refreshWebIcons(force = showSpinner)
                }.onFailure {
                    if (showSpinner) {
                        Toast.makeText(this, R.string.refresh_failed, Toast.LENGTH_SHORT).show()
                    }
                    refreshWebIcons(force = showSpinner)
                }
            }
        }
    }

    private fun hideKeyboard() {
        val imm = getSystemService(InputMethodManager::class.java)
        val token = currentFocus?.windowToken ?: window.decorView.windowToken
        imm.hideSoftInputFromWindow(token, 0)
        currentFocus?.clearFocus()
    }

    private fun loadHomeTileState() {
        ui.pomodoro = store.loadPomodoro()
        val (minutes, timer) = store.loadQuickTimer()
        ui.quickTimerMinutes = minutes
        ui.quickTimer = timer
        ui.todayTasks = store.loadTodayTasks()
        ui.scratchpad = store.loadScratchpad()
        ui.nowMs = System.currentTimeMillis()
    }

    private fun homeTileActions(): HomeTileActions = HomeTileActions(
        onPomodoroStart = { startPomodoro() },
        onPomodoroPause = { pausePomodoro() },
        onPomodoroReset = { resetPomodoro() },
        onPomodoroWorkMinutes = { minutes ->
            ui.pomodoro = ui.pomodoro.withWorkMinutes(minutes)
            store.savePomodoro(ui.pomodoro)
        },
        onPomodoroBreakMinutes = { minutes ->
            ui.pomodoro = ui.pomodoro.withBreakMinutes(minutes)
            store.savePomodoro(ui.pomodoro)
        },
        onQuickTimerStart = { startQuickTimer() },
        onQuickTimerPause = { pauseQuickTimer() },
        onQuickTimerReset = { resetQuickTimer() },
        onQuickTimerMinutes = { minutes -> setQuickTimerMinutes(minutes) },
        onTodayTaskToggle = { index ->
            ui.todayTasks = TodayTasks.toggle(ui.todayTasks, index)
            store.saveTodayTasks(ui.todayTasks)
        },
        onTodayTaskAdd = { text ->
            ui.todayTasks = TodayTasks.add(ui.todayTasks, text)
            store.saveTodayTasks(ui.todayTasks)
        },
        onTodayTaskEdit = { index, text ->
            ui.todayTasks = TodayTasks.update(ui.todayTasks, index, text)
            store.saveTodayTasks(ui.todayTasks)
        },
        onTodayTasksClear = {
            ui.todayTasks = TodayTasks.clear()
            store.saveTodayTasks(ui.todayTasks)
        },
        onScratchpadChanged = { text ->
            ui.scratchpad = Scratchpad.normalize(text)
            store.saveScratchpad(ui.scratchpad)
        },
        onScratchpadClear = {
            ui.scratchpad = Scratchpad.clear()
            store.saveScratchpad(ui.scratchpad)
        },
    )

    private fun startPomodoro() {
        requestTimerNotificationPermission()
        val now = System.currentTimeMillis()
        ui.nowMs = now
        ui.pomodoro = ui.pomodoro.start(now)
        store.savePomodoro(ui.pomodoro)
        TimerAlerts.schedule(this, TimerAlerts.KIND_POMODORO, ui.pomodoro.timer.endAtMs)
        startTimerTicker()
    }

    private fun pausePomodoro() {
        val now = System.currentTimeMillis()
        ui.nowMs = now
        ui.pomodoro = ui.pomodoro.pause(now)
        store.savePomodoro(ui.pomodoro)
        TimerAlerts.cancel(this, TimerAlerts.KIND_POMODORO)
    }

    private fun resetPomodoro() {
        ui.pomodoro = ui.pomodoro.reset()
        store.savePomodoro(ui.pomodoro)
        TimerAlerts.cancel(this, TimerAlerts.KIND_POMODORO)
        ui.nowMs = System.currentTimeMillis()
    }

    private fun startQuickTimer() {
        requestTimerNotificationPermission()
        val now = System.currentTimeMillis()
        ui.nowMs = now
        ui.quickTimer = ui.quickTimer.start(now)
        store.saveQuickTimer(ui.quickTimerMinutes, ui.quickTimer)
        TimerAlerts.schedule(this, TimerAlerts.KIND_QUICK, ui.quickTimer.endAtMs)
        startTimerTicker()
    }

    private fun pauseQuickTimer() {
        val now = System.currentTimeMillis()
        ui.nowMs = now
        ui.quickTimer = ui.quickTimer.pause(now)
        store.saveQuickTimer(ui.quickTimerMinutes, ui.quickTimer)
        TimerAlerts.cancel(this, TimerAlerts.KIND_QUICK)
    }

    private fun resetQuickTimer() {
        ui.quickTimer = CountdownTimer(CountdownTimer.minutes(ui.quickTimerMinutes))
        store.saveQuickTimer(ui.quickTimerMinutes, ui.quickTimer)
        TimerAlerts.cancel(this, TimerAlerts.KIND_QUICK)
        ui.nowMs = System.currentTimeMillis()
    }

    private fun setQuickTimerMinutes(minutes: Int) {
        val safe = minutes.coerceIn(1, 180)
        ui.quickTimerMinutes = safe
        if (!ui.quickTimer.running) {
            ui.quickTimer = CountdownTimer(CountdownTimer.minutes(safe))
        }
        store.saveQuickTimer(ui.quickTimerMinutes, ui.quickTimer)
    }

    private fun startTimerTicker() {
        mainHandler.removeCallbacks(timerTick)
        ui.nowMs = System.currentTimeMillis()
        if (ui.pomodoro.timer.running || ui.quickTimer.running) {
            mainHandler.post(timerTick)
        }
    }

    private fun checkTimerCompletions() {
        val now = System.currentTimeMillis()
        ui.nowMs = now
        val storedPomodoro = store.loadPomodoro()
        if (storedPomodoro.timer.running && storedPomodoro.timer.isComplete(now) && !storedPomodoro.timer.completedNotified) {
            ui.pomodoro = storedPomodoro.completeAndAdvance()
            store.savePomodoro(ui.pomodoro)
            TimerAlerts.cancel(this, TimerAlerts.KIND_POMODORO)
            TimerAlerts.notifyDone(this, TimerAlerts.KIND_POMODORO)
        } else {
            ui.pomodoro = storedPomodoro
        }
        val (minutes, storedQuick) = store.loadQuickTimer()
        ui.quickTimerMinutes = minutes
        if (storedQuick.running && storedQuick.isComplete(now) && !storedQuick.completedNotified) {
            ui.quickTimer = storedQuick.markNotified()
            store.saveQuickTimer(ui.quickTimerMinutes, ui.quickTimer)
            TimerAlerts.cancel(this, TimerAlerts.KIND_QUICK)
            TimerAlerts.notifyDone(this, TimerAlerts.KIND_QUICK)
        } else {
            ui.quickTimer = storedQuick
        }
    }

    private fun requestTimerNotificationPermission() {
        if (Build.VERSION.SDK_INT < 33) return
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 71)
    }

    private fun applyOrientationLock() {
        requestedOrientation = if (settings.allowLandscape) {
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        } else {
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    private fun refreshOrientationState() {
        ui.landscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    }

    private fun keepScreenOnActive(): Boolean = LandscapeDockLogic.shouldKeepScreenOn(
        settings.keepScreenOnWhileChargingLandscape,
        ui.charging,
        ui.landscape,
    )

    private fun applyKeepScreenOn() {
        if (keepScreenOnActive()) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            mainHandler.removeCallbacks(burnInTick)
            mainHandler.postDelayed(burnInTick, 60_000L)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            mainHandler.removeCallbacks(burnInTick)
            ui.burnInTick = 0
        }
    }
}
