package com.vodavodochka.osucore.slider

import android.graphics.Path as AndroidPath
import android.graphics.PathMeasure as AndroidPathMeasure
import kotlin.math.abs
import kotlin.math.min


class SliderCurve(val type: CurveType, val points: List<Vec2>) {
    companion object {
        fun parse(head: Vec2, curve: String): SliderCurve? {
            val parts = curve.trim().split('|')
            val type = when (parts[0]) {
                "L" -> CurveType.Linear
                "P" -> CurveType.PerfectCircle
                "B" -> CurveType.Bezier
                "C" -> CurveType.Catmull
                else -> return null
            }
            val points = arrayListOf(head)
            for (s in parts.drop(1)) {
                val xy = s.split(':')
                if (xy.size != 2) return null
                val x = xy[0].toDoubleOrNull() ?: return null
                val y = xy[1].toDoubleOrNull() ?: return null
                points += Vec2(x, y)
            }
            return SliderCurve(type, points)
        }
    }
}


class SliderPath(curve: SliderCurve, val expectedLength: Double) {
    val points: List<Vec2>
    val androidPath: AndroidPath
    val pathMeasure: AndroidPathMeasure

    private val cumulative: DoubleArray

    val length: Double get() = cumulative.last()

    init {
        val pts = ArrayList<Vec2>()
        for (segment in splitAtRedPoints(curve.points)) {
            if (segment.size < 2) continue
            for (v in PathApproximator.approximate(curve.type, segment)) {
                if (pts.isEmpty() || pts.last().distanceTo(v) > 1e-6) pts += v
            }
        }
        if (pts.isEmpty()) pts += curve.points.first()

        val cum = ArrayList<Double>()
        cum += 0.0
        for (i in 1 until pts.size) cum += cum.last() + pts[i].distanceTo(pts[i - 1])
        val calculated = cum.last()

        val cp = curve.points
        val stableNoExtend =
            cp.size >= 2 && cp.last() == cp[cp.size - 2] && expectedLength > calculated

        if (expectedLength <= 0.0) {
            val first = pts.first()
            pts.clear(); pts += first
            cum.clear(); cum += 0.0
        } else if (pts.size >= 2 && !stableNoExtend && abs(calculated - expectedLength) > 1e-9) {
            if (calculated > expectedLength) {
                while (pts.size > 2 && cum[cum.size - 2] >= expectedLength) {
                    pts.removeAt(pts.lastIndex)
                    cum.removeAt(cum.lastIndex)
                }
            }
            val m = pts.lastIndex
            val seg = pts[m] - pts[m - 1]
            val segLen = seg.length()
            if (segLen > 1e-9) {
                val dir = seg * (1.0 / segLen)
                pts[m] = pts[m - 1] + dir * (expectedLength - cum[m - 1])
            }
            cum[m] = expectedLength
        }

        points = pts
        cumulative = cum.toDoubleArray()

        //calculate path once per slider object call not every frame
        androidPath = AndroidPath().apply {
            if (points.isNotEmpty()) {
                moveTo(points[0].x.toFloat(), points[0].y.toFloat())
                for (i in 1 until points.size) {
                    lineTo(points[i].x.toFloat(), points[i].y.toFloat())
                }
            }
        }
        pathMeasure = AndroidPathMeasure(androidPath, false)
    }

    //fill segment on each slider slide
    fun fillSegmentPath(startProgress: Double, endProgress: Double, dstPath: AndroidPath): Boolean {
        dstPath.rewind()
        if (startProgress >= endProgress || expectedLength <= 0.0) return false
        val len = pathMeasure.length
        return pathMeasure.getSegment((startProgress * len).toFloat(), (endProgress * len).toFloat(), dstPath, true)
    }

    fun positionAt(progress: Double): Vec2 {
        if (points.size == 1) return points[0]
        val d = progress.coerceIn(0.0, 1.0) * expectedLength
        if (d >= cumulative.last()) return points.last()

        var i = cumulative.binarySearch(d)
        if (i >= 0) return points[i]
        i = -i - 2                      // сегмент [i, i + 1], в котором лежит d
        val segLength = cumulative[i + 1] - cumulative[i]
        val f = if (segLength > 0) (d - cumulative[i]) / segLength else 0.0
        return points[i] + (points[i + 1] - points[i]) * f
    }


    fun ballPosition(slides: Int, duration: Double, timeSinceStart: Double): Vec2 {
        val n = slides.coerceAtLeast(1)
        if (duration <= 0.0) return positionAt(0.0)
        val spanDuration = duration / n
        val t = timeSinceStart.coerceIn(0.0, duration)
        val span = min((t / spanDuration).toInt(), n - 1)
        var p = (t - span * spanDuration) / spanDuration
        if (span % 2 == 1) p = 1.0 - p      // нечётные проходы идут в обратную сторону
        return positionAt(p)
    }

//    fun subPath(startProgress: Double, endProgress: Double): List<Vec2> {
//        val p1 = startProgress.coerceIn(0.0, 1.0)
//        val p2 = endProgress.coerceIn(0.0, 1.0)
//        if (p1 >= p2) return listOf(positionAt(p1))
//        if (points.size <= 1 || expectedLength <= 0.0) return points
//
//        val d1 = p1 * expectedLength
//        val d2 = p2 * expectedLength
//
//        val startPos = positionAt(p1)
//        val endPos = positionAt(p2)
//
//        val result = ArrayList<Vec2>()
//        result.add(startPos)
//
//        for (i in points.indices) {
//            val dist = cumulative.getOrElse(i) { 0.0 }
//            if (dist > d1 && dist < d2) {
//                if (result.last().distanceTo(points[i]) > 1e-4) {
//                    result.add(points[i])
//                }
//            }
//        }
//
//        if (result.last().distanceTo(endPos) > 1e-4) {
//            result.add(endPos)
//        }
//
//        return result
//    }

    private companion object {
        fun splitAtRedPoints(points: List<Vec2>): List<List<Vec2>> {
            val segments = ArrayList<List<Vec2>>()
            var start = 0
            for (i in 1 until points.size) {
                if (points[i] == points[i - 1]) {
                    segments += points.subList(start, i)
                    start = i
                }
            }
            segments += points.subList(start, points.size)
            return segments
        }
    }
}

fun sliderDuration(length: Double, slides: Int, sliderMultiplier: Double, sv: Double, beatLength: Double): Double =
    length * slides / (100.0 * sliderMultiplier * sv) * beatLength