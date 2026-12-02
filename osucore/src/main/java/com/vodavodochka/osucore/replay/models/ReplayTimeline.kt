package com.vodavodochka.osucore.replay.models

import com.vodavodochka.osucore.slider.Vec2

class ReplayTimeline(frames: List<ReplayFrame>) {
    private val frames = frames.toList()
    private val times = DoubleArray(this.frames.size)

    val startTime: Double?
        get() = times.firstOrNull()

    val endTime: Double?
        get() = times.lastOrNull()

    init {
        var time = 0.0
        for (i in this.frames.indices) {
            val delta = this.frames[i].deltaTime
            time += delta
            times[i] = time
        }
    }

    fun cursorAt(time: Double): Vec2? {
        val index = frameIndexAtOrBefore(time) ?: return null
        val current = frames[index]

        if (time <= times.first() || index == frames.lastIndex) {
            return current.position()
        }

        val next = frames[index + 1]
        val span = times[index + 1] - times[index]
        if (span <= 0.0) {
            return next.position()
        }

        val progress = ((time - times[index]) / span).coerceIn(0.0, 1.0)
        val from = current.position()
        val to = next.position()
        return from + (to - from) * progress
    }

    fun keysAt(time: Double): Int? {
        val index = frameIndexAtOrBefore(time) ?: return null
        return frames[index].keys
    }

    fun positionsBetween(startTime: Double, endTime: Double): List<Vec2> {
        val start = cursorAt(startTime) ?: return emptyList()
        val result = ArrayList<Vec2>()
        result.add(start)

        if (endTime == startTime) {
            return result
        }

        var index = firstFrameAfter(startTime)
        while (index < frames.size && times[index] < endTime) {
            result.add(frames[index].position())
            index++
        }

        cursorAt(endTime)?.let(result::add)
        return result
    }

    private fun frameIndexAtOrBefore(time: Double): Int? {
        if (frames.isEmpty()) return null

        val after = firstFrameAfter(time)
        return (after - 1).coerceAtLeast(0)
    }

    private fun firstFrameAfter(time: Double): Int {
        var low = 0
        var high = times.size

        while (low < high) {
            val middle = (low + high) ushr 1
            if (times[middle] <= time) {
                low = middle + 1
            } else {
                high = middle
            }
        }

        return low
    }

    private fun ReplayFrame.position() = Vec2(x.toDouble(), y.toDouble())
}
