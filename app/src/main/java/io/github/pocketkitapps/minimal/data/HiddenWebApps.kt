package io.github.pocketkitapps.minimal.data

import java.net.URI

data class HiddenWebAppItem(
    val url: String,
    val title: String,
)

/**
 * Local hide/unhide set for web apps. URLs are stored normalized so a hub
 * refresh cannot bring a hidden app back under a slightly different form.
 */
object HiddenWebApps {
    fun normalizeUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val resolved = AppsPageParser.normalizeUserUrl(trimmed) ?: trimmed
        return try {
            val uri = URI(resolved)
            val scheme = uri.scheme?.lowercase() ?: return resolved
            val host = uri.host?.lowercase()
            val path = uri.path.orEmpty().let { value ->
                if (value.length > 1) value.trimEnd('/') else value
            }
            URI(scheme, uri.userInfo, host, uri.port, path, uri.query, uri.fragment).toString()
        } catch (_: Exception) {
            resolved
        }
    }

    fun hide(hidden: Set<String>, url: String): Set<String> {
        val normalized = normalizeUrl(url) ?: return hidden
        return hidden + normalized
    }

    fun unhide(hidden: Set<String>, url: String): Set<String> {
        val normalized = normalizeUrl(url) ?: return hidden
        return hidden - normalized
    }

    fun restoreAll(): Set<String> = emptySet()

    fun isHidden(hidden: Set<String>, url: String): Boolean {
        val normalized = normalizeUrl(url) ?: return false
        return normalized in hidden
    }

    fun visibleApps(apps: List<WebApp>, hidden: Set<String>): List<WebApp> {
        if (hidden.isEmpty()) return apps
        return apps.filterNot { isHidden(hidden, it.url) }
    }

    fun hiddenItems(hidden: Set<String>, knownApps: List<WebApp>): List<HiddenWebAppItem> {
        if (hidden.isEmpty()) return emptyList()
        val byNormalized = knownApps.associateBy { normalizeUrl(it.url) ?: it.url }
        return hidden.sorted().map { url ->
            val app = byNormalized[url]
            HiddenWebAppItem(url = url, title = app?.name?.ifBlank { url } ?: url)
        }
    }

    fun encode(hidden: Set<String>): String {
        return hidden.mapNotNull(::normalizeUrl).distinct().sorted().joinToString("\n")
    }

    fun decode(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.lineSequence()
            .mapNotNull(::normalizeUrl)
            .toSet()
    }
}
