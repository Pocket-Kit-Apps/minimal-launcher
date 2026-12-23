package io.github.pocketkitapps.minimal.data

object WebAppBackup {
    fun backupUrl(hubUrl: String): String? {
        val trimmed = hubUrl.trim()
        if (trimmed.isEmpty()) return null
        val withoutFragment = trimmed.substringBefore('#')
        if (withoutFragment.isBlank()) return null
        return "$withoutFragment#backup"
    }
}
