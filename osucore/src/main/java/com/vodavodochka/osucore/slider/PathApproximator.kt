package com.vodavodochka.osucore.slider

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

enum class CurveType { Linear, PerfectCircle, Bezier, Catmull }

/**
 * Превращает один сегмент кривой (список контрольных точек) в ломаную.
 * Сегмент это участок между "красными точками" (см. SliderPath).
 */
object PathApproximator {
    private const val ARC_TOLERANCE = 0.1
    private const val BEZIER_STEP = 2.0
    private const val CATMULL_DETAIL = 50

    fun approximate(type: CurveType, segment: List<Vec2>): List<Vec2> = when (type) {
        CurveType.Linear -> segment
        CurveType.PerfectCircle -> when {
            // Дуга по трём точкам. Если точек не 3, stable рисует Безье.
            segment.size != 3 -> bezier(segment)
            // Если три точки на одной прямой, окружности нет. Stable рисует прямую.
            isCollinear(segment[0], segment[1], segment[2]) -> segment
            else -> circularArc(segment[0], segment[1], segment[2])
        }
        CurveType.Bezier -> bezier(segment)
        CurveType.Catmull -> catmull(segment)
    }

    private fun isCollinear(a: Vec2, b: Vec2, c: Vec2): Boolean {
        val cross = (b.y - a.y) * (c.x - a.x) - (b.x - a.x) * (c.y - a.y)
        return abs(cross) < 1e-3
    }

    //БЕЗЬЕЕЕЕЕЕЕЕЕЕЕЕЕЕЕЕЕЕЕЕЕЕЕЕЕ
    fun bezier(p: List<Vec2>): List<Vec2> {
        if (p.size <= 2) return p
        var polyLength = 0.0
        for (i in 1 until p.size) polyLength += p[i].distanceTo(p[i - 1])
        val n = ceil(polyLength / BEZIER_STEP).toInt().coerceIn(2, 2000)
        return List(n + 1) { i -> deCasteljau(p, i.toDouble() / n) }
    }

    private fun deCasteljau(p: List<Vec2>, t: Double): Vec2 {
        val tmp = p.toTypedArray()
        for (r in 1 until tmp.size) {
            for (i in 0 until tmp.size - r) {
                tmp[i] = tmp[i] * (1 - t) + tmp[i + 1] * t
            }
        }
        return tmp[0]
    }

    //Дуга

    fun circularArc(a: Vec2, b: Vec2, c: Vec2): List<Vec2> {
        val aSq = (b - c).lengthSquared()
        val bSq = (a - c).lengthSquared()
        val cSq = (a - b).lengthSquared()
        val s = aSq * (bSq + cSq - aSq)
        val t = bSq * (aSq + cSq - bSq)
        val u = cSq * (aSq + bSq - cSq)
        val sum = s + t + u
        val center = (a * s + b * t + c * u) * (1.0 / sum)

        val dA = a - center
        val dC = c - center
        val r = dA.length()

        val thetaStart = atan2(dA.y, dA.x)
        var thetaEnd = atan2(dC.y, dC.x)
        while (thetaEnd < thetaStart) thetaEnd += 2 * PI

        var dir = 1.0
        var thetaRange = thetaEnd - thetaStart

        val ac = c - a
        val ortho = Vec2(ac.y, -ac.x)
        if (ortho.dot(b - a) < 0) {
            dir = -1.0
            thetaRange = 2 * PI - thetaRange
        }

        val n = if (2 * r <= ARC_TOLERANCE) {
            2
        } else {
            max(2, ceil(thetaRange / (2 * acos(1 - ARC_TOLERANCE / r))).toInt()).coerceAtMost(5000)
        }

        return List(n) { i ->
            val theta = thetaStart + dir * (i.toDouble() / (n - 1)) * thetaRange
            Vec2(center.x + r * cos(theta), center.y + r * sin(theta))
        }
    }

    //Catmull
    fun catmull(p: List<Vec2>): List<Vec2> {
        if (p.size < 2) return p
        val out = ArrayList<Vec2>()
        for (i in 0 until p.size - 1) {
            val v1 = if (i > 0) p[i - 1] else p[i]
            val v2 = p[i]
            val v3 = p[i + 1]
            val v4 = if (i < p.size - 2) p[i + 2] else v3 + (v3 - v2)
            for (c in 0..CATMULL_DETAIL) {
                out += catmullPoint(v1, v2, v3, v4, c.toDouble() / CATMULL_DETAIL)
            }
        }
        return out
    }

    private fun catmullPoint(v1: Vec2, v2: Vec2, v3: Vec2, v4: Vec2, t: Double): Vec2 {
        val t2 = t * t
        val t3 = t2 * t
        fun f(a: Double, b: Double, c: Double, d: Double) =
            0.5 * (2 * b + (-a + c) * t + (2 * a - 5 * b + 4 * c - d) * t2 + (-a + 3 * b - 3 * c + d) * t3)
        return Vec2(f(v1.x, v2.x, v3.x, v4.x), f(v1.y, v2.y, v3.y, v4.y))
    }
}