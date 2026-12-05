package com.vodavodochka.osureplayviewer.ui.drawables

import android.graphics.Matrix as AndroidMatrix
import android.graphics.Path as AndroidPath
import android.graphics.PathMeasure as AndroidPathMeasure
import com.vodavodochka.osucore.playfield.Playfield
import com.vodavodochka.osucore.render.model.DrawableSlider
import com.vodavodochka.osucore.slider.SliderPath

/**
*Android-specific cache for SliderPath that holds the Android Path and PathMeasure
*for efficient segment extraction during rendering.
*Also handles screen-space transformation (scaling, flipping, translation).
*/
class SliderPathCache(private val sliderPath: SliderPath) {
    private val androidPath = AndroidPath().apply {
        if (sliderPath.points.isNotEmpty()) {
            moveTo(sliderPath.points[0].x.toFloat(), sliderPath.points[0].y.toFloat())
            for (i in 1 until sliderPath.points.size) {
                lineTo(sliderPath.points[i].x.toFloat(), sliderPath.points[i].y.toFloat())
            }
        }
    }

    private val pathMeasure = AndroidPathMeasure(androidPath, false)
    private val cachedMatrix = AndroidMatrix()
    val cachedScreenPath = AndroidPath()
    var isPathVisible = false

    fun fillSegmentPath(startProgress: Double, endProgress: Double, dstPath: AndroidPath): Boolean {
        dstPath.rewind()
        if (startProgress >= endProgress || sliderPath.expectedLength <= 0.0) return false
        val len = pathMeasure.length
        return pathMeasure.getSegment(
            (startProgress * len).toFloat(),
            (endProgress * len).toFloat(),
            dstPath,
            true
        )
    }

    /**
     * Updates the cached screen-space path for the given drawable slider state.
     * Call once per frame before drawing.
     */
    fun updateScreenPath(playfield: Playfield, drawable: DrawableSlider) {
        cachedScreenPath.rewind()
        if (drawable.isCompleted) {
            isPathVisible = false
            return
        }

        val range = if (!drawable.isBallActive || (drawable.ballSpan < drawable.hitObject.slides - 1)) {
            0.0 to 1.0
        } else if (drawable.ballSpan % 2 == 0) {
            drawable.ballProgress to 1.0
        } else {
            0.0 to 1.0 - drawable.ballProgress
        }

        isPathVisible = fillSegmentPath(range.first, range.second, cachedScreenPath)
        if (!isPathVisible) return

        val scaleF = playfield.scale.toFloat()
        val stackOffset = (drawable.hitObject.stackHeight * 0.1 * playfield.circleRadiusPx).toFloat()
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