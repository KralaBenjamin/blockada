package com.example.blockada

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class RuleStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("blockada_rules", Context.MODE_PRIVATE)

    fun getRules(): List<AppRule> {
        val raw = prefs.getString(KEY_RULES, "[]") ?: "[]"
        val array = JSONArray(raw)
        return buildList {
            for (index in 0 until array.length()) {
                add(array.getJSONObject(index).toRule())
            }
        }
    }

    fun findRule(packageName: String): AppRule? {
        return getRules().firstOrNull { it.enabled && it.packageName == packageName }
    }

    fun upsertRule(rule: AppRule) {
        val next = getRules()
            .filterNot { it.packageName == rule.packageName }
            .plus(rule)
            .sortedBy { it.label.lowercase() }
        save(next)
    }

    fun deleteRule(packageName: String) {
        save(getRules().filterNot { it.packageName == packageName })
    }

    fun isMonitoringEnabled(): Boolean = prefs.getBoolean(KEY_MONITORING, false)

    fun setMonitoringEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MONITORING, enabled).apply()
    }

    private fun save(rules: List<AppRule>) {
        val array = JSONArray()
        rules.forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY_RULES, array.toString()).apply()
    }

    private fun AppRule.toJson(): JSONObject {
        return JSONObject()
            .put("packageName", packageName)
            .put("label", label)
            .put("enabled", enabled)
            .put("blockEnabled", blockEnabled)
            .put("blockStartMinute", blockStartMinute)
            .put("blockEndMinute", blockEndMinute)
            .put("interruptEnabled", interruptEnabled)
            .put("waitSeconds", waitSeconds)
            .put("dailyLimitMinutes", dailyLimitMinutes)
            .put("maxSessionsPerDay", maxSessionsPerDay)
            .put("cooldownMinutes", cooldownMinutes)
            .put("blockBehavior", blockBehavior.name)
            .put("overrideLevel", overrideLevel.name)
    }

    private fun JSONObject.toRule(): AppRule {
        return AppRule(
            packageName = getString("packageName"),
            label = optString("label", getString("packageName")),
            enabled = optBoolean("enabled", true),
            blockEnabled = optBoolean("blockEnabled", false),
            blockStartMinute = optInt("blockStartMinute", 23 * 60),
            blockEndMinute = optInt("blockEndMinute", 8 * 60),
            interruptEnabled = optBoolean("interruptEnabled", true),
            waitSeconds = optInt("waitSeconds", 20),
            dailyLimitMinutes = optInt("dailyLimitMinutes", 30),
            maxSessionsPerDay = optInt("maxSessionsPerDay", 3),
            cooldownMinutes = optInt("cooldownMinutes", 0),
            blockBehavior = enumValueOfOrDefault(optString("blockBehavior"), BlockBehavior.COMBINED),
            overrideLevel = enumValueOfOrDefault(optString("overrideLevel"), OverrideLevel.NONE)
        )
    }

    private inline fun <reified T : Enum<T>> enumValueOfOrDefault(value: String, fallback: T): T {
        return runCatching { enumValueOf<T>(value) }.getOrDefault(fallback)
    }

    private companion object {
        const val KEY_RULES = "rules"
        const val KEY_MONITORING = "monitoring"
    }
}
