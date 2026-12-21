package com.nexus.launcher.core.data

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.nexus.launcher.core.common.SearchMatcher

/**
 * Modular local-only Smart Search engine.
 * Combines:
 * - Installed applications (reuses Phase 2 Vietnamese diacritic-insensitive SearchMatcher)
 * - Launcher settings & sections
 * - Configurable quick shortcuts
 * - Recent queries
 * - Device contacts ONLY when READ_CONTACTS is granted AND user enables Contacts search
 *
 * Zero private data ever leaves the device.
 */
class SmartSearchRepository(private val context: Context) {

    data class LocalShortcut(val id: String, val title: String, val subtitle: String, val keywords: String)

    val builtInShortcuts: List<LocalShortcut> = listOf(
        LocalShortcut("open_monitor", "System Monitor", "Live RAM, storage, battery & CPU info", "ram memory storage battery cpu kernel hardware"),
        LocalShortcut("open_notifications", "Notification Center", "Grouped local notifications & privacy controls", "alerts messages notifications inbox"),
        LocalShortcut("open_media", "Media Center", "Active playback session & mini-player", "music audio spotify play pause track"),
        LocalShortcut("open_desktop", "Desktop Mode", "External display shell & keyboard layout", "hdmi monitor external display presentation mouse keyboard"),
        LocalShortcut("open_control_center", "Control Center", "Quick settings, brightness & volume", "wifi bluetooth airplane rotation dark"),
        LocalShortcut("open_wallpapers", "Wallpaper Engine", "AMOLED presets, Photo Picker & palette", "wallpaper photo background theme colors"),
        LocalShortcut("open_settings", "Settings Center", "Themes, appearance, layout, plugins & automation", "settings customize theme backup plugins automation privacy")
    )

    val settingsEntries: List<LocalShortcut> = listOf(
        LocalShortcut("settings:themes", "Theme Gallery", "6 modes, 7 presets, HEX/RGB editor", "theme dark amoled light color palette hex rgb"),
        LocalShortcut("settings:appearance", "Appearance Editor", "Opacity, blur, radius, borders & typography", "blur glass opacity corner border shadow font"),
        LocalShortcut("settings:home", "Home Layout Editor", "Grid columns, rows, spacing & dock position", "grid columns rows icon layout spacing"),
        LocalShortcut("settings:dock", "Dock Editor", "5 presets, height, blur & bounce animation", "dock preset minimal glass height"),
        LocalShortcut("settings:animation", "Animation Engine", "Motion presets, spring physics & reduced motion", "animation spring duration speed motion"),
        LocalShortcut("settings:gestures", "Gesture Editor", "Swipes, double-tap, long-press & edge guard", "gesture swipe tap long press"),
        LocalShortcut("settings:plugins", "Plugin Modules", "Built-in extension lifecycle & validation", "plugin extension module lifecycle"),
        LocalShortcut("settings:automation", "Automation Rules", "Schedules, low-battery rules & preview", "automation schedule rule battery night"),
        LocalShortcut("settings:utilities", "Floating Utilities", "Mini-player, clock overlay & quick actions", "floating utility overlay mini player clock"),
        LocalShortcut("settings:privacy", "Privacy & Permissions", "Opt-in toggles for contacts, notifications & media", "privacy permission contacts listener"),
        LocalShortcut("settings:diagnostics", "Device Diagnostics", "ColorOS version, SDK, permissions & battery guide", "diagnostics coloros oppo sdk build version battery auto-start troubleshoot"),
        LocalShortcut("settings:backup", "Backup & Restore", "SAF JSON export/import & reset defaults", "backup restore json export import reset")
    )

    fun hasContactsPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    fun search(
        query: String,
        apps: List<LaunchableApp>,
        favorites: Set<String>,
        recentSearches: List<String>,
        includeContacts: Boolean,
        maxResults: Int = 20
    ): List<SmartSearchResult> {
        val normQuery = SearchMatcher.normalize(query)
        if (normQuery.isEmpty()) {
            return recentSearches.take(5).mapIndexed { idx, q ->
                SmartSearchResult(
                    id = "recent_$idx",
                    kind = SmartSearchKind.RECENT,
                    title = q,
                    subtitle = "Recent search",
                    targetId = q,
                    score = 50 - idx
                )
            }
        }

        val results = mutableListOf<SmartSearchResult>()

        // 1. Shortcuts
        builtInShortcuts.forEach { s ->
            val score = scoreText(normQuery, s.title, s.keywords, base = 90)
            if (score > 0) {
                results += SmartSearchResult(
                    id = "sc_${s.id}",
                    kind = SmartSearchKind.SHORTCUT,
                    title = s.title,
                    subtitle = s.subtitle,
                    targetId = s.id,
                    score = score
                )
            }
        }

        // 2. Local launcher settings
        settingsEntries.forEach { s ->
            val score = scoreText(normQuery, s.title, s.keywords, base = 82)
            if (score > 0) {
                results += SmartSearchResult(
                    id = "st_${s.id}",
                    kind = SmartSearchKind.SETTING,
                    title = s.title,
                    subtitle = s.subtitle,
                    targetId = s.id,
                    score = score
                )
            }
        }

        // 3. Apps (reusing SearchMatcher)
        val matchedApps = SearchMatcher.filterAndRank(apps, query, favorites).take(8)
        matchedApps.forEachIndexed { idx, app ->
            results += SmartSearchResult(
                id = "app_${app.packageName}",
                kind = SmartSearchKind.APP,
                title = app.label,
                subtitle = app.categoryLabel,
                targetId = app.packageName,
                score = 95 - idx
            )
        }

        // 4. Contacts (strictly opt-in + runtime permission required, local-only)
        if (includeContacts && hasContactsPermission() && normQuery.length >= 2) {
            queryLocalContacts(normQuery, limit = 5).forEach { results += it }
        }

        return results.sortedByDescending { it.score }.take(maxResults)
    }

    fun openContactOrDial(lookupKeyOrNumber: String): Boolean {
        if (lookupKeyOrNumber.isBlank()) return false
        return runCatching {
            val intent = if (lookupKeyOrNumber.startsWith("tel:")) {
                Intent(Intent.ACTION_DIAL, Uri.parse(lookupKeyOrNumber))
            } else {
                Intent(Intent.ACTION_VIEW, Uri.parse(lookupKeyOrNumber))
            }.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun queryLocalContacts(normQuery: String, limit: Int): List<SmartSearchResult> =
        runCatching {
            val out = mutableListOf<SmartSearchResult>()
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY
            )
            val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
            val args = arrayOf("%$normQuery%")
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                selection,
                args,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val nameCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext() && out.size < limit) {
                    val name = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                    val num = if (numCol >= 0) cursor.getString(numCol).orEmpty() else ""
                    if (name.isBlank()) continue
                    val normName = SearchMatcher.normalize(name)
                    if (!normName.contains(normQuery)) continue
                    out += SmartSearchResult(
                        id = "ct_${out.size}_$name",
                        kind = SmartSearchKind.CONTACT,
                        title = name,
                        subtitle = if (num.isNotBlank()) num else "Contact",
                        targetId = if (num.isNotBlank()) "tel:$num" else "",
                        score = if (normName.startsWith(normQuery)) 78 else 64
                    )
                }
            }
            out
        }.getOrDefault(emptyList())

    private fun scoreText(normQuery: String, title: String, keywords: String, base: Int): Int {
        val normTitle = SearchMatcher.normalize(title)
        val normKeywords = SearchMatcher.normalize(keywords)
        return when {
            normTitle == normQuery -> base + 12
            normTitle.startsWith(normQuery) -> base + 6
            normTitle.contains(normQuery) -> base
            normKeywords.contains(normQuery) -> base - 16
            else -> 0
        }
    }
}
