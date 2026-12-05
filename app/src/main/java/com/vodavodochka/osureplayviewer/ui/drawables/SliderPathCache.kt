package com.vodavodochka.osureplayviewer.ui.drawables

import android.graphics.Path as AndroidPath
import android.graphics.PathMeasure as AndroidPathMeasure
import com.vodavodochka.osucore.render.model.SliderPathSegmentProvider
import com.vodavodochka.osucore.slider.SliderPath


// android-specific cache for SliderPath that holds the Android Path and PathMeasure

class SliderPathCache(private val sliderPath: SliderPath) : SliderPathSegmentProvider {
    private val androidPath = AndroidPath().apply {
        if (sliderPath.points.isNotEmpty()) {
            moveTo(sliderPath.points[0].x.toFloat(), sliderPath.points[0].y.toFloat())
            for (i in 1 until sliderPath.points.size) {
                lineTo(sliderPath.points[i].x.toFloat(), sliderPath.points[i].y.toFloat())
            }
        }
    }

    private val pathMeasure = AndroidPathMeasure(androidPath, false)

    override fun fillSegmentPath(startProgress: Double, endProgress: Double, dstPath: AndroidPath): Boolean {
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
}