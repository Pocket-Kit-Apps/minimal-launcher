package io.github.pocketkitapps.minimal.data

data class LauncherSettings(
    val showWebAppsTab: Boolean = true,
    val hubUrl: String = "",
    val hideStatusBar: Boolean = false,
    val showHeader: Boolean = true,
    val showHeaderBattery: Boolean = true,
    val notificationBadgeMode: NotificationBadgeMode = NotificationBadgeMode.OFF,
    val openWebAppsInWebView: Boolean = true,
    val homeTiles: List<HomeTileId> = HomeTileId.defaultOrder,
    val allowLandscape: Boolean = true,
    val keepScreenOnWhileChargingLandscape: Boolean = false,
)

/**
 * Pure settings encode/decode used by persistence and unit tests.
 */
object SettingsCodec {
    const val KEY_SHOW_WEB_APPS = "showWebAppsTab"
    const val KEY_HUB_URL = "hubUrl"
    const val KEY_HIDE_STATUS_BAR = "hideStatusBar"
    const val KEY_SHOW_HEADER = "showHeader"
    const val KEY_SHOW_HEADER_BATTERY = "showHeaderBattery"
    const val KEY_NOTIFICATION_BADGE_MODE = "notificationBadgeMode"
    const val KEY_OPEN_WEB_APPS_IN_WEBVIEW = "openWebAppsInWebView"
    const val KEY_HOME_TILES = "homeTiles"
    const val KEY_ALLOW_LANDSCAPE = "allowLandscape"
    const val KEY_KEEP_SCREEN_ON_CHARGING_LANDSCAPE = "keepScreenOnWhileChargingLandscape"

    fun encode(settings: LauncherSettings): String {
        return buildString {
            append(KEY_SHOW_WEB_APPS).append('=').append(settings.showWebAppsTab).append('\n')
            append(KEY_HUB_URL).append('=').append(settings.hubUrl.trim()).append('\n')
            append(KEY_HIDE_STATUS_BAR).append('=').append(settings.hideStatusBar).append('\n')
            append(KEY_SHOW_HEADER).append('=').append(settings.showHeader).append('\n')
            append(KEY_SHOW_HEADER_BATTERY).append('=').append(settings.showHeaderBattery).append('\n')
            append(KEY_NOTIFICATION_BADGE_MODE).append('=').append(settings.notificationBadgeMode.name).append('\n')
            append(KEY_OPEN_WEB_APPS_IN_WEBVIEW).append('=').append(settings.openWebAppsInWebView).append('\n')
            append(KEY_HOME_TILES).append('=').append(HomeTileLogic.encode(settings.homeTiles)).append('\n')
            append(KEY_ALLOW_LANDSCAPE).append('=').append(settings.allowLandscape).append('\n')
            append(KEY_KEEP_SCREEN_ON_CHARGING_LANDSCAPE).append('=').append(settings.keepScreenOnWhileChargingLandscape).append('\n')
        }
    }

    fun decode(raw: String?): LauncherSettings {
        if (raw.isNullOrBlank()) return LauncherSettings()
        var showWebAppsTab = true
        var hubUrl = ""
        var hideStatusBar = false
        var showHeader = true
        var showHeaderBattery = true
        var notificationBadgeMode = NotificationBadgeMode.OFF
        var openWebAppsInWebView = true
        var homeTiles = HomeTileId.defaultOrder
        var allowLandscape = true
        var keepScreenOnWhileChargingLandscape = false
        for (line in raw.lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue
            val split = trimmed.split('=', limit = 2)
            if (split.size != 2) continue
            val value = split[1].trim()
            when (split[0].trim()) {
                KEY_SHOW_WEB_APPS -> showWebAppsTab = value.equals("true", ignoreCase = true)
                KEY_HUB_URL -> hubUrl = value
                KEY_HIDE_STATUS_BAR -> hideStatusBar = value.equals("true", ignoreCase = true)
                KEY_SHOW_HEADER -> showHeader = value.equals("true", ignoreCase = true)
                KEY_SHOW_HEADER_BATTERY -> showHeaderBattery = value.equals("true", ignoreCase = true)
                KEY_NOTIFICATION_BADGE_MODE -> notificationBadgeMode = NotificationBadgeMode.fromStorage(value)
                KEY_OPEN_WEB_APPS_IN_WEBVIEW -> openWebAppsInWebView = value.equals("true", ignoreCase = true)
                KEY_HOME_TILES -> homeTiles = HomeTileLogic.decode(value)
                KEY_ALLOW_LANDSCAPE -> allowLandscape = value.equals("true", ignoreCase = true)
                KEY_KEEP_SCREEN_ON_CHARGING_LANDSCAPE ->
                    keepScreenOnWhileChargingLandscape = value.equals("true", ignoreCase = true)
            }
        }
        return LauncherSettings(
            showWebAppsTab = showWebAppsTab,
            hubUrl = hubUrl,
            hideStatusBar = hideStatusBar,
            showHeader = showHeader,
            showHeaderBattery = showHeaderBattery,
            notificationBadgeMode = notificationBadgeMode,
            openWebAppsInWebView = openWebAppsInWebView,
            homeTiles = homeTiles,
            allowLandscape = allowLandscape,
            keepScreenOnWhileChargingLandscape = keepScreenOnWhileChargingLandscape,
        )
    }

    fun withShowWebAppsTab(settings: LauncherSettings, show: Boolean): LauncherSettings =
        settings.copy(showWebAppsTab = show)

    fun withHubUrl(settings: LauncherSettings, hubUrl: String): LauncherSettings =
        settings.copy(hubUrl = hubUrl.trim())

    fun withHideStatusBar(settings: LauncherSettings, hide: Boolean): LauncherSettings =
        settings.copy(hideStatusBar = hide)

    fun withShowHeader(settings: LauncherSettings, show: Boolean): LauncherSettings =
        settings.copy(showHeader = show)

    fun withShowHeaderBattery(settings: LauncherSettings, show: Boolean): LauncherSettings =
        settings.copy(showHeaderBattery = show)

    fun withNotificationBadgeMode(
        settings: LauncherSettings,
        mode: NotificationBadgeMode,
    ): LauncherSettings = settings.copy(notificationBadgeMode = mode)

    fun withOpenWebAppsInWebView(settings: LauncherSettings, openInWebView: Boolean): LauncherSettings =
        settings.copy(openWebAppsInWebView = openInWebView)

    fun withHomeTiles(settings: LauncherSettings, homeTiles: List<HomeTileId>): LauncherSettings =
        settings.copy(homeTiles = HomeTileLogic.normalize(homeTiles))

    fun withAllowLandscape(settings: LauncherSettings, allow: Boolean): LauncherSettings =
        settings.copy(allowLandscape = allow)

    fun withKeepScreenOnWhileChargingLandscape(settings: LauncherSettings, keep: Boolean): LauncherSettings =
        settings.copy(keepScreenOnWhileChargingLandscape = keep)
}
