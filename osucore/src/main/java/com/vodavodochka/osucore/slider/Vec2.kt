package com.vodavodochka.osucore.slider

import kotlin.math.hypot


data class Vec2(val x: Double, val y: Double) {
    operator fun plus(o: Vec2) = Vec2(x + o.x, y + o.y)
    operator fun minus(o: Vec2) = Vec2(x - o.x, y - o.y)
    operator fun times(k: Double) = Vec2(x * k, y * k)

    fun dot(o: Vec2): Double = x * o.x + y * o.y
    fun length(): Double = hypot(x, y)
    fun lengthSquared(): Double = x * x + y * y
    fun distanceTo(o: Vec2): Double = (this - o).length()
}