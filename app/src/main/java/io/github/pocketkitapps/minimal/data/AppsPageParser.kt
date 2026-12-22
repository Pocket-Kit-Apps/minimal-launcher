package io.github.pocketkitapps.minimal.data

import java.net.URI

/**
 * Parses web-app hub pages. Supports:
 * - `<a class="app" href="...">` lists
 * - card layouts such as `<div class="app"><a href="..."><b>Name</b><span>…</span></a>`
 * Source-code links are ignored.
 */
object AppsPageParser {
    const val POCKET_KIT_HUB = "https://pocket-kit-apps.github.io/"

    private val ANCHOR = Regex(
        """<a\b([^>]*)>(.*?)</a>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
    private val CARD = Regex(
        """<(div|article|li|section)\b([^>]*\bclass\s*=\s*(?:"[^"]*\bapp\b[^"]*"|'[^']*\bapp\b[^']*'|[^\s>]*\bapp\b[^\s>]*)[^>]*)>(.*?)</\1>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
    private val CLASS_ATTR = Regex(
        """\bclass\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))""",
        RegexOption.IGNORE_CASE,
    )
    private val HREF_ATTR = Regex(
        """\bhref\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))""",
        RegexOption.IGNORE_CASE,
    )
    private val BOLD = Regex(
        """<b\b[^>]*>(.*?)</b>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
    private val SPAN = Regex(
        """<span\b[^>]*>(.*?)</span>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
    private val TAGS = Regex("""<[^>]+>""")

    fun parse(html: String, pageUrl: String): List<WebApp> {
        if (html.isBlank() || pageUrl.isBlank()) return emptyList()
        val apps = mutableListOf<WebApp>()
        val seen = mutableSetOf<String>()

        for (match in ANCHOR.findAll(html)) {
            val attrs = match.groupValues[1]
            val body = match.groupValues[2]
            if (!hasAppClass(attrs)) continue
            addParsed(apps, seen, attrs, body, pageUrl)
        }

        for (match in CARD.findAll(html)) {
            val inner = match.groupValues[3]
            val link = firstAppAnchor(inner) ?: continue
            addParsed(apps, seen, link.first, link.second, pageUrl)
        }

        return apps
    }

    fun resolveUrl(href: String, pageUrl: String): String? {
        val trimmed = href.trim()
        if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("javascript:", ignoreCase = true)) {
            return null
        }
        return try {
            val base = URI(normalizePageUrl(pageUrl))
            val resolved = base.resolve(trimmed).normalize()
            val scheme = resolved.scheme?.lowercase()
            if (scheme != "http" && scheme != "https") return null
            resolved.toString()
        } catch (_: Exception) {
            null
        }
    }

    fun normalizeUserUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val candidate = when {
            "://" in trimmed -> trimmed
            trimmed.startsWith("/") -> return null
            else -> "https://$trimmed"
        }
        return resolveUrl(candidate, candidate)
    }

    fun normalizeHubUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val url = normalizeUserUrl(trimmed) ?: return null
        return try {
            val uri = URI(url)
            if (uri.path.isNullOrEmpty()) url.trimEnd('/') + "/" else url
        } catch (_: Exception) {
            url
        }
    }

    private fun addParsed(
        apps: MutableList<WebApp>,
        seen: MutableSet<String>,
        attrs: String,
        body: String,
        pageUrl: String,
    ) {
        val href = hrefOf(attrs) ?: return
        if (isSourceCodeLink(href, body)) return
        val url = resolveUrl(href, pageUrl) ?: return
        if (isSourceCodeUrl(url) && textOf(body).contains("source", ignoreCase = true)) return
        val name = textOf(BOLD.find(body)?.groupValues?.get(1) ?: body)
        if (name.isBlank() || name.equals("source code", ignoreCase = true)) return
        val description = textOf(SPAN.find(body)?.groupValues?.get(1).orEmpty())
        if (seen.add(url)) {
            apps += WebApp(name = name, url = url, description = description, custom = false)
        }
    }

    private fun firstAppAnchor(cardHtml: String): Pair<String, String>? {
        for (match in ANCHOR.findAll(cardHtml)) {
            val attrs = match.groupValues[1]
            val body = match.groupValues[2]
            val href = hrefOf(attrs) ?: continue
            if (isSourceCodeLink(href, body)) continue
            return attrs to body
        }
        return null
    }

    private fun isSourceCodeLink(href: String, body: String): Boolean {
        val text = textOf(body)
        if (text.equals("source code", ignoreCase = true) || text.equals("source", ignoreCase = true)) {
            return true
        }
        return isSourceCodeUrl(href) && text.contains("source", ignoreCase = true)
    }

    private fun isSourceCodeUrl(url: String): Boolean {
        val lower = url.lowercase()
        return "github.com/" in lower || lower.endsWith(".git")
    }

    private fun hasAppClass(attrs: String): Boolean {
        val classMatch = CLASS_ATTR.find(attrs) ?: return false
        val value = classMatch.groupValues.drop(1).firstOrNull { it.isNotEmpty() } ?: return false
        return value.split(Regex("\\s+")).any { it.equals("app", ignoreCase = true) }
    }

    private fun hrefOf(attrs: String): String? {
        val hrefMatch = HREF_ATTR.find(attrs) ?: return null
        return hrefMatch.groupValues.drop(1).firstOrNull { it.isNotEmpty() }?.let(::unescape)
    }

    private fun textOf(raw: String): String = unescape(TAGS.replace(raw, "")).trim()

    private fun unescape(value: String): String {
        return value
            .replace("&nbsp;", " ", ignoreCase = true)
            .replace("&amp;", "&", ignoreCase = true)
            .replace("&lt;", "<", ignoreCase = true)
            .replace("&gt;", ">", ignoreCase = true)
            .replace("&quot;", "\"", ignoreCase = true)
            .replace("&#39;", "'")
            .replace("&apos;", "'", ignoreCase = true)
            .replace(Regex("&#(\\d+);")) { match ->
                match.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: match.value
            }
    }

    private fun normalizePageUrl(pageUrl: String): String {
        val trimmed = pageUrl.trim()
        return if ("://" in trimmed) trimmed else "https://$trimmed"
    }
}
