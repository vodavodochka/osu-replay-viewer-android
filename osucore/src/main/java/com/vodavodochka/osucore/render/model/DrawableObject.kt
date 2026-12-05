package com.vodavodochka.osucore.render.model

import android.graphics.Matrix as AndroidMatrix
import android.graphics.Path as AndroidPath
import com.vodavodochka.osucore.playfield.Playfield
import com.vodavodochka.osucore.processing.models.HitCircle
import com.vodavodochka.osucore.processing.models.OsuObject
import com.vodavodochka.osucore.processing.models.Slider
import com.vodavodochka.osucore.processing.models.Spinner
import com.vodavodochka.osucore.slider.Vec2

sealed class DrawableObject {
    abstract val hitObject: OsuObject
    abstract var alpha: Double

    val position: Vec2
        get() = hitObject.position
}

class DrawableHitCircle(
    override val hitObject: HitCircle,
    override var alpha: Double,
) : DrawableObject() {
    var approachCircleAlpha: Double = 0.0
    var approachCircleScale: Double = 1.0
}

// Interface for providing Android-specific slider path segment extraction.

interface SliderPathSegmentProvider {
    fun fillSegmentPath(startProgress: Double, endProgress: Double, dstPath: AndroidPath): Boolean
}

class DrawableSlider(
    override val hitObject: Slider,
    override var alpha: Double,
    var ballPosition: Vec2,
    var isBallActive: Boolean,
) : DrawableObject() {
    var approachCircleAlpha: Double = 0.0
    var approachCircleScale: Double = 1.0
    var ballProgress: Double = 0.0
    var ballSpan: Int = 0
    var isCompleted: Boolean = false

    val cachedScreenPath = AndroidPath()
    var isPathVisible: Boolean = false

    // Cached matrix to avoid allocation every frame
    private val cachedMatrix = AndroidMatrix()

    fun updateScreenPath(playfield: Playfield, segmentProvider: SliderPathSegmentProvider) {
        cachedScreenPath.rewind()
        if (isCompleted) {
            isPathVisible = false
            return
        }

        val range = if (!isBallActive || (ballSpan < hitObject.slides - 1)) {
            0.0 to 1.0
        } else if (ballSpan % 2 == 0) {
            ballProgress to 1.0
        } else {
            0.0 to 1.0 - ballProgress
        }

        isPathVisible = segmentProvider.fillSegmentPath(range.first, range.second, cachedScreenPath)
        if (!isPathVisible) return

        val scaleF = playfield.scale.toFloat()
        val stackOffset = (hitObject.stackHeight * 0.1 * playfield.circleRadiusPx).toFloat()
        val offsetX = (playfield.offsetX - stackOffset).toFloat()
        val offsetY = (playfield.offsetY - stackOffset).toFloat()


        cachedMatrix.reset()
        if (playfield.flipY) {
            cachedMatrix.setScale(scaleF, -scaleF)
            cachedMatrix.postTranslate(offsetX, (offsetY + Playfield.HEIGHT * scaleF).toFloat())
        } else {
            cachedMatrix.setScale(scaleF, scaleF)
            cachedMatrix.postTranslate(offsetX, offsetY)
        }

        cachedScreenPath.transform(cachedMatrix)
        isPathVisible = true
    }
}

class DrawableSpinner(
    override val hitObject: Spinner,
    override var alpha: Double,
    var progress: Double,
) : DrawableObject()


