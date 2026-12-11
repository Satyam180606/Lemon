package com.example.lemon.service

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager

/**
 * Finds out which app is in front using Usage Access (UsageStatsManager) — no
 * Accessibility service involved. Each poll replays the last couple of seconds of
 * activity events; replaying is safe because the final state is whatever the
 * chronologically last event says.
 */
class ForegroundDetector {

    private var lastPollMs = 0L

    var current: String? = null
        private set

    fun poll(stats: UsageStatsManager, nowMs: Long, ignored: Set<String>): String? {
        val begin = if (lastPollMs == 0L) nowMs - INITIAL_LOOKBACK_MS else lastPollMs - OVERLAP_MS
        lastPollMs = nowMs

        val events = try {
            stats.queryEvents(begin, nowMs)
        } catch (e: Exception) {
            return current
        }

        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            when (event.eventType) {
                UsageEvents.Event.DEVICE_SHUTDOWN -> current = null
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    val pkg = event.packageName
                    if (pkg != null && pkg !in ignored) current = pkg
                }
                // ACTIVITY_STOPPED is deliberately not handled: inside one app it arrives
                // AFTER the next screen's RESUMED and would wrongly clear the foreground.
                UsageEvents.Event.ACTIVITY_PAUSED -> {
                    if (event.packageName == current) current = null
                }
            }
        }
        return current
    }

    private companion object {
        const val OVERLAP_MS = 2_000L
        const val INITIAL_LOOKBACK_MS = 6 * 60 * 60 * 1000L
    }
}
