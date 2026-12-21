package com.nexus.launcher.core.data

import android.graphics.Bitmap
import android.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * Pure-Kotlin dynamic color extraction module (no extra fragile dependencies).
 * Designed to stay decoupled so Phase 4's Theme Engine can consume ExtractedPalette directly.
 */
object DynamicColorExtractor {
    suspend fun extractFromBitmap(bitmap: Bitmap, name: String): ExtractedPalette =
        withContext(Dispatchers.Default) {
            val scaled = Bitmap.createScaledBitmap(bitmap, 48, 48, true)
            val width = scaled.width
            val height = scaled.height

            val hueBuckets = IntArray(36)
            val hueSumR = FloatArray(36)
            val hueSumG = FloatArray(36)
            val hueSumB = FloatArray(36)
            var sumR = 0L
            var sumG = 0L
            var sumB = 0L
            var count = 0

            val hsv = FloatArray(3)
            for (y in 0 until height) {
                for (x in 0 until width) {
                    val px = scaled.getPixel(x, y)
                    val a = Color.alpha(px)
                    if (a < 180) continue
                    val r = Color.red(px)
                    val g = Color.green(px)
                    val b = Color.blue(px)
                    sumR += r
                    sumG += g
                    sumB += b
                    count++

                    Color.RGBToHSV(r, g, b, hsv)
                    val sat = hsv[1]
                    val value = hsv[2]
                    if (sat >= 0.2f && value >= 0.16f && value <= 0.96f) {
                        val bucket = ((hsv[0] / 10f).toInt()).coerceIn(0, 35)
                        val weight = (1 + (sat * 3f).toInt()).coerceAtLeast(1)
                        hueBuckets[bucket] += weight
                        hueSumR[bucket] += r * weight
                        hueSumG[bucket] += g * weight
                        hueSumB[bucket] += b * weight
                    }
                }
            }
            if (scaled !== bitmap) {
                scaled.recycle()
            }

            val avgR = if (count > 0) (sumR / count).toInt() else 16
            val avgG = if (count > 0) (sumG / count).toInt() else 17
            val avgB = if (count > 0) (sumB / count).toInt() else 22
            val dominant = Color.rgb(avgR, avgG, avgB)

            var bestBucket = -1
            var bestScore = 0
            for (i in hueBuckets.indices) {
                if (hueBuckets[i] > bestScore) {
                    bestScore = hueBuckets[i]
                    bestBucket = i
                }
            }

            val primaryRaw = if (bestBucket >= 0 && bestScore > 0) {
                val r = (hueSumR[bestBucket] / bestScore).toInt().coerceIn(0, 255)
                val g = (hueSumG[bestBucket] / bestScore).toInt().coerceIn(0, 255)
                val b = (hueSumB[bestBucket] / bestScore).toInt().coerceIn(0, 255)
                ensureReadableAccent(Color.rgb(r, g, b))
            } else {
                Color.rgb(0x82, 0xB8, 0xE0)
            }

            val primaryHsv = FloatArray(3)
            Color.RGBToHSV(
                Color.red(primaryRaw),
                Color.green(primaryRaw),
                Color.blue(primaryRaw),
                primaryHsv
            )

            // Choose a complementary bucket shifted ~140° or pick second strongest distinct hue.
            var secondaryBucket = -1
            var secondaryScore = 0
            for (i in hueBuckets.indices) {
                val dist = minHueDistance(i, if (bestBucket >= 0) bestBucket else 0)
                if (dist >= 5 && hueBuckets[i] > secondaryScore) {
                    secondaryScore = hueBuckets[i]
                    secondaryBucket = i
                }
            }

            val secondaryRaw = if (secondaryBucket >= 0 && secondaryScore > 0) {
                val r = (hueSumR[secondaryBucket] / secondaryScore).toInt().coerceIn(0, 255)
                val g = (hueSumG[secondaryBucket] / secondaryScore).toInt().coerceIn(0, 255)
                val b = (hueSumB[secondaryBucket] / secondaryScore).toInt().coerceIn(0, 255)
                ensureReadableAccent(Color.rgb(r, g, b))
            } else {
                val shifted = floatArrayOf(
                    (primaryHsv[0] + 42f) % 360f,
                    (primaryHsv[1] * 0.85f).coerceIn(0.32f, 0.72f),
                    primaryHsv[2].coerceIn(0.76f, 0.92f)
                )
                Color.HSVToColor(shifted)
            }

            val bg = Color.HSVToColor(floatArrayOf(primaryHsv[0], 0.24f, 0.04f))
            val surface = Color.HSVToColor(floatArrayOf(primaryHsv[0], 0.22f, 0.10f))

            ExtractedPalette(
                name = name,
                dominantArgb = dominant.toLong() and 0xFFFFFFFFL,
                primaryAccentArgb = primaryRaw.toLong() and 0xFFFFFFFFL,
                secondaryAccentArgb = secondaryRaw.toLong() and 0xFFFFFFFFL,
                backgroundArgb = bg.toLong() and 0xFFFFFFFFL,
                surfaceArgb = surface.toLong() and 0xFFFFFFFFL
            )
        }

    fun fromPreset(preset: WallpaperPresetId): ExtractedPalette {
        return ExtractedPalette(
            name = preset.title,
            dominantArgb = preset.midArgb,
            primaryAccentArgb = preset.accentArgb,
            secondaryAccentArgb = preset.secondaryArgb,
            backgroundArgb = preset.startArgb,
            surfaceArgb = 0xFF101116
        )
    }

    private fun ensureReadableAccent(color: Int): Int {
        val hsv = FloatArray(3)
        Color.RGBToHSV(Color.red(color), Color.green(color), Color.blue(color), hsv)
        hsv[1] = hsv[1].coerceIn(0.28f, 0.68f)
        hsv[2] = hsv[2].coerceIn(0.76f, 0.94f)
        return Color.HSVToColor(hsv)
    }

    private fun minHueDistance(a: Int, b: Int): Int {
        val raw = abs(a - b)
        return minOf(raw, 36 - raw)
    }
}
