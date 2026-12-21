package com.nexus.launcher.core.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

// Dedicated Phase 5 DataStore (preserves Phase 1–4 stores; never stores notification bodies).
private val Context.nexusPhase5Store by preferencesDataStore(name = "nexus_phase5_prefs")

class Phase5Preferences(private val context: Context) {
    private object Keys {
        val SCHEMA_VERSION = intPreferencesKey("schema_version")
        val MONITOR_REFRESH = stringPreferencesKey("monitor_refresh")
        val GROUP_NOTIFICATIONS = booleanPreferencesKey("group_notifications_by_app")
        val ENABLED_PLUGINS_JSON = stringPreferencesKey("enabled_plugin_ids_json")
        val AUTOMATION_RULES_JSON = stringPreferencesKey("automation_rules_json")
        val FLOATING_UTILS_JSON = stringPreferencesKey("floating_utilities_json")
        val PRIVACY_JSON = stringPreferencesKey("privacy_controls_json")
        val DESKTOP_AUTO_LAUNCH = booleanPreferencesKey("desktop_auto_launch")
    }

    val settings: Flow<Phase5Settings> = context.nexusPhase5Store.data
        .catch { err -> if (err is IOException) emit(emptyPreferences()) else throw err }
        .map { prefs ->
        val refreshName = prefs[Keys.MONITOR_REFRESH]
        val refresh = MonitorRefreshInterval.entries.firstOrNull { it.name == refreshName }
            ?: MonitorRefreshInterval.DEFAULT

        Phase5Settings(
            schemaVersion = prefs[Keys.SCHEMA_VERSION] ?: Phase5Settings.CURRENT_SCHEMA_VERSION,
            monitorRefresh = refresh,
            groupNotificationsByApp = prefs[Keys.GROUP_NOTIFICATIONS] ?: true,
            enabledPluginIds = decodeStringSet(prefs[Keys.ENABLED_PLUGINS_JSON])
                ?: Phase5Settings.DEFAULT_PLUGIN_IDS,
            automationRules = decodeAutomationRules(prefs[Keys.AUTOMATION_RULES_JSON])
                ?: defaultAutomationRules(),
            floatingUtilities = decodeFloatingUtils(prefs[Keys.FLOATING_UTILS_JSON])
                ?: FloatingUtilitiesConfig(),
            privacy = decodePrivacy(prefs[Keys.PRIVACY_JSON])
                ?: PrivacyControlsConfig(),
            desktopPresentationAutoLaunch = prefs[Keys.DESKTOP_AUTO_LAUNCH] ?: false
        )
    }

    suspend fun setMonitorRefresh(interval: MonitorRefreshInterval) {
        context.nexusPhase5Store.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = Phase5Settings.CURRENT_SCHEMA_VERSION
            prefs[Keys.MONITOR_REFRESH] = interval.name
        }
    }

    suspend fun setGroupNotificationsByApp(grouped: Boolean) {
        context.nexusPhase5Store.edit { prefs ->
            prefs[Keys.GROUP_NOTIFICATIONS] = grouped
        }
    }

    suspend fun setEnabledPluginIds(ids: Set<String>) {
        context.nexusPhase5Store.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = Phase5Settings.CURRENT_SCHEMA_VERSION
            prefs[Keys.ENABLED_PLUGINS_JSON] = JSONArray(ids.toList()).toString()
        }
    }

    suspend fun setAutomationRules(rules: List<AutomationRule>) {
        context.nexusPhase5Store.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = Phase5Settings.CURRENT_SCHEMA_VERSION
            prefs[Keys.AUTOMATION_RULES_JSON] = encodeAutomationRules(rules)
        }
    }

    suspend fun setFloatingUtilities(config: FloatingUtilitiesConfig) {
        context.nexusPhase5Store.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = Phase5Settings.CURRENT_SCHEMA_VERSION
            prefs[Keys.FLOATING_UTILS_JSON] = encodeFloatingUtils(config)
        }
    }

    suspend fun setPrivacyControls(privacy: PrivacyControlsConfig) {
        context.nexusPhase5Store.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = Phase5Settings.CURRENT_SCHEMA_VERSION
            prefs[Keys.PRIVACY_JSON] = encodePrivacy(privacy)
        }
    }

    suspend fun setDesktopAutoLaunch(enabled: Boolean) {
        context.nexusPhase5Store.edit { prefs ->
            prefs[Keys.DESKTOP_AUTO_LAUNCH] = enabled
        }
    }

    suspend fun resetToDefaults() {
        context.nexusPhase5Store.edit { it.clear() }
    }

    private fun decodeStringSet(raw: String?): Set<String>? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) {
                    val value = arr.optString(i)
                    if (value.isNotBlank()) add(value)
                }
            }
        }.getOrNull()
    }

    private fun encodeAutomationRules(rules: List<AutomationRule>): String =
        JSONArray().apply {
            rules.forEach { r ->
                put(
                    JSONObject().apply {
                        put("id", r.id)
                        put("name", r.name)
                        put("enabled", r.enabled)
                        put("priority", r.priority)
                        put("triggerType", r.triggerType.name)
                        put("startHour", r.startHour)
                        put("endHour", r.endHour)
                        put("batteryThresholdPercent", r.batteryThresholdPercent)
                        put("actionType", r.actionType.name)
                        put("actionParam", r.actionParam)
                    }
                )
            }
        }.toString()

    private fun decodeAutomationRules(raw: String?): List<AutomationRule>? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                AutomationRule(
                    id = o.optString("id", "rule_$i"),
                    name = o.optString("name", "Rule ${i + 1}"),
                    enabled = o.optBoolean("enabled", false),
                    priority = o.optInt("priority", 10).coerceIn(1, 100),
                    triggerType = AutomationTriggerType.entries.firstOrNull {
                        it.name == o.optString("triggerType")
                    } ?: AutomationTriggerType.TIME_WINDOW,
                    startHour = o.optInt("startHour", 22).coerceIn(0, 23),
                    endHour = o.optInt("endHour", 6).coerceIn(0, 23),
                    batteryThresholdPercent = o.optInt("batteryThresholdPercent", 20).coerceIn(5, 80),
                    actionType = AutomationActionType.entries.firstOrNull {
                        it.name == o.optString("actionType")
                    } ?: AutomationActionType.SET_THEME_MODE,
                    actionParam = o.optString("actionParam", "")
                )
            }
        }.getOrNull()
    }

    private fun encodeFloatingUtils(c: FloatingUtilitiesConfig): String = JSONObject().apply {
        put("miniPlayerEnabled", c.miniPlayerEnabled)
        put("searchShortcutEnabled", c.searchShortcutEnabled)
        put("quickSettingsShortcutEnabled", c.quickSettingsShortcutEnabled)
        put("clockOverlayEnabled", c.clockOverlayEnabled)
        put("quickActionsEnabled", c.quickActionsEnabled)
        put("compactMode", c.compactMode)
        put("quickActionIds", JSONArray(c.quickActionIds))
    }.toString()

    private fun decodeFloatingUtils(raw: String?): FloatingUtilitiesConfig? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val o = JSONObject(raw)
            val idsArr = o.optJSONArray("quickActionIds")
            val ids = if (idsArr != null) {
                List(idsArr.length()) { idsArr.optString(it) }.filter { it.isNotBlank() }
            } else {
                FloatingUtilitiesConfig().quickActionIds
            }
            FloatingUtilitiesConfig(
                miniPlayerEnabled = o.optBoolean("miniPlayerEnabled", true),
                searchShortcutEnabled = o.optBoolean("searchShortcutEnabled", false),
                quickSettingsShortcutEnabled = o.optBoolean("quickSettingsShortcutEnabled", false),
                clockOverlayEnabled = o.optBoolean("clockOverlayEnabled", false),
                quickActionsEnabled = o.optBoolean("quickActionsEnabled", true),
                compactMode = o.optBoolean("compactMode", false),
                quickActionIds = ids.ifEmpty { FloatingUtilitiesConfig().quickActionIds }
            )
        }.getOrNull()
    }

    private fun encodePrivacy(p: PrivacyControlsConfig): String = JSONObject().apply {
        put("notificationsEnabled", p.notificationsEnabled)
        put("redactSensitiveContent", p.redactSensitiveContent)
        put("mediaCenterEnabled", p.mediaCenterEnabled)
        put("contactsSearchEnabled", p.contactsSearchEnabled)
        put("desktopModeEnabled", p.desktopModeEnabled)
        put("automationEnabled", p.automationEnabled)
    }.toString()

    private fun decodePrivacy(raw: String?): PrivacyControlsConfig? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val o = JSONObject(raw)
            PrivacyControlsConfig(
                notificationsEnabled = o.optBoolean("notificationsEnabled", false),
                redactSensitiveContent = o.optBoolean("redactSensitiveContent", true),
                mediaCenterEnabled = o.optBoolean("mediaCenterEnabled", true),
                contactsSearchEnabled = o.optBoolean("contactsSearchEnabled", false),
                desktopModeEnabled = o.optBoolean("desktopModeEnabled", true),
                automationEnabled = o.optBoolean("automationEnabled", false)
            )
        }.getOrNull()
    }
}
