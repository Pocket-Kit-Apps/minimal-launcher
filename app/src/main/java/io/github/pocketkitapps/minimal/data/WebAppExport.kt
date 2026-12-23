package io.github.pocketkitapps.minimal.data

import java.util.Base64

object WebAppExport {
    data class Payload(
        val bytes: ByteArray,
        val mimeType: String,
    )

    fun decodeBase64(raw: String): ByteArray {
        val cleaned = raw.trim().substringAfter("base64,", raw.trim())
        return Base64.getDecoder().decode(cleaned)
    }

    fun decodeDataUrl(dataUrl: String): Payload? {
        val trimmed = dataUrl.trim()
        if (!trimmed.startsWith("data:", ignoreCase = true)) return null
        val comma = trimmed.indexOf(',')
        if (comma < 0) return null
        val header = trimmed.substring(5, comma)
        val data = trimmed.substring(comma + 1)
        val mime = header.substringBefore(';').ifBlank { "application/octet-stream" }
        val bytes = if (header.contains(";base64", ignoreCase = true)) {
            decodeBase64(data)
        } else {
            java.net.URLDecoder.decode(data, Charsets.UTF_8.name()).toByteArray(Charsets.UTF_8)
        }
        return Payload(bytes = bytes, mimeType = mime)
    }

    fun filenameFromDisposition(contentDisposition: String?, fallback: String): String {
        val raw = contentDisposition.orEmpty()
        val utf = Regex("filename\\*=UTF-8''([^;]+)", RegexOption.IGNORE_CASE).find(raw)?.groupValues?.get(1)
        val plain = Regex("filename=\"?([^\";]+)\"?", RegexOption.IGNORE_CASE).find(raw)?.groupValues?.get(1)
        val name = (utf ?: plain)?.trim()?.trim('"').orEmpty()
        return name.ifBlank { fallback }.ifBlank { "download" }
    }
}
