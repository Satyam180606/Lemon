package com.example.lemon.service

/**
 * Turns irregular loop timings into whole seconds of usage.
 *
 * Call [consume] on every loop iteration with a monotonic clock reading and whether a
 * monitored app is currently being used. It returns how many whole seconds to add to the
 * shared budget. Time while not counting is never credited, and one huge gap (e.g. the
 * process being frozen) is clamped so it can't burn the whole budget at once.
 */
class TickAccumulator(private val maxGapMs: Long = 5_000L) {

    private var lastMs = -1L
    private var lastCounting = false
    private var carryMs = 0L

    fun consume(nowMs: Long, counting: Boolean): Int {
        val prevMs = lastMs
        val prevCounting = lastCounting
        lastMs = nowMs
        lastCounting = counting

        if (!counting) {
            carryMs = 0L
            return 0
        }
        if (!prevCounting || prevMs < 0L) return 0

        carryMs += (nowMs - prevMs).coerceIn(0L, maxGapMs)
        val seconds = (carryMs / 1000L).toInt()
        carryMs %= 1000L
        return seconds
    }
}
