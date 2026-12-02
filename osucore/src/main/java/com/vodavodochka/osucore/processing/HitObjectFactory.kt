package com.vodavodochka.osucore.processing

import com.vodavodochka.osucore.beatmap.models.Beatmap
import com.vodavodochka.osucore.beatmap.models.HitObject
import com.vodavodochka.osucore.beatmap.models.TimingPoint
import com.vodavodochka.osucore.processing.models.HitCircle
import com.vodavodochka.osucore.processing.models.OsuObject
import com.vodavodochka.osucore.processing.models.Slider
import com.vodavodochka.osucore.processing.models.Spinner
import com.vodavodochka.osucore.slider.SliderCurve
import com.vodavodochka.osucore.slider.SliderPath
import com.vodavodochka.osucore.slider.Vec2
import com.vodavodochka.osucore.slider.sliderDuration


object HitObjectFactory {
    fun create(hitObjects: List<HitObject>, sliderMultiplier: Double, timing: TimingLookup): List<OsuObject> =
        hitObjects
            .sortedBy { it.time }
            .mapNotNull { convert(it, sliderMultiplier, timing) }

    fun convert(hitObject: HitObject, sliderMultiplier: Double, timing: TimingLookup): OsuObject? {
        val pos = Vec2(hitObject.x.toDouble(), hitObject.y.toDouble())
        val start = hitObject.time.toDouble()
        val hitSound = hitObject.hitSound
        val newCombo = hitObject.isNewCombo
        val comboSkip = hitObject.comboSkip

        return when {
            hitObject.isCircle -> HitCircle(pos, start, hitSound, newCombo, comboSkip)

            hitObject.isSpinner -> {
                val end = hitObject.extraParams.getOrNull(0)?.toDoubleOrNull() ?: return null
                Spinner(start, end, hitSound, newCombo, comboSkip)
            }

            hitObject.isSlider -> convertSlider(hitObject, pos, start, newCombo, comboSkip, hitSound, sliderMultiplier, timing)

            else -> null
        }
    }

    fun convertSlider(
        hitObject: HitObject,
        pos: Vec2,
        start: Double,
        newCombo: Boolean,
        comboSkip: Int,
        hitSound: Int,
        sliderMultiplier: Double,
        timing: TimingLookup
    ): Slider? {
        val curveString = hitObject.extraParams.getOrNull(0) ?: return null
        val curve = SliderCurve.parse(pos, curveString) ?: return null
        val slides = (hitObject.extraParams.getOrNull(1)?.toIntOrNull() ?: return null).coerceAtLeast(1)
        val length = hitObject.extraParams.getOrNull(2)?.toDoubleOrNull() ?: return null

        val duration = sliderDuration(
            length,
            slides,
            sliderMultiplier,
            timing.svAt(start),
            timing.beatLengthAt(start)
        )

        return Slider(pos, start, hitSound, newCombo, comboSkip, SliderPath(curve, length), slides, duration)
    }

}