package com.example.blockada

import java.time.LocalTime

class RuleEngine {
    fun decide(
        packageName: String,
        rule: AppRule?,
        sessionManager: SessionManager,
        now: LocalTime = LocalTime.now(),
        nowMillis: Long = System.currentTimeMillis()
    ): RuleDecision {
        if (rule == null || !rule.enabled || rule.packageName != packageName) {
            return RuleDecision.Allow
        }

        sessionManager.clearExpired(nowMillis)
        if (sessionManager.isAllowed(packageName, nowMillis)) {
            return RuleDecision.Allow
        }

        if (rule.blockEnabled && isInBlockWindow(now.toMinuteOfDay(), rule.blockStartMinute, rule.blockEndMinute)) {
            return RuleDecision.Block(
                rule = rule,
                reason = "${rule.label} ist gerade gesperrt (${rule.blockWindowLabel()}).",
                canOverride = rule.overrideLevel != OverrideLevel.NONE
            )
        }

        val counters = sessionManager.counters(packageName)
        if (rule.dailyLimitMinutes > 0 && counters.usedMillis >= rule.dailyLimitMinutes * 60_000L) {
            return RuleDecision.Block(
                rule = rule,
                reason = "Tageslimit fuer ${rule.label} erreicht.",
                canOverride = rule.overrideLevel != OverrideLevel.NONE
            )
        }

        if (rule.maxSessionsPerDay > 0 && counters.sessions >= rule.maxSessionsPerDay) {
            return RuleDecision.Block(
                rule = rule,
                reason = "Maximale Sessions fuer ${rule.label} erreicht.",
                canOverride = rule.overrideLevel != OverrideLevel.NONE
            )
        }

        if (rule.interruptEnabled) {
            return RuleDecision.Interrupt(rule, MESSAGES.random())
        }

        return RuleDecision.Allow
    }

    private fun isInBlockWindow(nowMinute: Int, startMinute: Int, endMinute: Int): Boolean {
        if (startMinute == endMinute) return true
        return if (startMinute < endMinute) {
            nowMinute in startMinute until endMinute
        } else {
            nowMinute >= startMinute || nowMinute < endMinute
        }
    }

    private companion object {
        val MESSAGES = listOf(
            "Autopilot pausiert.",
            "Du entscheidest gleich.",
            "Kurz raus aus dem Reflex.",
            "Erst Abstand, dann Entscheidung.",
            "Willst du das gerade wirklich?"
        )
    }
}
