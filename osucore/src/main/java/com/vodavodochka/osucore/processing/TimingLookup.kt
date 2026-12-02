package com.vodavodochka.osucore.processing

import com.vodavodochka.osucore.beatmap.models.TimingPoint


class TimingLookup(timingPoints: List<TimingPoint>) {

    private val redTimes: DoubleArray
    private val redBeatLengths: DoubleArray

    private val speedTimes: DoubleArray
    private val speedValues: DoubleArray

    init {
        val sorted = timingPoints.sortedWith(
            compareBy<TimingPoint> { it.time }.thenBy { !it.uninherited }
        )

        val reds = sorted.filter { it.uninherited }
        redTimes = DoubleArray(reds.size) { reds[it].time }
        redBeatLengths = DoubleArray(reds.size) {
            reds[it].beatLength.takeIf { bl -> bl > 0 } ?: DEFAULT_BEAT_LENGTH
        }

        speedTimes = DoubleArray(sorted.size) { sorted[it].time }
        speedValues = DoubleArray(sorted.size) {
            val p = sorted[it]
            if (!p.uninherited && p.beatLength < 0) {
                (-100.0 / p.beatLength).coerceIn(MIN_SV, MAX_SV)
            } else {
                1.0
            }
        }
    }

    fun beatLengthAt(t: Double): Double {
        if (redTimes.isEmpty()) return DEFAULT_BEAT_LENGTH
        val i = lastIndexAtOrBefore(redTimes, t)
        return if (i < 0) redBeatLengths[0] else redBeatLengths[i]
    }

    fun svAt(t: Double): Double {
        val i = lastIndexAtOrBefore(speedTimes, t)
        return if (i < 0) 1.0 else speedValues[i]
    }

    private fun lastIndexAtOrBefore(times: DoubleArray, t: Double): Int {
        var lo = 0
        var hi = times.size - 1
        var answer = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (times[mid] <= t) {
                answer = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return answer
    }

    private companion object {
        const val DEFAULT_BEAT_LENGTH = 1000.0
        const val MIN_SV = 0.1
        const val MAX_SV = 10.0
    }
}