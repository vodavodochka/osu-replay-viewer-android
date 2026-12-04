package com.vodavodochka.osucore.render.model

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

    fun currentVisiblePoints(): List<Vec2> {
        if (isCompleted) return emptyList()
        if (!isBallActive) return hitObject.path.points
        return if (ballSpan % 2 == 0) {
            hitObject.path.subPath(ballProgress, 1.0)
        } else {
            hitObject.path.subPath(0.0, ballProgress)
        }
    }
}

class DrawableSpinner(
    override val hitObject: Spinner,
    override var alpha: Double,
    var progress: Double,
) : DrawableObject()


