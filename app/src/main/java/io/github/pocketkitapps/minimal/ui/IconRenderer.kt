package io.github.pocketkitapps.minimal.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.os.UserHandle
import android.util.LruCache
import kotlin.math.max
import kotlin.math.roundToInt

class IconRenderer(context: Context) {
    private val appContext = context.applicationContext
    private val launcherApps = appContext.getSystemService(LauncherApps::class.java)
    private val sizePx = (28f * appContext.resources.displayMetrics.density).roundToInt().coerceAtLeast(48)
    private val cache = LruCache<String, Bitmap>(128)
    private val monograms = LruCache<String, Bitmap>(64)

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
            monogram(packageName.substringAfterLast('.'))
        }
        cache.put(key, bitmap)
        return bitmap
    }

    fun monochromeWebIcon(source: Bitmap): Bitmap = monochromeFromBitmap(scaleToIcon(source))

    fun monogram(name: String): Bitmap {
        val letter = name.trim().firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "•"
        monograms.get(letter)?.let { return it }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#888888")
            style = Paint.Style.STROKE
            strokeWidth = (sizePx * 0.06f).coerceAtLeast(1.5f)
        }
        val inset = stroke.strokeWidth
        val rect = RectF(inset, inset, sizePx - inset, sizePx - inset)
        val radius = sizePx * 0.22f
        canvas.drawRoundRect(rect, radius, radius, stroke)
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = sizePx * 0.48f
        }
        val y = sizePx / 2f - (text.descent() + text.ascent()) / 2f
        canvas.drawText(letter, sizePx / 2f, y, text)
        monograms.put(letter, bitmap)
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
        return monochromeFromBitmap(src)
    }

    private fun scaleToIcon(source: Bitmap): Bitmap {
        if (source.width == sizePx && source.height == sizePx) return source
        return Bitmap.createScaledBitmap(source, sizePx, sizePx, true)
    }

    private fun monochromeFromBitmap(src: Bitmap): Bitmap {
        val width = src.width
        val height = src.height
        val pixels = IntArray(width * height)
        src.getPixels(pixels, 0, width, 0, 0, width, height)

        var lumSum = 0.0
        var opaque = 0
        var transparent = 0
        for (color in pixels) {
            val alpha = Color.alpha(color)
            if (alpha < 16) {
                transparent++
                continue
            }
            lumSum += luminance(color)
            opaque++
        }
        val avgLum = if (opaque > 0) lumSum / opaque else 0.0
        val alphaSilhouette = transparent > pixels.size * 0.28 && avgLum < 140.0
        val invertDark = avgLum < 92.0 || alphaSilhouette && avgLum < 110.0

        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        for (i in pixels.indices) {
            val color = pixels[i]
            val alpha = Color.alpha(color)
            if (alpha == 0) {
                pixels[i] = Color.TRANSPARENT
                continue
            }
            var lum = luminance(color)
            if (invertDark) lum = 255.0 - lum
            // Keep opaque shapes readable on pure OLED black.
            val shaped = ((lum - 18.0) * (255.0 / 210.0)).coerceIn(0.0, 255.0)
            val visible = if (alphaSilhouette) {
                alpha
            } else {
                (alpha * (0.42 + 0.58 * (shaped / 255.0))).roundToInt().coerceIn(0, 255)
            }
            val tone = (196 + 59 * (shaped / 255.0)).roundToInt().coerceIn(0, 255)
            pixels[i] = Color.argb(visible.coerceAtLeast(if (alpha > 24) 72 else 0), tone, tone, tone)
        }
        out.setPixels(pixels, 0, width, 0, 0, width, height)
        return out
    }

    private fun luminance(color: Int): Double {
        val r = Color.red(color)
        val g = Color.green(color)
        val b = Color.blue(color)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    fun iconSizePx(): Int = max(sizePx, 1)
}
