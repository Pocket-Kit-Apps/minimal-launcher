package io.github.pocketkitapps.minimal.data

data class LauncherSettings(
    val showWebAppsTab: Boolean = true,
    val hubUrl: String = "",
    val hideStatusBar: Boolean = false,
    val showHeader: Boolean = true,
    val showHeaderBattery: Boolean = true,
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

    fun encode(settings: LauncherSettings): String {
        return buildString {
            append(KEY_SHOW_WEB_APPS).append('=').append(settings.showWebAppsTab).append('\n')
            append(KEY_HUB_URL).append('=').append(settings.hubUrl.trim()).append('\n')
            append(KEY_HIDE_STATUS_BAR).append('=').append(settings.hideStatusBar).append('\n')
            append(KEY_SHOW_HEADER).append('=').append(settings.showHeader).append('\n')
            append(KEY_SHOW_HEADER_BATTERY).append('=').append(settings.showHeaderBattery).append('\n')
        }
    }

    fun decode(raw: String?): LauncherSettings {
        if (raw.isNullOrBlank()) return LauncherSettings()
        var showWebAppsTab = true
        var hubUrl = ""
        var hideStatusBar = false
        var showHeader = true
        var showHeaderBattery = true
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
            }
        }
        return LauncherSettings(
            showWebAppsTab = showWebAppsTab,
            hubUrl = hubUrl,
            hideStatusBar = hideStatusBar,
            showHeader = showHeader,
            showHeaderBattery = showHeaderBattery,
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
}
