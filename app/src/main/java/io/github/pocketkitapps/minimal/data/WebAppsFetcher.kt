package io.github.pocketkitapps.minimal.data

import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

object WebAppsFetcher {
    fun fetch(pageUrl: String): List<WebApp> {
        val connection = (URL(pageUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 12_000
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("Accept", "text/html,application/xhtml+xml")
            setRequestProperty("User-Agent", "MinimalLauncher/1.2.1")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            val html = BufferedReader(InputStreamReader(connection.inputStream, StandardCharsets.UTF_8)).use { reader ->
                reader.readText()
            }
            val parsed = AppsPageParser.parse(html, pageUrl)
            if (parsed.isEmpty()) {
                throw IllegalStateException("No apps found on page")
            }
            return parsed
        } finally {
            connection.disconnect()
        }
    }
}
