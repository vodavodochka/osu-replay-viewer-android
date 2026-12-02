package com.vodavodochka.osucore.render.model

import com.vodavodochka.osucore.processing.models.OsuObject

data class ApproachCircleTiming(
    val fadeStart: Double,
    val fadeInEnd: Double,
    val end: Double,
)

data class TimedObject(
    val hitObject: OsuObject,
    val fadeInStart: Double,
    val fadeInEnd: Double,
    val fadeOutStart: Double,
    val fadeOutEnd: Double,
    val drawable: DrawableObject,
    val approachCircleTiming: ApproachCircleTiming? = null,
)
