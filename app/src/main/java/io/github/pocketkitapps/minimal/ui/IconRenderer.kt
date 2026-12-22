package io.github.pocketkitapps.minimal.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.os.UserHandle
import android.util.LruCache
import androidx.core.content.ContextCompat
import io.github.pocketkitapps.minimal.R
import kotlin.math.max
import kotlin.math.roundToInt

class IconRenderer(context: Context) {
    private val appContext = context.applicationContext
    private val launcherApps = appContext.getSystemService(LauncherApps::class.java)
    private val sizePx = (28f * appContext.resources.displayMetrics.density).roundToInt().coerceAtLeast(48)
    private val cache = LruCache<String, Bitmap>(128)
    private val webIcon: Bitmap by lazy { monochromeFromDrawable(ContextCompat.getDrawable(appContext, R.drawable.ic_web_app)!!) }

    fun webAppIcon(): Bitmap = webIcon

    fun cachedAndroidIcon(key: String): Bitmap? = cache.get(key)

    fun loadAndroidIcon(
        key: String,
        packageName: String,
        activityName: String,
        user: UserHandle,
    ): Bitmap {
        cache.get(key)?.let { return it }
        val drawable = resolveDrawable(packageName, activityName, user)
        val bitmap = if (drawable != null) {
            monochromeFromDrawable(drawable)
        } else {
            fallbackLetter(packageName)
        }
        cache.put(key, bitmap)
        return bitmap
    }

    fun evict(packageName: String) {
        val snapshot = cache.snapshot().keys.filter { it.startsWith("$packageName/") }
        snapshot.forEach { cache.remove(it) }
    }

    private fun resolveDrawable(packageName: String, activityName: String, user: UserHandle): Drawable? {
        return try {
            val list = launcherApps.getActivityList(packageName, user)
            val match = list.firstOrNull { it.componentName.className == activityName } ?: list.firstOrNull()
            match?.getIcon(appContext.resources.displayMetrics.densityDpi)
                ?: appContext.packageManager.getApplicationIcon(packageName)
        } catch (_: Exception) {
            try {
                appContext.packageManager.getActivityIcon(ComponentName(packageName, activityName))
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun monochromeFromDrawable(drawable: Drawable): Bitmap {
        val src = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(src)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        val pixels = IntArray(sizePx * sizePx)
        src.getPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        for (i in pixels.indices) {
            val color = pixels[i]
            val alpha = Color.alpha(color)
            if (alpha == 0) {
                pixels[i] = Color.TRANSPARENT
                continue
            }
            val r = Color.red(color)
            val g = Color.green(color)
            val b = Color.blue(color)
            val lum = (0.2126 * r + 0.7152 * g + 0.0722 * b)
            val outAlpha = (alpha * (0.35 + 0.65 * (lum / 255.0))).roundToInt().coerceIn(0, 255)
            val tone = (180 + 75 * (lum / 255.0)).roundToInt().coerceIn(0, 255)
            pixels[i] = Color.argb(outAlpha, tone, tone, tone)
        }
        src.setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        return src
    }

    private fun fallbackLetter(packageName: String): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = sizePx * 0.55f
        }
        val letter = packageName.substringAfterLast('.').firstOrNull()?.uppercaseChar()?.toString() ?: "•"
        val y = sizePx / 2f - (paint.descent() + paint.ascent()) / 2f
        canvas.drawText(letter, sizePx / 2f, y, paint)
        return bitmap
    }

    fun iconSizePx(): Int = max(sizePx, 1)
}
