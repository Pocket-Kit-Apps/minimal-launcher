package io.github.pocketkitapps.minimal.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import com.caverock.androidsvg.SVG
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

object WebIconFetcher {
    const val CONNECT_TIMEOUT_MS = 6_000
    const val READ_TIMEOUT_MS = 6_000
    const val MAX_BYTES = 1_048_576
    private const val DECODE_SIZE = 192

    fun fetchIcon(pageUrl: String): Bitmap? {
        val html = getText(pageUrl).orEmpty()
        val parsed = WebIconDiscovery.parseHtml(html, pageUrl)
        val manifestJson = parsed.manifestUrl?.let { getText(it) }.orEmpty()
        val candidates = WebIconDiscovery.orderedCandidates(
            pageUrl = pageUrl,
            html = html,
            manifestJson = manifestJson,
            manifestUrl = parsed.manifestUrl,
        )
        for (url in candidates) {
            val bitmap = downloadAndDecode(url) ?: continue
            return bitmap
        }
        return null
    }

    private fun downloadAndDecode(url: String): Bitmap? {
        val payload = getBytes(url) ?: return null
        if (payload.bytes.isEmpty()) return null
        if (looksLikeHtml(payload)) return null
        return if (looksLikeSvg(url, payload)) {
            decodeSvg(payload.bytes)
        } else {
            decodeRaster(payload.bytes) ?: decodeSvg(payload.bytes)
        }
    }

    private fun decodeRaster(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val sample = sampleSize(bounds.outWidth, bounds.outHeight, DECODE_SIZE)
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun decodeSvg(bytes: ByteArray): Bitmap? {
        return try {
            val svg = SVG.getFromString(String(bytes, StandardCharsets.UTF_8))
            val bitmap = Bitmap.createBitmap(DECODE_SIZE, DECODE_SIZE, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            svg.setDocumentWidth(DECODE_SIZE.toFloat())
            svg.setDocumentHeight(DECODE_SIZE.toFloat())
            svg.renderToCanvas(canvas)
            bitmap
        } catch (_: Exception) {
            null
        }
    }

    private fun getText(url: String): String? {
        val payload = getBytes(url) ?: return null
        if (payload.bytes.isEmpty()) return null
        return String(payload.bytes, StandardCharsets.UTF_8)
    }

    private fun getBytes(url: String): Payload? {
        val connection = try {
            (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty("Accept", "*/*")
                setRequestProperty("User-Agent", "MinimalLauncher/1.3.0")
            }
        } catch (_: Exception) {
            return null
        }
        return try {
            val code = connection.responseCode
            if (code !in 200..299) return null
            val declared = connection.contentLength
            if (declared > MAX_BYTES) return null
            val type = connection.contentType.orEmpty()
            val bytes = connection.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8_192)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read < 0) break
                    total += read
                    if (total > MAX_BYTES) return null
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
            Payload(bytes, type)
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    private fun looksLikeSvg(url: String, payload: Payload): Boolean {
        if (payload.contentType.contains("svg", ignoreCase = true)) return true
        if (url.substringBefore('?').endsWith(".svg", ignoreCase = true)) return true
        val head = String(payload.bytes, 0, minOf(payload.bytes.size, 256), StandardCharsets.UTF_8).trimStart()
        return head.startsWith("<svg", ignoreCase = true) ||
            (head.startsWith("<?xml", ignoreCase = true) && head.contains("<svg", ignoreCase = true))
    }

    private fun looksLikeHtml(payload: Payload): Boolean {
        if (payload.contentType.contains("text/html", ignoreCase = true)) return true
        val head = String(payload.bytes, 0, minOf(payload.bytes.size, 64), StandardCharsets.UTF_8).trimStart()
        return head.startsWith("<!doctype html", ignoreCase = true) || head.startsWith("<html", ignoreCase = true)
    }

    private fun sampleSize(width: Int, height: Int, target: Int): Int {
        var sample = 1
        var w = width
        var h = height
        while (w / 2 >= target && h / 2 >= target) {
            w /= 2
            h /= 2
            sample *= 2
        }
        return sample
    }

    private data class Payload(val bytes: ByteArray, val contentType: String)
}
