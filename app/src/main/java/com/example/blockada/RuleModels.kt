package com.example.blockada

import java.time.LocalTime

enum class BlockBehavior {
    OVERLAY,
    LEAVE_APP,
    COMBINED
}

enum class OverrideLevel {
    NONE,
    WAIT,
    WAIT_AND_REASON
}

data class AppRule(
    val packageName: String,
    val label: String,
    val enabled: Boolean = true,
    val blockEnabled: Boolean = false,
    val blockStartMinute: Int = 23 * 60,
    val blockEndMinute: Int = 8 * 60,
    val interruptEnabled: Boolean = true,
    val waitSeconds: Int = 20,
    val dailyLimitMinutes: Int = 30,
    val maxSessionsPerDay: Int = 3,
    val cooldownMinutes: Int = 0,
    val blockBehavior: BlockBehavior = BlockBehavior.COMBINED,
    val overrideLevel: OverrideLevel = OverrideLevel.NONE
) {
    fun blockWindowLabel(): String {
        return "${blockStartMinute.toClockText()}-${blockEndMinute.toClockText()}"
    }
}

sealed interface RuleDecision {
    data object Allow : RuleDecision
    data class Interrupt(val rule: AppRule, val message: String) : RuleDecision
    data class Block(val rule: AppRule, val reason: String, val canOverride: Boolean) : RuleDecision
}

fun Int.toClockText(): String {
    val normalized = ((this % (24 * 60)) + (24 * 60)) % (24 * 60)
    val hour = normalized / 60
    val minute = normalized % 60
    return "%02d:%02d".format(hour, minute)
}

fun LocalTime.toMinuteOfDay(): Int = hour * 60 + minute
