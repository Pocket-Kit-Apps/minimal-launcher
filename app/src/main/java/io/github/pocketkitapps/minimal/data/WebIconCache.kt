package io.github.pocketkitapps.minimal.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import java.io.File
import java.io.FileOutputStream

class WebIconCache(context: Context) {
    private val dir = File(context.applicationContext.cacheDir, "web-app-icons").apply { mkdirs() }
    private val memory = LruCache<String, Bitmap>(64)

    fun get(pageUrl: String): Bitmap? {
        val key = WebIconDiscovery.cacheKey(pageUrl)
        memory.get(key)?.let { return it }
        val file = fileFor(key)
        if (!file.isFile) return null
        val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return null
        memory.put(key, bitmap)
        return bitmap
    }

    fun put(pageUrl: String, bitmap: Bitmap) {
        val key = WebIconDiscovery.cacheKey(pageUrl)
        memory.put(key, bitmap)
        val file = fileFor(key)
        try {
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        } catch (_: Exception) {
            file.delete()
        }
    }

    fun remove(pageUrl: String) {
        val key = WebIconDiscovery.cacheKey(pageUrl)
        memory.remove(key)
        fileFor(key).delete()
    }

    private fun fileFor(key: String): File = File(dir, "$key.png")
}
