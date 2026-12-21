package com.nexus.launcher.core.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

// Dedicated Phase 3 store so Phase 1/2 nexus_phase1_prefs remains untouched and safe from duplicate DataStore delegates.
private val Context.nexusPhase3Store by preferencesDataStore(name = "nexus_phase3_prefs")

class Phase3Preferences(private val context: Context) {
    private object Keys {
        val TILE_ORDER = stringPreferencesKey("cc_tile_order")
        val HIDDEN_TILES = stringSetPreferencesKey("cc_hidden_tiles")
        val CC_EXPANDED = booleanPreferencesKey("cc_expanded")
        val DARK_THEME = booleanPreferencesKey("dark_theme_enabled")
        val WINDOW_BRIGHTNESS = floatPreferencesKey("window_brightness")
        val WIDGETS_JSON = stringPreferencesKey("widgets_json")
        val ACTIVE_WALLPAPER = stringPreferencesKey("active_wallpaper_key")
        val FAVORITE_WALLPAPERS = stringSetPreferencesKey("favorite_wallpapers")
        val WALLPAPER_HISTORY = stringPreferencesKey("wallpaper_history")
        val CUSTOM_PALETTE_JSON = stringPreferencesKey("custom_palette_json")
        val WEATHER_LABEL = stringPreferencesKey("weather_label")
        val WEATHER_LAT = doublePreferencesKey("weather_lat")
        val WEATHER_LON = doublePreferencesKey("weather_lon")
    }

    val settings: Flow<DesktopExperienceSettings> = context.nexusPhase3Store.data
        .catch { err -> if (err is IOException) emit(emptyPreferences()) else throw err }
        .map { prefs ->
        val tileOrderRaw = decodeStringList(prefs[Keys.TILE_ORDER])
        val parsedOrder = tileOrderRaw.mapNotNull { name ->
            QuickTileId.entries.firstOrNull { it.name == name }
        }
        val completeOrder = if (parsedOrder.isEmpty()) {
            QuickTileId.entries
        } else {
            (parsedOrder + QuickTileId.entries.filterNot { it in parsedOrder }).distinct()
        }

        val hiddenTiles = prefs[Keys.HIDDEN_TILES]
            ?.mapNotNull { name -> QuickTileId.entries.firstOrNull { it.name == name } }
            ?.toSet()
            ?: emptySet()

        val widgetsRaw = prefs[Keys.WIDGETS_JSON]
        val widgets = if (widgetsRaw == null) defaultWidgets() else decodeWidgets(widgetsRaw)

        val lat = prefs[Keys.WEATHER_LAT]
        val lon = prefs[Keys.WEATHER_LON]
        val label = prefs[Keys.WEATHER_LABEL].orEmpty()

        DesktopExperienceSettings(
            quickTileOrder = completeOrder,
            hiddenQuickTiles = hiddenTiles,
            controlCenterExpanded = prefs[Keys.CC_EXPANDED] ?: true,
            darkThemeEnabled = prefs[Keys.DARK_THEME] ?: true,
            windowBrightness = prefs[Keys.WINDOW_BRIGHTNESS] ?: -1f,
            widgets = widgets,
            activeWallpaperKey = prefs[Keys.ACTIVE_WALLPAPER]
                ?: "preset:${WallpaperPresetId.OBSIDIAN_RIDGES.name}",
            favoriteWallpapers = prefs[Keys.FAVORITE_WALLPAPERS] ?: emptySet(),
            wallpaperHistory = decodeStringList(prefs[Keys.WALLPAPER_HISTORY]),
            customPalette = decodePalette(prefs[Keys.CUSTOM_PALETTE_JSON]),
            weatherLocation = WeatherLocationConfig(
                label = label,
                latitude = lat,
                longitude = lon
            )
        )
    }

    suspend fun setQuickTileOrder(order: List<QuickTileId>) {
        context.nexusPhase3Store.edit {
            it[Keys.TILE_ORDER] = encodeStringList(order.map { tile -> tile.name })
        }
    }

    suspend fun setHiddenQuickTiles(hidden: Set<QuickTileId>) {
        context.nexusPhase3Store.edit {
            it[Keys.HIDDEN_TILES] = hidden.map { tile -> tile.name }.toSet()
        }
    }

    suspend fun setControlCenterExpanded(expanded: Boolean) {
        context.nexusPhase3Store.edit { it[Keys.CC_EXPANDED] = expanded }
    }

    suspend fun setDarkThemeEnabled(enabled: Boolean) {
        context.nexusPhase3Store.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setWindowBrightness(brightness: Float) {
        context.nexusPhase3Store.edit {
            it[Keys.WINDOW_BRIGHTNESS] = if (brightness < 0f) -1f else brightness.coerceIn(0.05f, 1f)
        }
    }

    suspend fun setWidgets(widgets: List<LauncherWidgetConfig>) {
        context.nexusPhase3Store.edit { it[Keys.WIDGETS_JSON] = encodeWidgets(widgets) }
    }

    suspend fun setActiveWallpaper(key: String) {
        context.nexusPhase3Store.edit { prefs ->
            prefs[Keys.ACTIVE_WALLPAPER] = key
            val existing = decodeStringList(prefs[Keys.WALLPAPER_HISTORY])
            val updated = (listOf(key) + existing.filterNot { it == key }).take(16)
            prefs[Keys.WALLPAPER_HISTORY] = encodeStringList(updated)
        }
    }

    suspend fun toggleFavoriteWallpaper(key: String) {
        context.nexusPhase3Store.edit { prefs ->
            val current = prefs[Keys.FAVORITE_WALLPAPERS] ?: emptySet()
            prefs[Keys.FAVORITE_WALLPAPERS] = if (key in current) current - key else current + key
        }
    }

    suspend fun setCustomPalette(palette: ExtractedPalette?) {
        context.nexusPhase3Store.edit { prefs ->
            if (palette == null) {
                prefs.remove(Keys.CUSTOM_PALETTE_JSON)
            } else {
                prefs[Keys.CUSTOM_PALETTE_JSON] = encodePalette(palette)
            }
        }
    }

    suspend fun setWeatherLocation(config: WeatherLocationConfig) {
        context.nexusPhase3Store.edit { prefs ->
            if (!config.isConfigured || config.latitude == null || config.longitude == null) {
                prefs.remove(Keys.WEATHER_LABEL)
                prefs.remove(Keys.WEATHER_LAT)
                prefs.remove(Keys.WEATHER_LON)
            } else {
                prefs[Keys.WEATHER_LABEL] = config.label.trim()
                prefs[Keys.WEATHER_LAT] = config.latitude
                prefs[Keys.WEATHER_LON] = config.longitude
            }
        }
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

    private fun encodeWidgets(widgets: List<LauncherWidgetConfig>): String =
        JSONArray().apply {
            widgets.forEach { w ->
                put(
                    JSONObject().apply {
                        put("id", w.id)
                        put("kind", w.kind.name)
                        put("span", w.spanColumns)
                        put("heightDp", w.heightDp)
                        put("bgOpacity", w.bgOpacity.toDouble())
                        put("radiusDp", w.cornerRadiusDp)
                        put("paddingDp", w.paddingDp)
                        put("subtitle", w.showSecondsOrSubtitle)
                        put("use24h", w.use24Hour)
                        put("appWidgetId", w.appWidgetId)
                        put("label", w.labelOverride)
                    }
                )
            }
        }.toString()

    private fun decodeWidgets(raw: String): List<LauncherWidgetConfig> {
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val o = arr.getJSONObject(idx)
                val kind = BuiltInWidgetKind.entries.firstOrNull { it.name == o.optString("kind") }
                    ?: BuiltInWidgetKind.CLOCK_DIGITAL
                LauncherWidgetConfig(
                    id = o.optString("id", "w_$idx"),
                    kind = kind,
                    spanColumns = o.optInt("span", 2).coerceIn(1, 2),
                    heightDp = o.optInt("heightDp", kind.defaultHeightDp).coerceIn(88, 360),
                    bgOpacity = o.optDouble("bgOpacity", 0.72).toFloat().coerceIn(0.2f, 0.96f),
                    cornerRadiusDp = o.optInt("radiusDp", 22).coerceIn(8, 36),
                    paddingDp = o.optInt("paddingDp", 14).coerceIn(8, 28),
                    showSecondsOrSubtitle = o.optBoolean("subtitle", true),
                    use24Hour = o.optBoolean("use24h", true),
                    appWidgetId = o.optInt("appWidgetId", -1),
                    labelOverride = o.optString("label", "")
                )
            }
        }.getOrDefault(defaultWidgets())
    }

    private fun encodePalette(palette: ExtractedPalette): String =
        JSONObject().apply {
            put("name", palette.name)
            put("dominant", palette.dominantArgb)
            put("primary", palette.primaryAccentArgb)
            put("secondary", palette.secondaryAccentArgb)
            put("bg", palette.backgroundArgb)
            put("surface", palette.surfaceArgb)
        }.toString()

    private fun decodePalette(raw: String?): ExtractedPalette? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val o = JSONObject(raw)
            ExtractedPalette(
                name = o.optString("name", "Custom"),
                dominantArgb = o.getLong("dominant"),
                primaryAccentArgb = o.getLong("primary"),
                secondaryAccentArgb = o.getLong("secondary"),
                backgroundArgb = o.getLong("bg"),
                surfaceArgb = o.getLong("surface")
            )
        }.getOrNull()
    }
}
