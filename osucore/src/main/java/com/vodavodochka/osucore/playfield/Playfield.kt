package com.vodavodochka.osucore.playfield


import com.vodavodochka.osucore.slider.Vec2
import kotlin.math.min

class Playfield (
    screenWidth: Float,
    screenHeight: Float,
    circleSize: Float,
    val flipY: Boolean = false, // Для HR
    margin: Float = 0.8f
) {
    companion object {
        const val WIDTH = 512.0
        const val HEIGHT = 384.0
    }

    val scale: Double = min(
        screenWidth * margin / WIDTH,
        screenHeight * margin / HEIGHT
    )

    val offsetX = (screenWidth - WIDTH * scale) / 2.0
    val offsetY = (screenHeight - HEIGHT * scale) / 2.0 + 8.0 * scale

    val circleRadiusOsu: Double = 54.4 - 4.48 * circleSize
    val circleRadiusPx: Double = circleRadiusOsu * scale

    fun objectToScreen(x: Double, y: Double, stackHeight: Int = 0): Vec2 {
        val py = if (flipY) HEIGHT - y else y
        val base = Vec2(offsetX + x * scale, offsetY + py * scale)
        if (stackHeight == 0) return base
        val stackOffset = stackHeight * 0.1 * circleRadiusPx
        return Vec2(base.x - stackOffset, base.y - stackOffset)
    }

    fun cursorToScreen(x: Double, y: Double): Vec2 =
        Vec2(offsetX + x * scale, offsetY + y * scale)
}