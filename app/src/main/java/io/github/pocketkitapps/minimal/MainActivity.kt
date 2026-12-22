package io.github.pocketkitapps.minimal

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.graphics.Color
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import io.github.pocketkitapps.minimal.apps.InstalledAppsRepository
import io.github.pocketkitapps.minimal.data.AppsPageParser
import io.github.pocketkitapps.minimal.data.InstalledApp
import io.github.pocketkitapps.minimal.data.LauncherSettings
import io.github.pocketkitapps.minimal.data.LauncherStore
import io.github.pocketkitapps.minimal.data.PinItem
import io.github.pocketkitapps.minimal.data.PinKind
import io.github.pocketkitapps.minimal.data.PinLogic
import io.github.pocketkitapps.minimal.data.SettingsCodec
import io.github.pocketkitapps.minimal.data.WebApp
import io.github.pocketkitapps.minimal.data.WebAppsFetcher
import io.github.pocketkitapps.minimal.ui.AppRow
import io.github.pocketkitapps.minimal.ui.AppRowAdapter
import io.github.pocketkitapps.minimal.ui.IconRenderer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private enum class Tab { HOME, WEB, APPS }

    private lateinit var store: LauncherStore
    private lateinit var pins: PinLogic
    private lateinit var installedRepo: InstalledAppsRepository
    private lateinit var icons: IconRenderer
    private lateinit var settings: LauncherSettings

    private lateinit var panelHome: View
    private lateinit var panelWeb: View
    private lateinit var panelApps: View
    private lateinit var panelSettings: View
    private lateinit var tabHome: TextView
    private lateinit var tabWeb: TextView
    private lateinit var tabApps: TextView
    private lateinit var homeTime: TextView
    private lateinit var homeDate: TextView
    private lateinit var homeBattery: TextView
    private lateinit var homeEmpty: TextView
    private lateinit var webSwipe: SwipeRefreshLayout
    private lateinit var webEmpty: TextView
    private lateinit var webRefresh: View
    private lateinit var appsSearch: EditText
    private lateinit var settingsShowWeb: Switch
    private lateinit var settingsHubUrl: EditText

    private lateinit var homeAdapter: AppRowAdapter
    private lateinit var webAdapter: AppRowAdapter
    private lateinit var appsAdapter: AppRowAdapter

    private var currentTab = Tab.HOME
    private var settingsOpen = false
    private var installedApps: List<InstalledApp> = emptyList()
    private var hubApps: List<WebApp> = emptyList()
    private var customApps: List<WebApp> = emptyList()
    private var searchQuery: String = ""

    private val mainHandler = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private val iconIo = Executors.newFixedThreadPool(2)

    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val dateFormat = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault())

    private val clockTick = object : Runnable {
        override fun run() {
            updateClock()
            val now = System.currentTimeMillis()
            mainHandler.postDelayed(this, 60_000L - (now % 60_000L) + 50L)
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

        setContentView(R.layout.activity_main)
        bindViews()
        applyInsets()

        store = LauncherStore(this)
        pins = store.loadPins()
        installedRepo = InstalledAppsRepository(this)
        icons = IconRenderer(this)
        settings = store.loadSettings()
        hubApps = if (settings.hubUrl.isBlank()) emptyList() else store.loadCachedHubApps()
        customApps = store.loadCustomWebApps()

        setupLists()
        setupTabs()
        setupSearch()
        setupWebActions()
        setupSettings()
        setupBack()

        applyWebAppsVisibility()
        refreshInstalledApps()
        renderHome()
        renderWebApps()
        showTab(Tab.HOME)
        if (settings.hubUrl.isNotBlank()) {
            refreshHubApps(showSpinner = false)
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
    }

    override fun onStop() {
        super.onStop()
        installedRepo.launcherApps().unregisterCallback(packageCallback)
        unregisterReceiver(batteryReceiver)
        unregisterReceiver(timeReceiver)
        mainHandler.removeCallbacks(clockTick)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            appsSearch.setText("")
            hideKeyboard()
            closeSettings()
            showTab(Tab.HOME)
        }
    }

    override fun onDestroy() {
        io.shutdownNow()
        iconIo.shutdownNow()
        super.onDestroy()
    }

    private fun bindViews() {
        panelHome = findViewById(R.id.panel_home)
        panelWeb = findViewById(R.id.panel_web)
        panelApps = findViewById(R.id.panel_apps)
        panelSettings = findViewById(R.id.panel_settings)
        tabHome = findViewById(R.id.tab_home)
        tabWeb = findViewById(R.id.tab_web)
        tabApps = findViewById(R.id.tab_apps)
        homeTime = findViewById(R.id.home_time)
        homeDate = findViewById(R.id.home_date)
        homeBattery = findViewById(R.id.home_battery)
        homeEmpty = findViewById(R.id.home_empty)
        webSwipe = findViewById(R.id.web_swipe)
        webEmpty = findViewById(R.id.web_empty)
        webRefresh = findViewById(R.id.web_refresh)
        appsSearch = findViewById(R.id.apps_search)
        settingsShowWeb = findViewById(R.id.settings_show_web)
        settingsHubUrl = findViewById(R.id.settings_hub_url)
    }

    private fun applyInsets() {
        val root = findViewById<View>(R.id.root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
    }

    private fun setupLists() {
        homeAdapter = AppRowAdapter(
            onClick = { row -> openHomeRow(row) },
            onLongClick = { row, _ -> showHomeMenu(row) },
        )
        webAdapter = AppRowAdapter(
            onClick = { row -> openWebApp(row.id) },
            onLongClick = { row, _ -> showWebMenu(row) },
        )
        appsAdapter = AppRowAdapter(
            onClick = { row -> openInstalled(row.id) },
            onLongClick = { row, _ -> showAppsMenu(row) },
        )
        findViewById<RecyclerView>(R.id.home_list).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = homeAdapter
        }
        findViewById<RecyclerView>(R.id.web_list).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = webAdapter
        }
        findViewById<RecyclerView>(R.id.apps_list).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = appsAdapter
        }
        webSwipe.setColorSchemeColors(Color.WHITE)
        webSwipe.setProgressBackgroundColorSchemeColor(Color.BLACK)
        webSwipe.setOnRefreshListener { refreshHubApps(showSpinner = true) }
    }

    private fun setupTabs() {
        tabHome.setOnClickListener { showTab(Tab.HOME) }
        tabWeb.setOnClickListener { showTab(Tab.WEB) }
        tabApps.setOnClickListener { showTab(Tab.APPS) }
        findViewById<View>(R.id.home_settings).setOnClickListener { openSettings() }
    }

    private fun setupSearch() {
        appsSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                searchQuery = s?.toString().orEmpty()
                renderApps()
            }
        })
    }

    private fun setupWebActions() {
        webRefresh.setOnClickListener { refreshHubApps(showSpinner = true) }
        findViewById<View>(R.id.web_add).setOnClickListener { showAddWebAppDialog() }
    }

    private fun setupSettings() {
        settingsShowWeb.isChecked = settings.showWebAppsTab
        settingsHubUrl.setText(settings.hubUrl)
        settingsShowWeb.setOnCheckedChangeListener { _, checked ->
            settings = SettingsCodec.withShowWebAppsTab(settings, checked)
            store.saveSettings(settings)
            applyWebAppsVisibility()
            if (!checked && currentTab == Tab.WEB) showTab(Tab.HOME)
            renderHome()
        }
        findViewById<View>(R.id.settings_hub_preset).setOnClickListener {
            settingsHubUrl.setText(AppsPageParser.POCKET_KIT_HUB)
            saveHubUrlAndRefresh(AppsPageParser.POCKET_KIT_HUB)
        }
        findViewById<View>(R.id.settings_save).setOnClickListener {
            val normalized = AppsPageParser.normalizeHubUrl(settingsHubUrl.text?.toString().orEmpty())
            if (normalized == null) {
                Toast.makeText(this, R.string.invalid_hub_url, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            saveHubUrlAndRefresh(normalized)
            Toast.makeText(this, R.string.settings_saved, Toast.LENGTH_SHORT).show()
        }
        findViewById<View>(R.id.settings_close).setOnClickListener { closeSettings() }
    }

    private fun setupBack() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (settingsOpen) {
                    closeSettings()
                    return
                }
                if (currentTab != Tab.HOME) {
                    appsSearch.setText("")
                    hideKeyboard()
                    showTab(Tab.HOME)
                }
            }
        })
    }

    private fun openSettings() {
        settingsOpen = true
        settingsShowWeb.isChecked = settings.showWebAppsTab
        settingsHubUrl.setText(settings.hubUrl)
        panelHome.visibility = View.GONE
        panelWeb.visibility = View.GONE
        panelApps.visibility = View.GONE
        panelSettings.visibility = View.VISIBLE
        hideKeyboard()
    }

    private fun closeSettings() {
        if (!settingsOpen) return
        settingsOpen = false
        panelSettings.visibility = View.GONE
        showTab(currentTab)
    }

    private fun applyWebAppsVisibility() {
        tabWeb.visibility = if (settings.showWebAppsTab) View.VISIBLE else View.GONE
        homeEmpty.setText(
            if (settings.showWebAppsTab) R.string.home_empty_with_web else R.string.home_empty_apps_only,
        )
        val hasHub = settings.hubUrl.isNotBlank()
        webRefresh.visibility = if (hasHub) View.VISIBLE else View.GONE
        webSwipe.isEnabled = hasHub
    }

    private fun saveHubUrlAndRefresh(hubUrl: String) {
        settings = SettingsCodec.withHubUrl(settings, hubUrl)
        store.saveSettings(settings)
        settingsHubUrl.setText(settings.hubUrl)
        if (settings.hubUrl.isBlank()) {
            hubApps = emptyList()
            store.clearHubApps()
            applyWebAppsVisibility()
            renderWebApps()
            renderHome()
        } else {
            applyWebAppsVisibility()
            refreshHubApps(showSpinner = true)
        }
    }

    private fun showTab(tab: Tab) {
        val target = if (tab == Tab.WEB && !settings.showWebAppsTab) Tab.HOME else tab
        currentTab = target
        if (settingsOpen) return
        panelSettings.visibility = View.GONE
        panelHome.visibility = if (target == Tab.HOME) View.VISIBLE else View.GONE
        panelWeb.visibility = if (target == Tab.WEB) View.VISIBLE else View.GONE
        panelApps.visibility = if (target == Tab.APPS) View.VISIBLE else View.GONE
        tabHome.setTextColor(if (target == Tab.HOME) Color.WHITE else Color.parseColor("#888888"))
        tabWeb.setTextColor(if (target == Tab.WEB) Color.WHITE else Color.parseColor("#888888"))
        tabApps.setTextColor(if (target == Tab.APPS) Color.WHITE else Color.parseColor("#888888"))
        if (target != Tab.APPS) hideKeyboard()
    }

    private fun updateClock() {
        val now = Date()
        homeTime.text = timeFormat.format(now)
        homeDate.text = dateFormat.format(now)
    }

    private fun updateBattery(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val percent = if (level >= 0) ((level * 100f) / scale).toInt() else 0
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        val charging = plugged || status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        homeBattery.text = if (charging) {
            "$percent%  ·  ${getString(R.string.charging)}"
        } else {
            "$percent%"
        }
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

    private fun allWebApps(): List<WebApp> {
        val hubUrls = hubApps.map { it.url }.toSet()
        return hubApps + customApps.filter { it.url !in hubUrls }
    }

    private fun renderHome() {
        val webByUrl = allWebApps().associateBy { it.url }
        val androidByKey = installedApps.associateBy { it.pinKey }
        val rows = pins.snapshot().mapNotNull { pin ->
            when (pin.kind) {
                PinKind.WEB -> {
                    val app = webByUrl[pin.key]
                    val title = app?.name ?: pin.label
                    AppRow(id = homeRowId(pin), title = title, icon = icons.webAppIcon())
                }
                PinKind.ANDROID -> {
                    val app = androidByKey[pin.key] ?: return@mapNotNull null
                    val cached = icons.cachedAndroidIcon(app.pinKey)
                    AppRow(id = homeRowId(pin), title = app.label, icon = cached)
                }
            }
        }
        homeAdapter.submit(rows)
        homeEmpty.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
        findViewById<RecyclerView>(R.id.home_list).visibility =
            if (rows.isEmpty()) View.INVISIBLE else View.VISIBLE
        loadMissingHomeIcons(rows)
    }

    private fun renderWebApps() {
        val rows = allWebApps().map { app ->
            AppRow(
                id = app.url,
                title = app.name,
                subtitle = app.description.ifBlank { null },
                icon = icons.webAppIcon(),
            )
        }
        webAdapter.submit(rows)
        webEmpty.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun renderApps() {
        val query = searchQuery.trim()
        val filtered = if (query.isEmpty()) {
            installedApps
        } else {
            installedApps.filter { it.label.contains(query, ignoreCase = true) }
        }
        val rows = filtered.map { app ->
            AppRow(
                id = app.pinKey,
                title = app.label,
                icon = icons.cachedAndroidIcon(app.pinKey),
            )
        }
        appsAdapter.submit(rows)
        loadMissingAppIcons(filtered)
    }

    private fun loadMissingHomeIcons(rows: List<AppRow>) {
        for (pin in pins.snapshot()) {
            if (pin.kind != PinKind.ANDROID) continue
            val app = installedApps.firstOrNull { it.pinKey == pin.key } ?: continue
            if (icons.cachedAndroidIcon(app.pinKey) != null) continue
            loadAndroidIcon(app) { bitmap ->
                homeAdapter.updateIcon(homeRowId(pin), bitmap)
            }
        }
    }

    private fun loadMissingAppIcons(apps: List<InstalledApp>) {
        for (app in apps) {
            if (icons.cachedAndroidIcon(app.pinKey) != null) continue
            loadAndroidIcon(app) { bitmap ->
                appsAdapter.updateIcon(app.pinKey, bitmap)
                val pin = pins.snapshot().firstOrNull { it.kind == PinKind.ANDROID && it.key == app.pinKey }
                if (pin != null) homeAdapter.updateIcon(homeRowId(pin), bitmap)
            }
        }
    }

    private fun loadAndroidIcon(app: InstalledApp, onReady: (android.graphics.Bitmap) -> Unit) {
        val user = installedRepo.userForSerial(app.userSerial) ?: return
        iconIo.execute {
            val bitmap = icons.loadAndroidIcon(app.pinKey, app.packageName, app.activityName, user)
            mainHandler.post { onReady(bitmap) }
        }
    }

    private fun homeRowId(pin: PinItem): String = "${pin.kind.name}:${pin.key}"

    private fun persistPins() {
        store.savePins(pins)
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

    private fun openWebApp(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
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
                    getString(R.string.app_info) -> openAppInfo(pin.key)
                }
            }
            .show()
    }

    private fun showWebMenu(row: AppRow) {
        val app = allWebApps().firstOrNull { it.url == row.id } ?: return
        val pinned = pins.isPinned(PinKind.WEB, app.url)
        val labels = mutableListOf(
            getString(if (pinned) R.string.unpin_from_home else R.string.pin_to_home),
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
                if (allWebApps().any { it.url == url }) {
                    Toast.makeText(this, R.string.invalid_web_app, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                customApps = customApps + WebApp(name = name, url = url, custom = true)
                store.saveCustomWebApps(customApps)
                renderWebApps()
            }
            .show()
    }

    private fun deleteCustomWebApp(app: WebApp) {
        customApps = customApps.filterNot { it.url == app.url }
        store.saveCustomWebApps(customApps)
        pins.unpin(PinKind.WEB, app.url)
        persistPins()
        renderWebApps()
        renderHome()
    }

    private fun refreshHubApps(showSpinner: Boolean) {
        val hubUrl = settings.hubUrl
        if (hubUrl.isBlank()) {
            webSwipe.isRefreshing = false
            return
        }
        if (showSpinner) webSwipe.isRefreshing = true
        io.execute {
            val result = runCatching { WebAppsFetcher.fetch(hubUrl) }
            mainHandler.post {
                webSwipe.isRefreshing = false
                result.onSuccess { apps ->
                    hubApps = apps
                    store.saveHubApps(apps)
                    val urls = allWebApps().map { it.url }.toSet()
                    pins.pruneMissingWeb(urls)
                    persistPins()
                    renderWebApps()
                    renderHome()
                }.onFailure {
                    if (showSpinner) {
                        Toast.makeText(this, R.string.refresh_failed, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun hideKeyboard() {
        val imm = getSystemService(InputMethodManager::class.java)
        val token = currentFocus?.windowToken ?: appsSearch.windowToken
        imm.hideSoftInputFromWindow(token, 0)
        appsSearch.clearFocus()
        settingsHubUrl.clearFocus()
    }
}
