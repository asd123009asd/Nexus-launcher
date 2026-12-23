package com.nexus.launcher.core.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class AppCategory(val label: String) {
    ALL("All"),
    COMMUNICATION("Communication"),
    MEDIA("Media"),
    PRODUCTIVITY("Productivity"),
    UTILITIES("Utilities"),
    SYSTEM("System")
}

@Immutable
data class LaunchableApp(
    val label: String,
    val packageName: String,
    val activityName: String,
    val category: AppCategory = AppCategory.UTILITIES,
    val isSystemApp: Boolean = false
) {
    val categoryLabel: String get() = category.label
}

class AppRepository(private val context: Context) {
    private val pm: PackageManager = context.packageManager
    private val iconCache = LruCache<String, ImageBitmap>(96)

    suspend fun loadLaunchableApps(): List<LaunchableApp> = withContext(Dispatchers.IO) {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        resolved
            .asSequence()
            .filter { it.activityInfo.packageName != context.packageName }
            .map { info ->
                val appInfo = info.activityInfo.applicationInfo
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                LaunchableApp(
                    label = info.loadLabel(pm).toString(),
                    packageName = info.activityInfo.packageName,
                    activityName = info.activityInfo.name,
                    category = resolveCategory(appInfo, info.activityInfo.packageName, isSystem),
                    isSystemApp = isSystem
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    private fun resolveCategory(appInfo: ApplicationInfo, packageName: String, isSystem: Boolean): AppCategory {
        val pkg = packageName.lowercase()
        return when (appInfo.category) {
            ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.COMMUNICATION
            ApplicationInfo.CATEGORY_AUDIO,
            ApplicationInfo.CATEGORY_VIDEO,
            ApplicationInfo.CATEGORY_IMAGE,
            ApplicationInfo.CATEGORY_GAME -> AppCategory.MEDIA
            ApplicationInfo.CATEGORY_PRODUCTIVITY,
            ApplicationInfo.CATEGORY_NEWS -> AppCategory.PRODUCTIVITY
            else -> when {
                pkg.contains("dialer") || pkg.contains("phone") || pkg.contains("messaging") ||
                    pkg.contains("mms") || pkg.contains("mail") || pkg.contains("telegram") ||
                    pkg.contains("zalo") || pkg.contains("whatsapp") -> AppCategory.COMMUNICATION
                pkg.contains("camera") || pkg.contains("gallery") || pkg.contains("music") ||
                    pkg.contains("spotify") || pkg.contains("youtube") || pkg.contains("video") -> AppCategory.MEDIA
                pkg.contains("docs") || pkg.contains("calendar") || pkg.contains("notes") ||
                    pkg.contains("office") || pkg.contains("drive") -> AppCategory.PRODUCTIVITY
                isSystem || pkg.contains("settings") || pkg.contains("android.") -> AppCategory.SYSTEM
                else -> AppCategory.UTILITIES
            }
        }
    }

    fun getCachedIcon(packageName: String): ImageBitmap? = iconCache.get(packageName)

    suspend fun loadIconBitmap(packageName: String, sizePx: Int = 112): ImageBitmap? =
        withContext(Dispatchers.IO) {
            iconCache.get(packageName)?.let { return@withContext it }
            runCatching {
                val drawable: Drawable = pm.getApplicationIcon(packageName)
                val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                drawable.setBounds(0, 0, canvas.width, canvas.height)
                drawable.draw(canvas)
                bitmap.asImageBitmap().also { iconCache.put(packageName, it) }
            }.getOrNull()
        }

    fun evictIcon(packageName: String?) {
        if (packageName != null) {
            iconCache.remove(packageName)
        } else {
            iconCache.evictAll()
        }
    }

    fun launchApp(packageName: String): Boolean {
        val launchIntent = pm.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(packageName: String): Boolean {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun selectDockApps(installed: List<LaunchableApp>, orderedDockPackages: List<String>): List<LaunchableApp> {
        if (orderedDockPackages.isNotEmpty()) {
            val map = installed.associateBy { it.packageName }
            val matched = orderedDockPackages.mapNotNull { map[it] }
            if (matched.isNotEmpty()) return matched.take(5)
        }
        val preferredKeywords = listOf("dialer", "phone", "messaging", "mms", "chrome", "browser", "camera")
        val selected = mutableListOf<LaunchableApp>()
        for (keyword in preferredKeywords) {
            val found = installed.firstOrNull { app ->
                app !in selected && (
                    app.packageName.lowercase().contains(keyword) ||
                        app.label.lowercase().contains(keyword)
                    )
            }
            if (found != null) selected += found
            if (selected.size == 4) break
        }
        if (selected.size < 4) {
            for (app in installed) {
                if (app !in selected) selected += app
                if (selected.size == 4) break
            }
        }
        return selected
    }
}
