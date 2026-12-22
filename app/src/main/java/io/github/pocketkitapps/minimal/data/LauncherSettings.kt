package io.github.pocketkitapps.minimal.data

data class LauncherSettings(
    val showWebAppsTab: Boolean = true,
    val hubUrl: String = "",
)

/**
 * Pure settings encode/decode used by persistence and unit tests.
 */
object SettingsCodec {
    const val KEY_SHOW_WEB_APPS = "showWebAppsTab"
    const val KEY_HUB_URL = "hubUrl"

    fun encode(settings: LauncherSettings): String {
        return buildString {
            append(KEY_SHOW_WEB_APPS).append('=').append(settings.showWebAppsTab).append('\n')
            append(KEY_HUB_URL).append('=').append(settings.hubUrl.trim()).append('\n')
        }
    }

    fun decode(raw: String?): LauncherSettings {
        if (raw.isNullOrBlank()) return LauncherSettings()
        var showWebAppsTab = true
        var hubUrl = ""
        for (line in raw.lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue
            val split = trimmed.split('=', limit = 2)
            if (split.size != 2) continue
            when (split[0].trim()) {
                KEY_SHOW_WEB_APPS -> showWebAppsTab = split[1].trim().equals("true", ignoreCase = true)
                KEY_HUB_URL -> hubUrl = split[1].trim()
            }
        }
        return LauncherSettings(showWebAppsTab = showWebAppsTab, hubUrl = hubUrl)
    }

    fun withShowWebAppsTab(settings: LauncherSettings, show: Boolean): LauncherSettings =
        settings.copy(showWebAppsTab = show)

    fun withHubUrl(settings: LauncherSettings, hubUrl: String): LauncherSettings =
        settings.copy(hubUrl = hubUrl.trim())
}
