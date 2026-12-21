package com.nexus.launcher.core.common

import com.nexus.launcher.core.data.LaunchableApp
import java.text.Normalizer
import java.util.regex.Pattern

object SearchMatcher {
    private val DIACRITICS_PATTERN = Pattern.compile("\\p{InCombiningDiacriticalMarks}+")

    /**
     * Normalizes text for case-insensitive and Vietnamese diacritic-insensitive matching.
     * Example: "Cài đặt hệ thống" -> "cai dat he thong", "Đường dẫn" -> "duong dan"
     */
    fun normalize(input: String): String {
        if (input.isEmpty()) return ""
        val decomposed = Normalizer.normalize(input, Normalizer.Form.NFD)
        return DIACRITICS_PATTERN.matcher(decomposed)
            .replaceAll("")
            .replace('đ', 'd')
            .replace('Đ', 'D')
            .lowercase()
            .trim()
    }

    fun filterAndRank(
        apps: List<LaunchableApp>,
        query: String,
        favorites: Set<String>
    ): List<LaunchableApp> {
        val normalizedQuery = normalize(query)
        if (normalizedQuery.isEmpty()) return apps

        return apps.mapNotNull { app ->
            val normLabel = normalize(app.label)
            val normPackage = normalize(app.packageName)
            val normCategory = normalize(app.categoryLabel)

            val score = when {
                normLabel == normalizedQuery -> 100
                normLabel.startsWith(normalizedQuery) -> 85
                normLabel.split(' ', '-', '_').any { it.startsWith(normalizedQuery) } -> 72
                normLabel.contains(normalizedQuery) -> 56
                normCategory.contains(normalizedQuery) -> 32
                normPackage.contains(normalizedQuery) -> 20
                else -> return@mapNotNull null
            }
            val favBonus = if (app.packageName in favorites) 8 else 0
            app to (score + favBonus)
        }
            .sortedWith(compareByDescending<Pair<LaunchableApp, Int>> { it.second }.thenBy { it.first.label.lowercase() })
            .map { it.first }
    }

    fun buildSuggestions(
        apps: List<LaunchableApp>,
        query: String,
        recentSearches: List<String>,
        limit: Int = 5
    ): List<String> {
        val normalizedQuery = normalize(query)
        if (normalizedQuery.isEmpty()) {
            return recentSearches.take(limit)
        }
        val fromRecent = recentSearches.filter { normalize(it).contains(normalizedQuery) }
        val fromApps = filterAndRank(apps, query, emptySet()).map { it.label }
        return (fromRecent + fromApps).distinct().take(limit)
    }
}
