package io.github.pocketkitapps.minimal.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class LauncherStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun loadPins(): PinLogic {
        val logic = PinLogic()
        val raw = prefs.getString(KEY_PINS, null) ?: return logic
        logic.replaceAll(parsePins(raw))
        return logic
    }

    fun savePins(logic: PinLogic) {
        val array = JSONArray()
        for (item in logic.snapshot()) {
            array.put(
                JSONObject()
                    .put("kind", item.kind.name)
                    .put("key", item.key)
                    .put("label", item.label),
            )
        }
        prefs.edit().putString(KEY_PINS, array.toString()).apply()
    }

    fun loadSettings(): LauncherSettings = SettingsCodec.decode(prefs.getString(KEY_SETTINGS, null))

    fun saveSettings(settings: LauncherSettings) {
        prefs.edit().putString(KEY_SETTINGS, SettingsCodec.encode(settings)).apply()
    }

    fun loadCachedHubApps(): List<WebApp> {
        val raw = prefs.getString(KEY_HUB_CACHE, null) ?: return emptyList()
        return parseWebApps(raw, custom = false)
    }

    fun saveHubApps(apps: List<WebApp>) {
        prefs.edit().putString(KEY_HUB_CACHE, webAppsToJson(apps)).apply()
    }

    fun clearHubApps() {
        prefs.edit().remove(KEY_HUB_CACHE).apply()
    }

    fun loadCustomWebApps(): List<WebApp> {
        val raw = prefs.getString(KEY_CUSTOM, null) ?: return emptyList()
        return parseWebApps(raw, custom = true)
    }

    fun saveCustomWebApps(apps: List<WebApp>) {
        prefs.edit().putString(KEY_CUSTOM, webAppsToJson(apps.map { it.copy(custom = true) })).apply()
    }

    fun loadHiddenWebAppUrls(): Set<String> = HiddenWebApps.decode(prefs.getString(KEY_HIDDEN, null))

    fun saveHiddenWebAppUrls(urls: Set<String>) {
        prefs.edit().putString(KEY_HIDDEN, HiddenWebApps.encode(urls)).apply()
    }

    fun loadPomodoro(): PomodoroState = HomeTileStoreCodec.decodePomodoro(prefs.getString(KEY_POMODORO, null))

    fun savePomodoro(state: PomodoroState) {
        prefs.edit().putString(KEY_POMODORO, HomeTileStoreCodec.encodePomodoro(state)).apply()
    }

    fun loadQuickTimer(): Pair<Int, CountdownTimer> =
        HomeTileStoreCodec.decodeQuickTimer(prefs.getString(KEY_QUICK_TIMER, null))

    fun saveQuickTimer(minutes: Int, timer: CountdownTimer) {
        prefs.edit().putString(KEY_QUICK_TIMER, HomeTileStoreCodec.encodeQuickTimer(minutes, timer)).apply()
    }

    fun loadTodayTasks(): List<TodayTask> = TodayTasks.decode(prefs.getString(KEY_TODAY_TASKS, null))

    fun saveTodayTasks(tasks: List<TodayTask>) {
        prefs.edit().putString(KEY_TODAY_TASKS, TodayTasks.encode(tasks)).apply()
    }

    fun loadScratchpad(): String = Scratchpad.normalize(prefs.getString(KEY_SCRATCHPAD, null))

    fun saveScratchpad(text: String) {
        prefs.edit().putString(KEY_SCRATCHPAD, Scratchpad.normalize(text)).apply()
    }

    private fun parsePins(raw: String): List<PinItem> {
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val kind = runCatching { PinKind.valueOf(obj.optString("kind")) }.getOrNull() ?: continue
                    val key = obj.optString("key")
                    val label = obj.optString("label")
                    if (key.isNotBlank()) add(PinItem(kind, key, label))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseWebApps(raw: String, custom: Boolean): List<WebApp> {
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val name = obj.optString("name")
                    val url = obj.optString("url")
                    if (name.isBlank() || url.isBlank()) continue
                    add(
                        WebApp(
                            name = name,
                            url = url,
                            description = obj.optString("description"),
                            custom = custom,
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun webAppsToJson(apps: List<WebApp>): String {
        val array = JSONArray()
        for (app in apps) {
            array.put(
                JSONObject()
                    .put("name", app.name)
                    .put("url", app.url)
                    .put("description", app.description)
                    .put("custom", app.custom),
            )
        }
        return array.toString()
    }

    companion object {
        private const val PREFS = "minimal_launcher"
        private const val KEY_PINS = "pins"
        private const val KEY_HUB_CACHE = "hub_apps"
        private const val KEY_CUSTOM = "custom_web_apps"
        private const val KEY_HIDDEN = "hidden_web_apps"
        private const val KEY_SETTINGS = "settings"
        private const val KEY_POMODORO = "pomodoro"
        private const val KEY_QUICK_TIMER = "quick_timer"
        private const val KEY_TODAY_TASKS = "today_tasks"
        private const val KEY_SCRATCHPAD = "scratchpad"
    }
}
