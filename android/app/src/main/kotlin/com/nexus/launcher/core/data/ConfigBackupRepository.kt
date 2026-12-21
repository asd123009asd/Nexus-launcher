package com.nexus.launcher.core.data

import android.content.Context
import android.net.Uri
import com.nexus.launcher.core.theme.NexusThemeSpec
import com.nexus.launcher.core.theme.SavedCustomTheme
import com.nexus.launcher.core.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val schemaVersion: Int,
    val exportedAtMillis: Long,
    val phase4: Phase4Settings,
    val dockPackagesOrdered: List<String>,
    val favoritePackages: Set<String>,
    val showDockLabels: Boolean,
    val widgets: List<LauncherWidgetConfig>
)

data class BackupPreview(
    val payload: BackupPayload,
    val warning: String? = null
)

/**
 * Storage Access Framework JSON backup & restore repository.
 * Validates schema versions, provides a preview summary before overwriting,
 * and supports standalone theme JSON import/export.
 */
class ConfigBackupRepository(private val context: Context) {
    suspend fun exportBackupToUri(uri: Uri, payload: BackupPayload): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val json = encodeBackup(payload).toString(2)
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                } ?: error("Could not open destination file.")
            }
        }

    suspend fun readAndValidateBackup(uri: Uri): Result<BackupPreview> =
        withContext(Dispatchers.IO) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("Could not open backup file.")
                val root = JSONObject(raw)
                val version = root.optInt("schemaVersion", -1)
                if (version <= 0) {
                    error("Missing or invalid schemaVersion field in backup JSON.")
                }
                val warning = when {
                    version > Phase4Settings.CURRENT_SCHEMA_VERSION ->
                        "Backup was created with a newer schema (v$version). Some unknown fields may be ignored."
                    version < Phase4Settings.CURRENT_SCHEMA_VERSION ->
                        "Backup uses an older schema (v$version). Missing Phase 4 fields will use safe defaults."
                    else -> null
                }

                val themeMode = ThemeMode.entries.firstOrNull { it.name == root.optString("themeMode") }
                    ?: ThemeMode.AMOLED_BLACK
                val customSpec = root.optJSONObject("customThemeSpec")?.let(Phase4Preferences::decodeThemeSpec)
                val savedThemesArr = root.optJSONArray("savedCustomThemes") ?: JSONArray()
                val savedThemes = List(savedThemesArr.length()) { idx ->
                    val o = savedThemesArr.getJSONObject(idx)
                    SavedCustomTheme(
                        id = o.optString("id", "imported_$idx"),
                        spec = Phase4Preferences.decodeThemeSpec(o.getJSONObject("spec")),
                        createdAtMillis = o.optLong("createdAt", System.currentTimeMillis())
                    )
                }

                val phase4 = Phase4Settings(
                    schemaVersion = Phase4Settings.CURRENT_SCHEMA_VERSION,
                    themeMode = themeMode,
                    manualColorOverride = root.optBoolean("manualColorOverride", false),
                    customThemeSpec = customSpec ?: Phase4Settings().customThemeSpec,
                    savedCustomThemes = savedThemes,
                    appearance = root.optJSONObject("appearance")?.let(Phase4Preferences::decodeAppearance)
                        ?: Phase4Settings().appearance,
                    homeLayout = root.optJSONObject("homeLayout")?.let(Phase4Preferences::decodeHomeLayout)
                        ?: Phase4Settings().homeLayout,
                    dockAdvanced = root.optJSONObject("dockAdvanced")?.let(Phase4Preferences::decodeDockAdvanced)
                        ?: Phase4Settings().dockAdvanced,
                    motion = root.optJSONObject("motion")?.let(Phase4Preferences::decodeMotion)
                        ?: Phase4Settings().motion,
                    gestures = root.optJSONObject("gestures")?.let(Phase4Preferences::decodeGestures)
                        ?: Phase4Settings().gestures
                )

                val dockArr = root.optJSONArray("dockPackagesOrdered") ?: JSONArray()
                val dockList = List(dockArr.length()) { dockArr.optString(it) }.filter { it.isNotEmpty() }.take(5)

                val favArr = root.optJSONArray("favoritePackages") ?: JSONArray()
                val favSet = List(favArr.length()) { favArr.optString(it) }.filter { it.isNotEmpty() }.toSet()

                val widgetArr = root.optJSONArray("widgets") ?: JSONArray()
                val widgets = List(widgetArr.length()) { idx ->
                    val o = widgetArr.getJSONObject(idx)
                    val kind = BuiltInWidgetKind.entries.firstOrNull { it.name == o.optString("kind") }
                        ?: BuiltInWidgetKind.CLOCK_DIGITAL
                    LauncherWidgetConfig(
                        id = o.optString("id", "w_imp_$idx"),
                        kind = kind,
                        spanColumns = o.optInt("span", 2).coerceIn(1, 2),
                        heightDp = o.optInt("heightDp", kind.defaultHeightDp).coerceIn(88, 360),
                        bgOpacity = o.optDouble("bgOpacity", 0.72).toFloat().coerceIn(0.2f, 0.96f),
                        cornerRadiusDp = o.optInt("radiusDp", 22).coerceIn(8, 36),
                        paddingDp = o.optInt("paddingDp", 14).coerceIn(8, 28),
                        showSecondsOrSubtitle = o.optBoolean("subtitle", true),
                        use24Hour = o.optBoolean("use24h", true),
                        appWidgetId = -1, // Android AppWidget IDs are device-bound and cannot be transferred safely.
                        labelOverride = o.optString("label", "")
                    )
                }.filterNot { it.kind == BuiltInWidgetKind.APP_WIDGET }

                BackupPreview(
                    payload = BackupPayload(
                        schemaVersion = version,
                        exportedAtMillis = root.optLong("exportedAtMillis", 0L),
                        phase4 = phase4,
                        dockPackagesOrdered = dockList,
                        favoritePackages = favSet,
                        showDockLabels = root.optBoolean("showDockLabels", false),
                        widgets = widgets
                    ),
                    warning = warning
                )
            }
        }

    suspend fun exportThemeToUri(uri: Uri, spec: NexusThemeSpec): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val root = JSONObject().apply {
                    put("format", "nexus-theme")
                    put("schemaVersion", 1)
                    put("theme", Phase4Preferences.encodeThemeSpec(spec))
                }
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(root.toString(2).toByteArray(Charsets.UTF_8))
                } ?: error("Could not open destination file.")
            }
        }

    suspend fun importThemeFromUri(uri: Uri): Result<NexusThemeSpec> =
        withContext(Dispatchers.IO) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("Could not open theme file.")
                val root = JSONObject(raw)
                val specJson = root.optJSONObject("theme") ?: root
                if (!specJson.has("primary") && !specJson.has("background")) {
                    error("File is not a valid NEXUS theme JSON.")
                }
                Phase4Preferences.decodeThemeSpec(specJson)
            }
        }

    private fun encodeBackup(payload: BackupPayload): JSONObject = JSONObject().apply {
        put("format", "nexus-launcher-backup")
        put("schemaVersion", Phase4Settings.CURRENT_SCHEMA_VERSION)
        put("exportedAtMillis", payload.exportedAtMillis)
        put("themeMode", payload.phase4.themeMode.name)
        put("manualColorOverride", payload.phase4.manualColorOverride)
        put("customThemeSpec", Phase4Preferences.encodeThemeSpec(payload.phase4.customThemeSpec))
        put(
            "savedCustomThemes",
            JSONArray().apply {
                payload.phase4.savedCustomThemes.forEach { saved ->
                    put(
                        JSONObject().apply {
                            put("id", saved.id)
                            put("createdAt", saved.createdAtMillis)
                            put("spec", Phase4Preferences.encodeThemeSpec(saved.spec))
                        }
                    )
                }
            }
        )
        put("appearance", Phase4Preferences.encodeAppearance(payload.phase4.appearance))
        put("homeLayout", Phase4Preferences.encodeHomeLayout(payload.phase4.homeLayout))
        put("dockAdvanced", Phase4Preferences.encodeDockAdvanced(payload.phase4.dockAdvanced))
        put("motion", Phase4Preferences.encodeMotion(payload.phase4.motion))
        put("gestures", Phase4Preferences.encodeGestures(payload.phase4.gestures))
        put("dockPackagesOrdered", JSONArray(payload.dockPackagesOrdered))
        put("favoritePackages", JSONArray(payload.favoritePackages.toList()))
        put("showDockLabels", payload.showDockLabels)
        put(
            "widgets",
            JSONArray().apply {
                payload.widgets.forEach { w ->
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
                            put("label", w.labelOverride)
                        }
                    )
                }
            }
        )
    }
}
