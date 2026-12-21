package com.nexus.launcher.core.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

// Keeps the same store name as Phase 1 so existing preferences persist seamlessly.
private val Context.nexusDataStore by preferencesDataStore(name = "nexus_phase1_prefs")

enum class DrawerSortOrder {
    ALPHA,
    RECENT,
    CATEGORY
}

data class DockFolder(
    val id: String,
    val name: String,
    val packageNames: List<String>
)

data class LauncherSettings(
    val amoledBlack: Boolean = true,
    val useDynamicColor: Boolean = true,
    val clock24Hour: Boolean = true,
    val dismissDefaultBanner: Boolean = false,
    // Dock configuration
    val dockPackagesOrdered: List<String> = emptyList(),
    val dockOpacity: Float = 0.78f,
    val dockIconSizeDp: Int = 48,
    val dockSpacingDp: Int = 10,
    val dockHeightDp: Int = 72,
    val dockCornerRadiusDp: Int = 28,
    val showDockLabels: Boolean = false,
    // App Drawer & Discovery
    val favoritePackages: Set<String> = emptySet(),
    val hiddenPackages: Set<String> = emptySet(),
    val sortOrder: DrawerSortOrder = DrawerSortOrder.ALPHA,
    val drawerColumns: Int = 4,
    val drawerIconSizeDp: Int = 48,
    val showDrawerLabels: Boolean = true,
    // History & Home Layout
    val recentSearches: List<String> = emptyList(),
    val recentLaunchedPackages: List<String> = emptyList(),
    val folders: List<DockFolder> = emptyList()
)

class NexusPreferences(private val context: Context) {
    private object Keys {
        val AMOLED_BLACK = booleanPreferencesKey("amoled_black")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val CLOCK_24H = booleanPreferencesKey("clock_24h")
        val DISMISS_DEFAULT_BANNER = booleanPreferencesKey("dismiss_default_banner")

        val PINNED_DOCK_PACKAGES_LEGACY = stringSetPreferencesKey("pinned_dock_packages")
        val DOCK_PACKAGES_ORDERED = stringPreferencesKey("dock_packages_ordered")
        val DOCK_OPACITY = floatPreferencesKey("dock_opacity")
        val DOCK_ICON_SIZE = intPreferencesKey("dock_icon_size_dp")
        val DOCK_SPACING = intPreferencesKey("dock_spacing_dp")
        val DOCK_HEIGHT = intPreferencesKey("dock_height_dp")
        val DOCK_CORNER_RADIUS = intPreferencesKey("dock_corner_radius_dp")
        val SHOW_DOCK_LABELS = booleanPreferencesKey("show_dock_labels")

        val FAVORITE_PACKAGES = stringSetPreferencesKey("favorite_packages")
        val HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
        val SORT_ORDER = stringPreferencesKey("drawer_sort_order")
        val DRAWER_COLUMNS = intPreferencesKey("drawer_columns")
        val DRAWER_ICON_SIZE = intPreferencesKey("drawer_icon_size_dp")
        val SHOW_DRAWER_LABELS = booleanPreferencesKey("show_drawer_labels")

        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        val RECENT_LAUNCHED = stringPreferencesKey("recent_launched_packages")
        val FOLDERS_JSON = stringPreferencesKey("home_folders_json")
    }

    val settings: Flow<LauncherSettings> = context.nexusDataStore.data
        .catch { err -> if (err is IOException) emit(emptyPreferences()) else throw err }
        .map { prefs ->
        val orderedRaw = prefs[Keys.DOCK_PACKAGES_ORDERED]
        val orderedDock = if (!orderedRaw.isNullOrBlank()) {
            decodeStringList(orderedRaw)
        } else {
            prefs[Keys.PINNED_DOCK_PACKAGES_LEGACY]?.toList() ?: emptyList()
        }

        val sortName = prefs[Keys.SORT_ORDER]
        val sortOrder = DrawerSortOrder.entries.firstOrNull { it.name == sortName }
            ?: DrawerSortOrder.ALPHA

        LauncherSettings(
            amoledBlack = prefs[Keys.AMOLED_BLACK] ?: true,
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: true,
            clock24Hour = prefs[Keys.CLOCK_24H] ?: true,
            dismissDefaultBanner = prefs[Keys.DISMISS_DEFAULT_BANNER] ?: false,
            dockPackagesOrdered = orderedDock,
            dockOpacity = prefs[Keys.DOCK_OPACITY] ?: 0.78f,
            dockIconSizeDp = prefs[Keys.DOCK_ICON_SIZE] ?: 48,
            dockSpacingDp = prefs[Keys.DOCK_SPACING] ?: 10,
            dockHeightDp = prefs[Keys.DOCK_HEIGHT] ?: 72,
            dockCornerRadiusDp = prefs[Keys.DOCK_CORNER_RADIUS] ?: 28,
            showDockLabels = prefs[Keys.SHOW_DOCK_LABELS] ?: false,
            favoritePackages = prefs[Keys.FAVORITE_PACKAGES] ?: emptySet(),
            hiddenPackages = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet(),
            sortOrder = sortOrder,
            drawerColumns = (prefs[Keys.DRAWER_COLUMNS] ?: 4).coerceIn(4, 5),
            drawerIconSizeDp = (prefs[Keys.DRAWER_ICON_SIZE] ?: 48).coerceIn(38, 60),
            showDrawerLabels = prefs[Keys.SHOW_DRAWER_LABELS] ?: true,
            recentSearches = decodeStringList(prefs[Keys.RECENT_SEARCHES]),
            recentLaunchedPackages = decodeStringList(prefs[Keys.RECENT_LAUNCHED]),
            folders = decodeFolders(prefs[Keys.FOLDERS_JSON])
        )
    }

    suspend fun setClock24Hour(enabled: Boolean) {
        context.nexusDataStore.edit { it[Keys.CLOCK_24H] = enabled }
    }

    suspend fun setDismissDefaultBanner(dismissed: Boolean) {
        context.nexusDataStore.edit { it[Keys.DISMISS_DEFAULT_BANNER] = dismissed }
    }

    suspend fun setDockPackagesOrdered(packages: List<String>) {
        context.nexusDataStore.edit {
            it[Keys.DOCK_PACKAGES_ORDERED] = encodeStringList(packages.distinct().take(5))
        }
    }

    suspend fun updateDockStyle(
        opacity: Float? = null,
        iconSizeDp: Int? = null,
        spacingDp: Int? = null,
        heightDp: Int? = null,
        cornerRadiusDp: Int? = null,
        showLabels: Boolean? = null
    ) {
        context.nexusDataStore.edit { prefs ->
            opacity?.let { prefs[Keys.DOCK_OPACITY] = it.coerceIn(0.35f, 0.96f) }
            iconSizeDp?.let { prefs[Keys.DOCK_ICON_SIZE] = it.coerceIn(36, 58) }
            spacingDp?.let { prefs[Keys.DOCK_SPACING] = it.coerceIn(4, 22) }
            heightDp?.let { prefs[Keys.DOCK_HEIGHT] = it.coerceIn(60, 96) }
            cornerRadiusDp?.let { prefs[Keys.DOCK_CORNER_RADIUS] = it.coerceIn(8, 36) }
            showLabels?.let { prefs[Keys.SHOW_DOCK_LABELS] = it }
        }
    }

    suspend fun setFavorites(packages: Set<String>) {
        context.nexusDataStore.edit { it[Keys.FAVORITE_PACKAGES] = packages }
    }

    suspend fun setHiddenPackages(packages: Set<String>) {
        context.nexusDataStore.edit { it[Keys.HIDDEN_PACKAGES] = packages }
    }

    suspend fun setSortOrder(order: DrawerSortOrder) {
        context.nexusDataStore.edit { it[Keys.SORT_ORDER] = order.name }
    }

    suspend fun updateDrawerLayout(
        columns: Int? = null,
        iconSizeDp: Int? = null,
        showLabels: Boolean? = null
    ) {
        context.nexusDataStore.edit { prefs ->
            columns?.let { prefs[Keys.DRAWER_COLUMNS] = it.coerceIn(4, 5) }
            iconSizeDp?.let { prefs[Keys.DRAWER_ICON_SIZE] = it.coerceIn(38, 60) }
            showLabels?.let { prefs[Keys.SHOW_DRAWER_LABELS] = it }
        }
    }

    suspend fun recordSearch(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        context.nexusDataStore.edit { prefs ->
            val current = decodeStringList(prefs[Keys.RECENT_SEARCHES])
            val updated = (listOf(clean) + current.filterNot { it.equals(clean, ignoreCase = true) }).take(8)
            prefs[Keys.RECENT_SEARCHES] = encodeStringList(updated)
        }
    }

    suspend fun clearSearchHistory() {
        context.nexusDataStore.edit { it[Keys.RECENT_SEARCHES] = "[]" }
    }

    suspend fun recordLaunchedApp(packageName: String) {
        context.nexusDataStore.edit { prefs ->
            val current = decodeStringList(prefs[Keys.RECENT_LAUNCHED])
            val updated = (listOf(packageName) + current.filterNot { it == packageName }).take(16)
            prefs[Keys.RECENT_LAUNCHED] = encodeStringList(updated)
        }
    }

    suspend fun setFolders(folders: List<DockFolder>) {
        context.nexusDataStore.edit { it[Keys.FOLDERS_JSON] = encodeFolders(folders) }
    }

    private fun encodeStringList(items: List<String>): String =
        JSONArray().apply { items.forEach { put(it) } }.toString()

    private fun decodeStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx -> arr.optString(idx) }.filter { it.isNotEmpty() }
        }.getOrDefault(emptyList())
    }

    private fun encodeFolders(folders: List<DockFolder>): String =
        JSONArray().apply {
            folders.forEach { folder ->
                put(
                    JSONObject().apply {
                        put("id", folder.id)
                        put("name", folder.name)
                        put("apps", JSONArray(folder.packageNames))
                    }
                )
            }
        }.toString()

    private fun decodeFolders(raw: String?): List<DockFolder> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                val appsArr = obj.optJSONArray("apps") ?: JSONArray()
                DockFolder(
                    id = obj.optString("id"),
                    name = obj.optString("name", "Folder"),
                    packageNames = List(appsArr.length()) { i -> appsArr.optString(i) }.filter { it.isNotEmpty() }
                )
            }
        }.getOrDefault(emptyList())
    }
}
