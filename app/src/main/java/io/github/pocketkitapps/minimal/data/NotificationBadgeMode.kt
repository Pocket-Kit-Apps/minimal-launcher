package io.github.pocketkitapps.minimal.data

enum class NotificationBadgeMode {
    OFF,
    DOT,
    COUNT,
    ;

    companion object {
        fun fromStorage(raw: String?): NotificationBadgeMode {
            return entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: OFF
        }
    }
}
