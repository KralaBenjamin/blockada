package com.example.blockada

import android.content.Context
import java.time.LocalDate

class SessionManager(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("blockada_sessions", Context.MODE_PRIVATE)

    private var activeSession: ActiveSession? = null
    private val openedToday = mutableMapOf<String, DayCounters>()

    fun isAllowed(packageName: String, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val session = activeSession ?: return false
        return session.packageName == packageName && nowMillis < session.endsAtMillis
    }

    fun remainingSessionMillis(packageName: String, nowMillis: Long = System.currentTimeMillis()): Long {
        val session = activeSession ?: return 0L
        if (session.packageName != packageName) return 0L
        return (session.endsAtMillis - nowMillis).coerceAtLeast(0L)
    }

    fun startSession(packageName: String, durationMinutes: Int, nowMillis: Long = System.currentTimeMillis()) {
        val durationMillis = durationMinutes * 60_000L
        activeSession = ActiveSession(packageName, nowMillis, nowMillis + durationMillis, durationMillis)
        val counters = countersFor(packageName)
        counters.sessions += 1
        counters.usedMillis += durationMillis
        saveCounters(packageName, counters)
    }

    fun clearExpired(nowMillis: Long = System.currentTimeMillis()) {
        val session = activeSession ?: return
        if (nowMillis >= session.endsAtMillis) {
            activeSession = null
        }
    }

    fun counters(packageName: String): DayCounters = countersFor(packageName)

    private fun countersFor(packageName: String): DayCounters {
        val today = LocalDate.now().toString()
        openedToday[packageName]?.let {
            if (it.day == today) return it
        }
        val day = prefs.getString("$packageName.day", today) ?: today
        val counters = if (day == today) {
            DayCounters(
                day = day,
                usedMillis = prefs.getLong("$packageName.usedMillis", 0L),
                sessions = prefs.getInt("$packageName.sessions", 0)
            )
        } else {
            DayCounters(day = today)
        }
        openedToday[packageName] = counters
        return counters
    }

    private fun saveCounters(packageName: String, counters: DayCounters) {
        prefs.edit()
            .putString("$packageName.day", counters.day)
            .putLong("$packageName.usedMillis", counters.usedMillis)
            .putInt("$packageName.sessions", counters.sessions)
            .apply()
    }

    data class DayCounters(
        val day: String,
        var usedMillis: Long = 0L,
        var sessions: Int = 0
    )

    private data class ActiveSession(
        val packageName: String,
        val startedAtMillis: Long,
        val endsAtMillis: Long,
        val allowedDurationMillis: Long
    )
}
