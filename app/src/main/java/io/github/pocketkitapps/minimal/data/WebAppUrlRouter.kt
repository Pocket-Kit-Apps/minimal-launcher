package io.github.pocketkitapps.minimal.data

import java.net.URI

/**
 * Decides whether a WebView navigation stays inside the web app or opens
 * in the system browser. Pure logic used by WebAppActivity and unit tests.
 */
object WebAppUrlRouter {
    enum class Destination {
        WEBVIEW,
        EXTERNAL,
    }

    fun route(appUrl: String, targetUrl: String): Destination {
        val target = targetUrl.trim()
        if (target.isEmpty()) return Destination.WEBVIEW
        val lower = target.lowercase()
        if (lower.startsWith("about:") || lower.startsWith("blob:") || lower.startsWith("data:") ||
            lower.startsWith("javascript:")
        ) {
            return Destination.WEBVIEW
        }
        if (isExternalScheme(lower) || isApkUrl(target)) return Destination.EXTERNAL

        val app = parseHttpUri(appUrl) ?: return Destination.EXTERNAL
        val dest = parseHttpUri(target) ?: return Destination.EXTERNAL
        if (!sameOrigin(app, dest)) return Destination.EXTERNAL
        if (!withinAppPath(app, dest)) return Destination.EXTERNAL
        return Destination.WEBVIEW
    }

    fun shouldOpenExternally(appUrl: String, targetUrl: String): Boolean =
        route(appUrl, targetUrl) == Destination.EXTERNAL

    private fun isExternalScheme(lower: String): Boolean {
        return lower.startsWith("mailto:") ||
            lower.startsWith("tel:") ||
            lower.startsWith("sms:") ||
            lower.startsWith("smsto:") ||
            lower.startsWith("intent:") ||
            lower.startsWith("market:") ||
            lower.startsWith("geo:")
    }

    private fun isApkUrl(url: String): Boolean {
        val path = url.substringBefore('#').substringBefore('?').lowercase()
        return path.endsWith(".apk")
    }

    private fun parseHttpUri(raw: String): URI? {
        return try {
            val uri = URI(raw.trim())
            val scheme = uri.scheme?.lowercase() ?: return null
            if (scheme != "http" && scheme != "https") return null
            if (uri.host.isNullOrBlank()) return null
            uri
        } catch (_: Exception) {
            null
        }
    }

    private fun sameOrigin(app: URI, dest: URI): Boolean {
        val appScheme = app.scheme.lowercase()
        val destScheme = dest.scheme.lowercase()
        if (appScheme != destScheme) return false
        val appHost = app.host.lowercase()
        val destHost = dest.host.lowercase()
        if (appHost != destHost) return false
        return effectivePort(app) == effectivePort(dest)
    }

    private fun effectivePort(uri: URI): Int {
        if (uri.port != -1) return uri.port
        return if (uri.scheme.equals("https", ignoreCase = true)) 443 else 80
    }

    private fun withinAppPath(app: URI, dest: URI): Boolean {
        val appPath = normalizedPath(app.path)
        if (appPath == "/") return true
        val destPath = normalizedPath(dest.path)
        return destPath == appPath || destPath.startsWith("$appPath/")
    }

    private fun normalizedPath(path: String?): String {
        val value = path.orEmpty().ifBlank { "/" }
        return if (value.length > 1) value.trimEnd('/') else value
    }
}
