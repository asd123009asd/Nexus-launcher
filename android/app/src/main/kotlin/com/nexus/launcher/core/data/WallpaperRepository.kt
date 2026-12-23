package com.nexus.launcher.core.data

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

enum class WallpaperCropMode(val label: String) {
    CENTER_CROP("Fill"),
    TOP_FOCUS("Top"),
    BOTTOM_FOCUS("Bottom")
}

class WallpaperRepository(private val context: Context) {
    private val wallpaperManager: WallpaperManager = WallpaperManager.getInstance(context)
    private val thumbnailCache = object : LruCache<String, Bitmap>(12 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    private val galleryDir: File by lazy {
        File(context.filesDir, "wallpapers").apply { mkdirs() }
    }

    /** Copies a Photo Picker URI into app-private storage so history & favorites stay valid across reboots. */
    suspend fun importFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = "local_${System.currentTimeMillis()}.jpg"
            val dest = File(galleryDir, fileName)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: error("Unable to open selected image.")

            val maxDim = 2400
            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim, maxDim)
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            } ?: error("Unable to decode selected image.")

            FileOutputStream(dest).use { out ->
                decoded.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            decoded.recycle()
            "file:${dest.name}"
        }
    }

    fun listLocalWallpapers(): List<String> {
        return galleryDir.listFiles()
            ?.filter { it.isFile && (it.name.endsWith(".jpg") || it.name.endsWith(".png") || it.name.endsWith(".webp")) }
            ?.sortedByDescending { it.lastModified() }
            ?.map { "file:${it.name}" }
            ?: emptyList()
    }

    suspend fun loadPreviewBitmap(key: String, targetWidth: Int = 540, targetHeight: Int = 1170): Bitmap? =
        withContext(Dispatchers.IO) {
            val cacheKey = "${key}_${targetWidth}x${targetHeight}"
            thumbnailCache.get(cacheKey)?.let { return@withContext it }

            val bitmap = when {
                key.startsWith("preset:") -> {
                    val presetName = key.removePrefix("preset:")
                    val preset = WallpaperPresetId.entries.firstOrNull { it.name == presetName }
                        ?: WallpaperPresetId.OBSIDIAN_RIDGES
                    renderPresetBitmap(preset, targetWidth, targetHeight)
                }
                key.startsWith("file:") -> {
                    val file = resolveLocalFile(key) ?: return@withContext null
                    if (!file.exists()) return@withContext null
                    decodeScaledFile(file, targetWidth, targetHeight, preferRgb565 = true)
                }
                else -> null
            }

            if (bitmap != null) {
                thumbnailCache.put(cacheKey, bitmap)
            }
            bitmap
        }

    suspend fun applyWallpaper(
        key: String,
        target: WallpaperTarget,
        cropMode: WallpaperCropMode
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!wallpaperManager.isWallpaperSupported) {
                error("Wallpaper changes are not supported on this device.")
            }
            if (!wallpaperManager.isSetWallpaperAllowed) {
                error("Setting wallpaper is restricted by device policy or OS settings.")
            }
            val metrics = context.resources.displayMetrics
            val screenW = metrics.widthPixels.coerceAtLeast(1080)
            val screenH = metrics.heightPixels.coerceAtLeast(2400)
            val source = when {
                key.startsWith("preset:") -> {
                    val preset = WallpaperPresetId.entries.firstOrNull {
                        it.name == key.removePrefix("preset:")
                    } ?: WallpaperPresetId.OBSIDIAN_RIDGES
                    renderPresetBitmap(preset, screenW, screenH)
                }
                key.startsWith("file:") -> {
                    val file = resolveLocalFile(key) ?: error("Invalid wallpaper file reference.")
                    if (!file.exists()) error("Wallpaper file no longer exists.")
                    decodeScaledFile(file, screenW, screenH) ?: error("Could not decode wallpaper.")
                }
                else -> error("Unsupported wallpaper source.")
            }

            val cropped = cropToScreen(source, screenW, screenH, cropMode)
            if (cropped !== source) source.recycle()

            val flags = when (target) {
                WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
                WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
            }
            wallpaperManager.setBitmap(cropped, null, true, flags)
            cropped.recycle()
        }
    }

    suspend fun extractPaletteForKey(key: String): ExtractedPalette? = withContext(Dispatchers.Default) {
        if (key.startsWith("preset:")) {
            val preset = WallpaperPresetId.entries.firstOrNull { it.name == key.removePrefix("preset:") }
                ?: return@withContext null
            return@withContext DynamicColorExtractor.fromPreset(preset)
        }
        val preview = loadPreviewBitmap(key, 240, 480) ?: return@withContext null
        DynamicColorExtractor.extractFromBitmap(preview, key.removePrefix("file:").substringBefore("."))
    }

    fun deleteLocalWallpaper(key: String): Boolean {
        val file = resolveLocalFile(key) ?: return false
        return file.exists() && file.delete()
    }

    fun clearThumbnailCache() {
        thumbnailCache.evictAll()
    }

    private fun resolveLocalFile(key: String): File? {
        if (!key.startsWith("file:")) return null
        val name = key.removePrefix("file:")
        if (name.isBlank() || name.contains('/') || name.contains('\\') || name.contains("..")) return null
        val candidate = File(galleryDir, name)
        return runCatching {
            val base = galleryDir.canonicalPath
            val target = candidate.canonicalPath
            if (target.startsWith("$base${File.separator}")) candidate else null
        }.getOrNull()
    }

    private fun decodeScaledFile(
        file: File,
        reqW: Int,
        reqH: Int,
        preferRgb565: Boolean = false
    ): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqW, reqH)
            if (preferRgb565) {
                inPreferredConfig = Bitmap.Config.RGB_565
            }
        }
        return BitmapFactory.decodeFile(file.absolutePath, opts)
    }

    private fun cropToScreen(src: Bitmap, dstW: Int, dstH: Int, mode: WallpaperCropMode): Bitmap {
        val srcRatio = src.width.toFloat() / src.height.toFloat().coerceAtLeast(1f)
        val dstRatio = dstW.toFloat() / dstH.toFloat().coerceAtLeast(1f)
        if (kotlin.math.abs(srcRatio - dstRatio) < 0.02f) {
            return Bitmap.createScaledBitmap(src, dstW, dstH, true)
        }

        val cropW: Int
        val cropH: Int
        val x: Int
        val y: Int
        if (srcRatio > dstRatio) {
            cropH = src.height
            cropW = (cropH * dstRatio).roundToInt().coerceAtMost(src.width)
            x = (src.width - cropW) / 2
            y = 0
        } else {
            cropW = src.width
            cropH = (cropW / dstRatio).roundToInt().coerceAtMost(src.height)
            x = 0
            y = when (mode) {
                WallpaperCropMode.TOP_FOCUS -> 0
                WallpaperCropMode.CENTER_CROP -> (src.height - cropH) / 2
                WallpaperCropMode.BOTTOM_FOCUS -> src.height - cropH
            }
        }
        val slice = Bitmap.createBitmap(src, x, y, cropW, cropH)
        val scaled = Bitmap.createScaledBitmap(slice, dstW, dstH, true)
        if (slice !== src) slice.recycle()
        return scaled
    }

    private fun renderPresetBitmap(preset: WallpaperPresetId, w: Int, h: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(preset.startArgb.toInt(), preset.midArgb.toInt(), preset.endArgb.toInt()),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), basePaint)

        val primaryGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.78f, h * 0.24f, w * 0.9f,
                intArrayOf(
                    (preset.accentArgb.toInt() and 0x00FFFFFF) or 0x55000000,
                    0x00000000
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), primaryGlow)

        val secondaryGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.18f, h * 0.72f, w * 0.85f,
                intArrayOf(
                    (preset.secondaryArgb.toInt() and 0x00FFFFFF) or 0x44000000,
                    0x00000000
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), secondaryGlow)
        return bitmap
    }

    private fun calculateInSampleSize(outW: Int, outH: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (outH > reqH || outW > reqW) {
            val halfH = outH / 2
            val halfW = outW / 2
            while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }
}
