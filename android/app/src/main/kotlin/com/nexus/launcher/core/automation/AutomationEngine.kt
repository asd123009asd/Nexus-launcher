package com.nexus.launcher.core.automation

import com.nexus.launcher.core.data.AutomationConflict
import com.nexus.launcher.core.data.AutomationEvaluation
import com.nexus.launcher.core.data.AutomationRule
import com.nexus.launcher.core.data.AutomationTriggerType
import java.time.LocalDateTime

/**
 * Battery-friendly, deterministic launcher Automation Engine.
 * - Evaluates only on resume, clock ticks, and battery updates (no wake locks or background daemons).
 * - Resolves conflicts explicitly by rule priority (higher priority wins).
 * - Supports dry-run preview before applying any rule.
 * - Only modifies launcher-internal preferences (never system settings without consent).
 */
class AutomationEngine {
    fun evaluate(
        rules: List<AutomationRule>,
        now: LocalDateTime,
        batteryPercent: Int,
        isCharging: Boolean,
        includeDisabledForPreview: Boolean = false
    ): AutomationEvaluation {
        val candidates = if (includeDisabledForPreview) rules else rules.filter { it.enabled }
        val matched = candidates.filter { rule -> matches(rule, now, batteryPercent, isCharging) }

        if (matched.isEmpty()) {
            return AutomationEvaluation(
                summary = if (candidates.isEmpty()) {
                    "No enabled automation rules."
                } else {
                    "No rules match the current time (${now.hour}:00) or battery ($batteryPercent%)."
                }
            )
        }

        val grouped = matched.groupBy { it.actionType }
        val winners = mutableListOf<AutomationRule>()
        val conflicts = mutableListOf<AutomationConflict>()

        grouped.forEach { (actionType, group) ->
            val sorted = group.sortedWith(
                compareByDescending<AutomationRule> { it.priority }.thenBy { it.name }
            )
            val winner = sorted.first()
            winners += winner
            if (sorted.size > 1) {
                conflicts += AutomationConflict(
                    actionType = actionType,
                    winnerRuleName = winner.name,
                    overriddenRuleNames = sorted.drop(1).map { it.name }
                )
            }
        }

        val summary = buildString {
            append("${winners.size} rule(s) active")
            if (conflicts.isNotEmpty()) {
                append(" · ${conflicts.size} conflict(s) resolved by priority")
            }
        }

        return AutomationEvaluation(
            matchedRules = matched,
            winningRules = winners,
            conflicts = conflicts,
            summary = summary
        )
    }

    private fun matches(
        rule: AutomationRule,
        now: LocalDateTime,
        batteryPercent: Int,
        isCharging: Boolean
    ): Boolean = when (rule.triggerType) {
        AutomationTriggerType.TIME_WINDOW -> isHourInWindow(now.hour, rule.startHour, rule.endHour)
        AutomationTriggerType.LOW_BATTERY -> !isCharging && batteryPercent in 1..rule.batteryThresholdPercent
    }

    private fun isHourInWindow(hour: Int, start: Int, end: Int): Boolean {
        val h = hour.coerceIn(0, 23)
        val s = start.coerceIn(0, 23)
        val e = end.coerceIn(0, 23)
        return if (s <= e) h in s..e else (h >= s || h <= e)
    }
}
