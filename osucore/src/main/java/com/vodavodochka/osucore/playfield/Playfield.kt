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

    private val offsetX = (screenWidth - WIDTH * scale) / 2.0
    private val offsetY = (screenHeight - HEIGHT * scale) / 2.0

    val circleRadiusOsu: Double = 54.4 - 4.48 * circleSize
    val circleRadiusPx: Double = circleRadiusOsu * scale

    fun objectToScreen(x: Double, y: Double): Vec2 {
        val py = if (flipY) HEIGHT - y else y
        return Vec2(offsetX + x * scale, offsetY + py * scale)
    }

    fun cursorToScreen(x: Double, y: Double): Vec2 =
        Vec2(offsetX + x * scale, offsetY + y * scale)
}