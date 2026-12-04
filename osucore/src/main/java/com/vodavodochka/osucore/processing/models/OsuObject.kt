package com.vodavodochka.osucore.processing.models

import com.vodavodochka.osucore.slider.SliderPath
import com.vodavodochka.osucore.slider.Vec2

sealed class OsuObject {
    abstract val position: Vec2
    abstract val startTime: Double
    abstract val endTime: Double
    abstract val hitSound: Int
    abstract val isNewCombo: Boolean
    abstract val comboSkip: Int

    var comboIndex: Int = 0
    var indexInCombo: Int = 0
    var stackHeight: Int = 0

    fun getStartPosition(): Vec2 = position

    fun getEndPosition(): Vec2 = if (this is Slider) {
        if (this.repeats % 2 == 1) this.position
        else this.path.points.last()
    } else position
}

class HitCircle(
    override val position: Vec2,
    override val startTime: Double,
    override val hitSound: Int,
    override val isNewCombo: Boolean,
    override val comboSkip: Int,
) : OsuObject() {
    override val endTime: Double get() = startTime

}

class Slider(
    override val position: Vec2,
    override val startTime: Double,
    override val hitSound: Int,
    override val isNewCombo: Boolean,
    override val comboSkip: Int,
    val path: SliderPath,
    val slides: Int,
    val duration: Double,
) : OsuObject() {
    override val endTime: Double get() = startTime + duration
    val repeats: Int get() = slides - 1
    fun ballPosition(time: Double): Vec2 = path.ballPosition(slides, duration, time - startTime)
}

class Spinner(
    override val startTime: Double,
    override val endTime: Double,
    override val hitSound: Int,
    override val isNewCombo: Boolean,
    override val comboSkip: Int,
) : OsuObject() {
    override val position: Vec2 = Vec2(256.0, 192.0)
    fun progress(time: Double): Double =
        if (endTime - startTime > 0) ((time - startTime) / (endTime - startTime)).coerceIn(0.0, 1.0)
        else 1.0
}