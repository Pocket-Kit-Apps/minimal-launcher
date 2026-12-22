package io.github.pocketkitapps.minimal.data

import java.net.URI
import java.security.MessageDigest

/**
 * Discovers web-app icon URLs from HTML, a web manifest, and well-known fallback paths.
 * Pure logic so it can be unit tested without Android.
 */
object WebIconDiscovery {
    private val LINK = Regex(
        """<link\b([^>]*)/?>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
    private val ATTR = { name: String ->
        Regex(
            """\b$name\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))""",
            RegexOption.IGNORE_CASE,
        )
    }
    private val REL_ATTR = ATTR("rel")
    private val HREF_ATTR = ATTR("href")
    private val TYPE_ATTR = ATTR("type")
    private val SIZES_ATTR = ATTR("sizes")

    private val RASTER_FALLBACKS = listOf(
        "apple-touch-icon.png",
        "icon.png",
        "icon-192.png",
        "favicon.png",
        "favicon.ico",
    )
    private val SVG_FALLBACKS = listOf("favicon.svg")

    data class HtmlIcons(
        val appleTouch: List<IconRef> = emptyList(),
        val icons: List<IconRef> = emptyList(),
        val manifestUrl: String? = null,
    )

    data class IconRef(
        val url: String,
        val type: String = "",
        val sizes: String = "",
        val purpose: String = "",
    )

    fun cacheKey(pageUrl: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(pageUrl.trim().toByteArray())
        return digest.joinToString("") { byte -> "%02x".format(byte) }
    }

    fun resolveUrl(href: String, baseUrl: String): String? {
        val trimmed = href.trim()
        if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("javascript:", ignoreCase = true) ||
            trimmed.startsWith("data:", ignoreCase = true)
        ) {
            return null
        }
        return try {
            val resolved = URI(normalizeBase(baseUrl)).resolve(trimmed).normalize()
            val scheme = resolved.scheme?.lowercase()
            if (scheme != "http" && scheme != "https") return null
            resolved.toString()
        } catch (_: Exception) {
            null
        }
    }

    fun parseHtml(html: String, pageUrl: String): HtmlIcons {
        if (html.isBlank()) return HtmlIcons()
        val apple = mutableListOf<IconRef>()
        val icons = mutableListOf<IconRef>()
        var manifest: String? = null
        for (match in LINK.findAll(html)) {
            val attrs = match.groupValues[1]
            val rel = attr(attrs, REL_ATTR)?.lowercase().orEmpty()
            val href = attr(attrs, HREF_ATTR) ?: continue
            val url = resolveUrl(href, pageUrl) ?: continue
            val type = attr(attrs, TYPE_ATTR).orEmpty()
            val sizes = attr(attrs, SIZES_ATTR).orEmpty()
            val tokens = rel.split(Regex("\\s+")).filter { it.isNotBlank() }.toSet()
            when {
                "manifest" in tokens && manifest == null -> manifest = url
                "apple-touch-icon" in tokens || "apple-touch-icon-precomposed" in tokens ->
                    apple += IconRef(url, type, sizes)
                "icon" in tokens || ("shortcut" in tokens && "icon" in tokens) ->
                    icons += IconRef(url, type, sizes)
            }
        }
        return HtmlIcons(
            appleTouch = apple.sortedBy { sizeDistance(parseSize(it.sizes)) },
            icons = icons.sortedBy { sizeDistance(parseSize(it.sizes)) },
            manifestUrl = manifest,
        )
    }

    fun parseManifest(json: String, manifestUrl: String): List<IconRef> {
        if (json.isBlank()) return emptyList()
        val iconsBlock = Regex(
            """"icons"\s*:\s*\[(.*?)]""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
        ).find(json)?.groupValues?.get(1) ?: return emptyList()
        val objects = Regex("""\{(.*?)\}""", RegexOption.DOT_MATCHES_ALL).findAll(iconsBlock)
        val refs = mutableListOf<IconRef>()
        for (obj in objects) {
            val body = obj.groupValues[1]
            val src = jsonString(body, "src") ?: continue
            val url = resolveUrl(src, manifestUrl) ?: continue
            refs += IconRef(
                url = url,
                type = jsonString(body, "type").orEmpty(),
                sizes = jsonString(body, "sizes").orEmpty(),
                purpose = jsonString(body, "purpose").orEmpty(),
            )
        }
        return refs.sortedWith(
            compareBy<IconRef> { if (isRaster(it)) 0 else 1 }
                .thenBy { sizeDistance(parseSize(it.sizes)) }
                .thenBy { if (it.purpose.contains("maskable", ignoreCase = true)) 1 else 0 },
        )
    }

    fun fallbackUrls(pageUrl: String): List<String> {
        val directory = directoryOf(pageUrl)
        val origin = originOf(pageUrl)
        val urls = mutableListOf<String>()
        for (name in RASTER_FALLBACKS) {
            resolveUrl(name, directory)?.let(urls::add)
            if (origin != null) resolveUrl(name, origin)?.let(urls::add)
        }
        for (name in SVG_FALLBACKS) {
            resolveUrl(name, directory)?.let(urls::add)
            if (origin != null) resolveUrl(name, origin)?.let(urls::add)
        }
        return urls.distinct()
    }

    fun orderedCandidates(
        pageUrl: String,
        html: String = "",
        manifestJson: String = "",
        manifestUrl: String? = null,
    ): List<String> {
        val parsed = parseHtml(html, pageUrl)
        val manifestBase = manifestUrl ?: parsed.manifestUrl
        val manifestIcons = if (!manifestJson.isBlank() && !manifestBase.isNullOrBlank()) {
            parseManifest(manifestJson, manifestBase)
        } else {
            emptyList()
        }
        val raster = mutableListOf<String>()
        val svg = mutableListOf<String>()
        fun add(ref: IconRef) {
            if (isSvg(ref)) svg += ref.url else raster += ref.url
        }
        parsed.appleTouch.forEach(::add)
        manifestIcons.forEach(::add)
        parsed.icons.forEach(::add)
        for (url in fallbackUrls(pageUrl)) {
            if (isSvgUrl(url)) svg += url else raster += url
        }
        return (raster + svg).distinct()
    }

    fun directoryOf(pageUrl: String): String {
        return try {
            val uri = URI(normalizeBase(pageUrl))
            val path = uri.path.orEmpty().ifEmpty { "/" }
            val dirPath = when {
                path.endsWith("/") -> path
                path.substringAfterLast('/').contains('.') -> path.substringBeforeLast('/') + "/"
                else -> "$path/"
            }
            URI(uri.scheme, uri.authority, dirPath, null, null).toString()
        } catch (_: Exception) {
            pageUrl
        }
    }

    fun originOf(pageUrl: String): String? {
        return try {
            val uri = URI(normalizeBase(pageUrl))
            URI(uri.scheme, uri.authority, "/", null, null).toString()
        } catch (_: Exception) {
            null
        }
    }

    fun isSvg(ref: IconRef): Boolean =
        ref.type.contains("svg", ignoreCase = true) || isSvgUrl(ref.url)

    fun isRaster(ref: IconRef): Boolean {
        if (isSvg(ref)) return false
        val type = ref.type.lowercase()
        if (type.contains("png") || type.contains("webp") || type.contains("ico") ||
            type.contains("jpeg") || type.contains("jpg")
        ) {
            return true
        }
        val path = ref.url.substringBefore('?').lowercase()
        return path.endsWith(".png") || path.endsWith(".webp") || path.endsWith(".ico") ||
            path.endsWith(".jpg") || path.endsWith(".jpeg") || type.isBlank()
    }

    private fun isSvgUrl(url: String): Boolean =
        url.substringBefore('?').lowercase().endsWith(".svg")

    private fun parseSize(sizes: String): Int {
        val match = Regex("""(\d+)\s*[xX×]\s*(\d+)""").find(sizes) ?: return 0
        return maxOf(match.groupValues[1].toInt(), match.groupValues[2].toInt())
    }

    private fun sizeDistance(size: Int): Int {
        if (size <= 0) return 1_000
        if (size in 128..192) return 0
        return minOf(kotlin.math.abs(size - 128), kotlin.math.abs(size - 192))
    }

    private fun attr(attrs: String, regex: Regex): String? {
        val match = regex.find(attrs) ?: return null
        return match.groupValues.drop(1).firstOrNull { it.isNotEmpty() }
    }

    private fun jsonString(body: String, key: String): String? {
        val match = Regex(""""$key"\s*:\s*"([^"]*)"""").find(body) ?: return null
        return match.groupValues[1]
    }

    private fun normalizeBase(baseUrl: String): String {
        val trimmed = baseUrl.trim()
        return if ("://" in trimmed) trimmed else "https://$trimmed"
    }
}
