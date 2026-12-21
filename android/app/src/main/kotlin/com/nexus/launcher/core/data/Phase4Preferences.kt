package com.nexus.launcher.core.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nexus.launcher.core.design.ResolvedAppearance
import com.nexus.launcher.core.motion.AnimationPreset
import com.nexus.launcher.core.motion.MotionConfig
import com.nexus.launcher.core.motion.TransitionType
import com.nexus.launcher.core.theme.NexusThemeSpec
import com.nexus.launcher.core.theme.SavedCustomTheme
import com.nexus.launcher.core.theme.ThemeMode
import com.nexus.launcher.core.theme.ThemePresets
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

// Single versioned Phase 4 DataStore (no duplicate delegates; Phase 1–3 stores remain intact).
private val Context.nexusPhase4Store by preferencesDataStore(name = "nexus_phase4_prefs")

class Phase4Preferences(private val context: Context) {
    private object Keys {
        val SCHEMA_VERSION = intPreferencesKey("schema_version")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val MANUAL_COLOR_OVERRIDE = booleanPreferencesKey("manual_color_override")
        val CUSTOM_THEME_JSON = stringPreferencesKey("custom_theme_spec_json")
        val SAVED_THEMES_JSON = stringPreferencesKey("saved_custom_themes_json")
        val APPEARANCE_JSON = stringPreferencesKey("appearance_json")
        val HOME_LAYOUT_JSON = stringPreferencesKey("home_layout_json")
        val DOCK_ADVANCED_JSON = stringPreferencesKey("dock_advanced_json")
        val MOTION_JSON = stringPreferencesKey("motion_json")
        val GESTURES_JSON = stringPreferencesKey("gestures_json")
    }

    val settings: Flow<Phase4Settings> = context.nexusPhase4Store.data
        .catch { err -> if (err is IOException) emit(emptyPreferences()) else throw err }
        .map { prefs ->
        val modeName = prefs[Keys.THEME_MODE]
        val mode = ThemeMode.entries.firstOrNull { it.name == modeName } ?: ThemeMode.AMOLED_BLACK

        Phase4Settings(
            schemaVersion = prefs[Keys.SCHEMA_VERSION] ?: Phase4Settings.CURRENT_SCHEMA_VERSION,
            themeMode = mode,
            manualColorOverride = prefs[Keys.MANUAL_COLOR_OVERRIDE] ?: false,
            customThemeSpec = decodeThemeSpec(prefs[Keys.CUSTOM_THEME_JSON]) ?: ThemePresets.AmoledBlack,
            savedCustomThemes = decodeSavedThemes(prefs[Keys.SAVED_THEMES_JSON]),
            appearance = decodeAppearance(prefs[Keys.APPEARANCE_JSON]) ?: ResolvedAppearance(),
            homeLayout = decodeHomeLayout(prefs[Keys.HOME_LAYOUT_JSON]) ?: HomeLayoutConfig(),
            dockAdvanced = decodeDockAdvanced(prefs[Keys.DOCK_ADVANCED_JSON]) ?: DockAdvancedConfig(),
            motion = decodeMotion(prefs[Keys.MOTION_JSON]) ?: MotionConfig(),
            gestures = decodeGestures(prefs[Keys.GESTURES_JSON]) ?: GestureConfig()
        )
    }

    suspend fun setThemeMode(mode: ThemeMode, manualOverride: Boolean? = null) {
        context.nexusPhase4Store.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = Phase4Settings.CURRENT_SCHEMA_VERSION
            prefs[Keys.THEME_MODE] = mode.name
            manualOverride?.let { prefs[Keys.MANUAL_COLOR_OVERRIDE] = it }
        }
    }

    suspend fun setCustomThemeSpec(spec: NexusThemeSpec, markManualOverride: Boolean = true) {
        context.nexusPhase4Store.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = Phase4Settings.CURRENT_SCHEMA_VERSION
            prefs[Keys.CUSTOM_THEME_JSON] = encodeThemeSpec(spec).toString()
            if (markManualOverride) {
                prefs[Keys.MANUAL_COLOR_OVERRIDE] = true
                prefs[Keys.THEME_MODE] = ThemeMode.CUSTOM.name
            }
        }
    }

    suspend fun setSavedCustomThemes(themes: List<SavedCustomTheme>) {
        context.nexusPhase4Store.edit { prefs ->
            prefs[Keys.SAVED_THEMES_JSON] = encodeSavedThemes(themes)
        }
    }

    suspend fun setAppearance(appearance: ResolvedAppearance) {
        context.nexusPhase4Store.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = Phase4Settings.CURRENT_SCHEMA_VERSION
            prefs[Keys.APPEARANCE_JSON] = encodeAppearance(appearance).toString()
        }
    }

    suspend fun setHomeLayout(layout: HomeLayoutConfig) {
        context.nexusPhase4Store.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = Phase4Settings.CURRENT_SCHEMA_VERSION
            prefs[Keys.HOME_LAYOUT_JSON] = encodeHomeLayout(layout).toString()
        }
    }

    suspend fun setDockAdvanced(config: DockAdvancedConfig) {
        context.nexusPhase4Store.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = Phase4Settings.CURRENT_SCHEMA_VERSION
            prefs[Keys.DOCK_ADVANCED_JSON] = encodeDockAdvanced(config).toString()
        }
    }

    suspend fun setMotion(config: MotionConfig) {
        context.nexusPhase4Store.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = Phase4Settings.CURRENT_SCHEMA_VERSION
            prefs[Keys.MOTION_JSON] = encodeMotion(config).toString()
        }
    }

    suspend fun setGestures(config: GestureConfig) {
        context.nexusPhase4Store.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = Phase4Settings.CURRENT_SCHEMA_VERSION
            prefs[Keys.GESTURES_JSON] = encodeGestures(config).toString()
        }
    }

    suspend fun replaceAll(settings: Phase4Settings) {
        context.nexusPhase4Store.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = Phase4Settings.CURRENT_SCHEMA_VERSION
            prefs[Keys.THEME_MODE] = settings.themeMode.name
            prefs[Keys.MANUAL_COLOR_OVERRIDE] = settings.manualColorOverride
            prefs[Keys.CUSTOM_THEME_JSON] = encodeThemeSpec(settings.customThemeSpec).toString()
            prefs[Keys.SAVED_THEMES_JSON] = encodeSavedThemes(settings.savedCustomThemes)
            prefs[Keys.APPEARANCE_JSON] = encodeAppearance(settings.appearance).toString()
            prefs[Keys.HOME_LAYOUT_JSON] = encodeHomeLayout(settings.homeLayout).toString()
            prefs[Keys.DOCK_ADVANCED_JSON] = encodeDockAdvanced(settings.dockAdvanced).toString()
            prefs[Keys.MOTION_JSON] = encodeMotion(settings.motion).toString()
            prefs[Keys.GESTURES_JSON] = encodeGestures(settings.gestures).toString()
        }
    }

    suspend fun resetToDefaults() {
        context.nexusPhase4Store.edit { it.clear() }
    }

    companion object {
        fun encodeThemeSpec(spec: NexusThemeSpec): JSONObject = JSONObject().apply {
            put("id", spec.id)
            put("name", spec.name)
            put("isDark", spec.isDark)
            put("primary", spec.primaryArgb)
            put("secondary", spec.secondaryArgb)
            put("accent", spec.accentArgb)
            put("background", spec.backgroundArgb)
            put("surface", spec.surfaceArgb)
            put("elevatedSurface", spec.elevatedSurfaceArgb)
            put("textPrimary", spec.textPrimaryArgb)
            put("textSecondary", spec.textSecondaryArgb)
            put("border", spec.borderArgb)
        }

        fun decodeThemeSpec(raw: String?): NexusThemeSpec? {
            if (raw.isNullOrBlank()) return null
            return runCatching { decodeThemeSpec(JSONObject(raw)) }.getOrNull()
        }

        fun decodeThemeSpec(o: JSONObject): NexusThemeSpec = NexusThemeSpec(
            id = o.optString("id", "custom"),
            name = o.optString("name", "Custom Theme"),
            isDark = o.optBoolean("isDark", true),
            primaryArgb = o.optLong("primary", ThemePresets.AmoledBlack.primaryArgb),
            secondaryArgb = o.optLong("secondary", ThemePresets.AmoledBlack.secondaryArgb),
            accentArgb = o.optLong("accent", ThemePresets.AmoledBlack.accentArgb),
            backgroundArgb = o.optLong("background", ThemePresets.AmoledBlack.backgroundArgb),
            surfaceArgb = o.optLong("surface", ThemePresets.AmoledBlack.surfaceArgb),
            elevatedSurfaceArgb = o.optLong("elevatedSurface", ThemePresets.AmoledBlack.elevatedSurfaceArgb),
            textPrimaryArgb = o.optLong("textPrimary", ThemePresets.AmoledBlack.textPrimaryArgb),
            textSecondaryArgb = o.optLong("textSecondary", ThemePresets.AmoledBlack.textSecondaryArgb),
            borderArgb = o.optLong("border", ThemePresets.AmoledBlack.borderArgb)
        )

        private fun encodeSavedThemes(list: List<SavedCustomTheme>): String =
            JSONArray().apply {
                list.forEach { saved ->
                    put(
                        JSONObject().apply {
                            put("id", saved.id)
                            put("createdAt", saved.createdAtMillis)
                            put("spec", encodeThemeSpec(saved.spec))
                        }
                    )
                }
            }.toString()

        private fun decodeSavedThemes(raw: String?): List<SavedCustomTheme> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                List(arr.length()) { idx ->
                    val o = arr.getJSONObject(idx)
                    SavedCustomTheme(
                        id = o.optString("id", "saved_$idx"),
                        spec = decodeThemeSpec(o.getJSONObject("spec")),
                        createdAtMillis = o.optLong("createdAt", 0L)
                    )
                }
            }.getOrDefault(emptyList())
        }

        fun encodeAppearance(a: ResolvedAppearance): JSONObject = JSONObject().apply {
            put("backgroundOpacity", a.backgroundOpacity.toDouble())
            put("surfaceOpacity", a.surfaceOpacity.toDouble())
            put("blurIntensityDp", a.blurIntensityDp)
            put("backgroundDim", a.backgroundDim.toDouble())
            put("cornerRadiusDp", a.cornerRadiusDp)
            put("borderRadiusDp", a.borderRadiusDp)
            put("borderThicknessDp", a.borderThicknessDp.toDouble())
            put("cardPaddingDp", a.cardPaddingDp)
            put("shadowIntensity", a.shadowIntensity.toDouble())
            put("elevationDp", a.elevationDp)
            put("glassEnabled", a.glassEnabled)
            put("fontScale", a.fontScale.toDouble())
            put("fontWeightBias", a.fontWeightBias)
            put("letterSpacingDelta", a.letterSpacingDelta.toDouble())
        }

        fun decodeAppearance(raw: String?): ResolvedAppearance? {
            if (raw.isNullOrBlank()) return null
            return runCatching { decodeAppearance(JSONObject(raw)) }.getOrNull()
        }

        fun decodeAppearance(o: JSONObject): ResolvedAppearance = ResolvedAppearance(
            backgroundOpacity = o.optDouble("backgroundOpacity", 0.85).toFloat().coerceIn(0.3f, 1f),
            surfaceOpacity = o.optDouble("surfaceOpacity", 0.78).toFloat().coerceIn(0.25f, 1f),
            blurIntensityDp = o.optInt("blurIntensityDp", 18).coerceIn(0, 32),
            backgroundDim = o.optDouble("backgroundDim", 0.28).toFloat().coerceIn(0f, 0.78f),
            cornerRadiusDp = o.optInt("cornerRadiusDp", 22).coerceIn(6, 36),
            borderRadiusDp = o.optInt("borderRadiusDp", 22).coerceIn(6, 36),
            borderThicknessDp = o.optDouble("borderThicknessDp", 1.0).toFloat().coerceIn(0f, 2.5f),
            cardPaddingDp = o.optInt("cardPaddingDp", 16).coerceIn(8, 28),
            shadowIntensity = o.optDouble("shadowIntensity", 0.35).toFloat().coerceIn(0f, 1f),
            elevationDp = o.optInt("elevationDp", 4).coerceIn(0, 16),
            glassEnabled = o.optBoolean("glassEnabled", true),
            fontScale = o.optDouble("fontScale", 1.0).toFloat().coerceIn(0.85f, 1.25f),
            fontWeightBias = o.optInt("fontWeightBias", 0).coerceIn(-1, 1),
            letterSpacingDelta = o.optDouble("letterSpacingDelta", 0.0).toFloat().coerceIn(-0.4f, 1.2f)
        )

        fun encodeHomeLayout(h: HomeLayoutConfig): JSONObject = JSONObject().apply {
            put("gridColumns", h.gridColumns)
            put("gridRows", h.gridRows)
            put("iconSizeDp", h.iconSizeDp)
            put("widgetScale", h.widgetScale.toDouble())
            put("horizontalSpacingDp", h.horizontalSpacingDp)
            put("verticalSpacingDp", h.verticalSpacingDp)
            put("pageMarginDp", h.pageMarginDp)
            put("dockPosition", h.dockPosition.name)
            put("widgetPaddingDp", h.widgetPaddingDp)
        }

        fun decodeHomeLayout(raw: String?): HomeLayoutConfig? {
            if (raw.isNullOrBlank()) return null
            return runCatching { decodeHomeLayout(JSONObject(raw)) }.getOrNull()
        }

        fun decodeHomeLayout(o: JSONObject): HomeLayoutConfig = HomeLayoutConfig(
            gridColumns = o.optInt("gridColumns", 4).coerceIn(3, 6),
            gridRows = o.optInt("gridRows", 5).coerceIn(3, 6),
            iconSizeDp = o.optInt("iconSizeDp", 50).coerceIn(36, 64),
            widgetScale = o.optDouble("widgetScale", 1.0).toFloat().coerceIn(0.85f, 1.15f),
            horizontalSpacingDp = o.optInt("horizontalSpacingDp", 12).coerceIn(4, 24),
            verticalSpacingDp = o.optInt("verticalSpacingDp", 14).coerceIn(4, 28),
            pageMarginDp = o.optInt("pageMarginDp", 18).coerceIn(8, 32),
            dockPosition = DockPosition.entries.firstOrNull { it.name == o.optString("dockPosition") }
                ?: DockPosition.BOTTOM,
            widgetPaddingDp = o.optInt("widgetPaddingDp", 14).coerceIn(8, 24)
        )

        fun encodeDockAdvanced(d: DockAdvancedConfig): JSONObject = JSONObject().apply {
            put("preset", d.preset.name)
            put("transparency", d.transparency.toDouble())
            put("blurIntensityDp", d.blurIntensityDp)
            put("cornerRadiusDp", d.cornerRadiusDp)
            put("heightDp", d.heightDp)
            put("iconSizeDp", d.iconSizeDp)
            put("iconSpacingDp", d.iconSpacingDp)
            put("backgroundStyle", d.backgroundStyle.name)
            put("borderEnabled", d.borderEnabled)
            put("borderThicknessDp", d.borderThicknessDp.toDouble())
            put("shadowIntensity", d.shadowIntensity.toDouble())
            put("bounceAnimation", d.bounceAnimation)
        }

        fun decodeDockAdvanced(raw: String?): DockAdvancedConfig? {
            if (raw.isNullOrBlank()) return null
            return runCatching { decodeDockAdvanced(JSONObject(raw)) }.getOrNull()
        }

        fun decodeDockAdvanced(o: JSONObject): DockAdvancedConfig = DockAdvancedConfig(
            preset = DockPreset.entries.firstOrNull { it.name == o.optString("preset") }
                ?: DockPreset.FLOATING_GLASS,
            transparency = o.optDouble("transparency", 0.78).toFloat().coerceIn(0.05f, 0.98f),
            blurIntensityDp = o.optInt("blurIntensityDp", 16).coerceIn(0, 32),
            cornerRadiusDp = o.optInt("cornerRadiusDp", 28).coerceIn(6, 38),
            heightDp = o.optInt("heightDp", 72).coerceIn(56, 98),
            iconSizeDp = o.optInt("iconSizeDp", 48).coerceIn(36, 58),
            iconSpacingDp = o.optInt("iconSpacingDp", 10).coerceIn(4, 22),
            backgroundStyle = DockBackgroundStyle.entries.firstOrNull { it.name == o.optString("backgroundStyle") }
                ?: DockBackgroundStyle.GLASS,
            borderEnabled = o.optBoolean("borderEnabled", true),
            borderThicknessDp = o.optDouble("borderThicknessDp", 1.0).toFloat().coerceIn(0f, 2.5f),
            shadowIntensity = o.optDouble("shadowIntensity", 0.35).toFloat().coerceIn(0f, 1f),
            bounceAnimation = o.optBoolean("bounceAnimation", true)
        )

        fun encodeMotion(m: MotionConfig): JSONObject = JSONObject().apply {
            put("preset", m.preset.name)
            put("durationMs", m.durationMs)
            put("stiffness", m.stiffness.toDouble())
            put("dampingRatio", m.dampingRatio.toDouble())
            put("intensity", m.intensity.toDouble())
            put("transitionType", m.transitionType.name)
            put("respectSystemReducedMotion", m.respectSystemReducedMotion)
        }

        fun decodeMotion(raw: String?): MotionConfig? {
            if (raw.isNullOrBlank()) return null
            return runCatching { decodeMotion(JSONObject(raw)) }.getOrNull()
        }

        fun decodeMotion(o: JSONObject): MotionConfig = MotionConfig(
            preset = AnimationPreset.entries.firstOrNull { it.name == o.optString("preset") }
                ?: AnimationPreset.SMOOTH,
            durationMs = o.optInt("durationMs", 260).coerceIn(60, 600),
            stiffness = o.optDouble("stiffness", 200.0).toFloat().coerceIn(120f, 1800f),
            dampingRatio = o.optDouble("dampingRatio", 0.78).toFloat().coerceIn(0.45f, 1.0f),
            intensity = o.optDouble("intensity", 1.0).toFloat().coerceIn(0f, 1.4f),
            transitionType = TransitionType.entries.firstOrNull { it.name == o.optString("transitionType") }
                ?: TransitionType.SLIDE_FADE,
            respectSystemReducedMotion = o.optBoolean("respectSystemReducedMotion", true)
        )

        fun encodeGestures(g: GestureConfig): JSONObject = JSONObject().apply {
            GestureSlot.entries.forEach { slot ->
                val binding = g.bindingFor(slot)
                put(
                    slot.name,
                    JSONObject().apply {
                        put("action", binding.action.name)
                        put("targetPackage", binding.targetPackage)
                    }
                )
            }
        }

        fun decodeGestures(raw: String?): GestureConfig? {
            if (raw.isNullOrBlank()) return null
            return runCatching { decodeGestures(JSONObject(raw)) }.getOrNull()
        }

        fun decodeGestures(o: JSONObject): GestureConfig {
            val defaults = defaultGestureBindings()
            val map = GestureSlot.entries.associateWith { slot ->
                val entry = o.optJSONObject(slot.name)
                if (entry == null) {
                    defaults[slot] ?: GestureBinding(GestureAction.NONE)
                } else {
                    val action = GestureAction.entries.firstOrNull { it.name == entry.optString("action") }
                        ?: GestureAction.NONE
                    GestureBinding(
                        action = action,
                        targetPackage = entry.optString("targetPackage", "")
                    )
                }
            }
            return GestureConfig(bindings = map)
        }
    }
}
