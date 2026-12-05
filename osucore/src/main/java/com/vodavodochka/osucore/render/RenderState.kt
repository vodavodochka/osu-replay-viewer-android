package com.vodavodochka.osucore.render

import com.vodavodochka.osucore.processing.models.HitCircle
import com.vodavodochka.osucore.processing.models.PlayableBeatmap
import com.vodavodochka.osucore.processing.models.Slider
import com.vodavodochka.osucore.processing.models.Spinner
import com.vodavodochka.osucore.render.model.CursorState
import com.vodavodochka.osucore.render.model.DrawableHitCircle
import com.vodavodochka.osucore.render.model.DrawableObject
import com.vodavodochka.osucore.render.model.DrawableSlider
import com.vodavodochka.osucore.render.model.DrawableSpinner
import com.vodavodochka.osucore.render.model.RenderFrame
import com.vodavodochka.osucore.render.model.TimedObject
import com.vodavodochka.osucore.render.model.ApproachCircleTiming
import com.vodavodochka.osucore.replay.models.ReplayTimeline
import kotlin.math.max
import kotlin.math.min

//prepare beatmap 1 time and save it ->
//during preparing calc timeline list with TimedObjects and turn beatmap to prepared state ->
//check if there is some object in timeline vision at that time ->
//set them as the active objects ->
//check every tick if active objects fadeOutEnd > time and delete them from active objects ->
//count alpha for each active object at the current time ->
//for sliders move ball position ->
//write to output ->
//repeat that cycle every tick


//stateful playback renderer. Use one instance per player and call it from one thread.
//backward time jump resets the active-object cursor and rebuilds the active set.


/**
 *Stateful playback renderer. Use one instance per player and call it from one thread.
 *Backward time jump resets the active-object cursor and rebuilds the active set.
 */
class RenderState {
    companion object {
        const val HIT_FADE_IN = 400.0
        const val HIT_FADE_OUT = 240.0
    }

    private var preparedBeatmap: PlayableBeatmap? = null
    private var timeline: List<TimedObject> = emptyList()
    private val activeObjects = ArrayList<TimedObject>()
    private var nextObjectIndex = 0
    private var lastTime = Double.NEGATIVE_INFINITY

    fun renderStateAt(beatmap: PlayableBeatmap, replayTimeline: ReplayTimeline, t: Double, trailDurationMs: Double): RenderFrame {
        val currentFrame = ArrayList<DrawableObject>()
        renderStateAtInto(beatmap, t, currentFrame)

        val drawableObjects = ArrayList<DrawableObject>(currentFrame.size).apply {
            for (drawable in currentFrame) {
                add(
                    when(drawable) {
                        is DrawableHitCircle -> DrawableHitCircle(drawable.hitObject, drawable.alpha).also {
                            it.approachCircleAlpha = drawable.approachCircleAlpha
                            it.approachCircleScale = drawable.approachCircleScale
                        }

                        is DrawableSlider -> DrawableSlider(drawable.hitObject, drawable.alpha, drawable.ballPosition, drawable.isBallActive).also {
                            it.approachCircleAlpha = drawable.approachCircleAlpha
                            it.approachCircleScale = drawable.approachCircleScale
                            it.ballProgress = drawable.ballProgress
                            it.ballSpan = drawable.ballSpan
                            it.isCompleted = drawable.isCompleted
                        }

                        is DrawableSpinner -> DrawableSpinner(drawable.hitObject, drawable.alpha, drawable.progress)
                    }
                )
            }
        }

        val cursorPosition = replayTimeline.cursorAt(t)
        val cursor = cursorPosition?.let { position ->
            replayTimeline.keysAt(t)?.let { keys -> CursorState(position, keys) }
        }
        val trailStartTime = max(t - trailDurationMs, min(t, replayTimeline.startTime ?: t))
        val cursorTrail = if (cursor != null) {
            replayTimeline.positionsBetween(trailStartTime, t)
        } else {
            emptyList()
        }

        return RenderFrame(drawableObjects, cursor, cursorTrail)
    }


    //fills a reusable list with cached drawables. Their values are mutated on the next call,
    //so consume them immediately and do not retain them as a previous-frame snapshot.
    fun renderStateAtInto(
        beatmap: PlayableBeatmap,
        time: Double,
        output: MutableList<DrawableObject>,
    ) {

        if (preparedBeatmap !== beatmap) prepare(beatmap)

        output.clear()

        if (time < lastTime) {
            activeObjects.clear()
            nextObjectIndex = 0
        }
        lastTime = time

        while(nextObjectIndex < timeline.size && timeline[nextObjectIndex].fadeInStart <= time) {
            val candidate = timeline[nextObjectIndex]
            nextObjectIndex++
            if (candidate.fadeOutEnd > time) {
                insertActiveObject(candidate)
            }
        }

        //clear active objects out of "invisible" objects
        compactActiveObjects(time)

        // Keep ascending depth so the renderer can draw from the end of the list.
        for (timedObject in activeObjects) {
            val drawable = timedObject.drawable
            drawable.alpha = alphaAt(timedObject, time)
            timedObject.approachCircleTiming?.let { timing ->
                updateApproachCircle(drawable, timing, time)
            }
            if (drawable is DrawableSlider) {
                val slider = drawable.hitObject
                drawable.isBallActive = time >= slider.startTime && time <= slider.endTime
                drawable.isCompleted = time > slider.endTime
                drawable.ballPosition = slider.ballPosition(time)

                val timeSinceStart = time - slider.startTime
                val duration = slider.duration
                val slides = slider.slides.coerceAtLeast(1)
                if (duration > 0.0 && timeSinceStart >= 0.0) {
                    val spanDuration = duration / slides
                    val tc = timeSinceStart.coerceIn(0.0, duration)
                    val span = min((tc / spanDuration).toInt(), slides - 1)
                    val p = (tc - span * spanDuration) / spanDuration
                    drawable.ballSpan = span
                    drawable.ballProgress = p
                } else {
                    drawable.ballSpan = 0
                    drawable.ballProgress = 0.0
                }
            }
            if (drawable is DrawableSpinner) {
                drawable.progress = drawable.hitObject.progress(time)
            }
            output.add(drawable)
        }

    }

    private fun insertActiveObject(candidate: TimedObject) {
        val candidateDepth = renderDepth(candidate)
        var low = 0
        var high = activeObjects.size

        while (low < high) {
            val middle = (low + high) ushr 1
            if (renderDepth(activeObjects[middle]) <= candidateDepth) {
                low = middle + 1
            } else {
                high = middle
            }
        }

        activeObjects.add(low, candidate)
    }

    private fun renderDepth(timedObject: TimedObject): Double =
        if (timedObject.hitObject is Spinner) Double.POSITIVE_INFINITY
        else timedObject.hitObject.startTime

    private fun alphaAt(timedObject: TimedObject, t: Double): Double {
        val fadeIn = ((t - timedObject.fadeInStart) / (timedObject.fadeInEnd - timedObject.fadeInStart)).coerceIn(0.0, 1.0)

        val fadeOut = when {
            t <= timedObject.fadeOutStart -> 1.0
            t >= timedObject.fadeOutEnd -> 0.0
            timedObject.fadeOutEnd <= timedObject.fadeOutStart -> 0.0
            else -> 1.0 - (t - timedObject.fadeOutStart) /
                (timedObject.fadeOutEnd - timedObject.fadeOutStart)
        }
        return min(fadeIn, fadeOut)
    }

    private fun updateApproachCircle(drawable: DrawableObject, timing: ApproachCircleTiming, t: Double) {
        val progress = ((t - timing.fadeStart) / (timing.end - timing.fadeStart)).coerceIn(0.0, 1.0)
        val alphaProgress = if (timing.fadeInEnd <= timing.fadeStart) {
            1.0
        } else {
            ((t - timing.fadeStart) / (timing.fadeInEnd - timing.fadeStart)).coerceIn(0.0, 1.0)
        }

        val scale = 4.0 - 3.0 * progress
        val alpha = when {
            t < timing.fadeStart || t >= timing.end -> 0.0
            t < timing.fadeInEnd -> 0.9 * alphaProgress
            else -> 0.9
        }

        when (drawable) {
            is DrawableHitCircle -> {
                drawable.approachCircleScale = scale
                drawable.approachCircleAlpha = alpha
            }

            is DrawableSlider -> {
                drawable.approachCircleScale = scale
                drawable.approachCircleAlpha = alpha
            }

            is DrawableSpinner -> Unit
        }
    }

    private fun compactActiveObjects(t: Double) {
        var writeIndex = 0
        for (readIndex in activeObjects.indices) {
            val timedObject = activeObjects[readIndex]
            if (timedObject.fadeOutEnd > t) {
                activeObjects[writeIndex] = timedObject
                writeIndex++
            }
        }

        if (writeIndex < activeObjects.size) {
            for (index in writeIndex until activeObjects.size) {
                when (val drawable = activeObjects[index].drawable) {
                    is DrawableSlider -> drawable.isBallActive = false
                    is DrawableSpinner -> drawable.progress = 0.0
                    is DrawableHitCircle -> Unit
                }
            }
            activeObjects.subList(writeIndex, activeObjects.size).clear()
        }
    }

    private fun prepare(beatmap: PlayableBeatmap) {
        val difficulty = beatmap.difficulty
        val fadeInDuration = HIT_FADE_IN * min(1.0, difficulty.preempt.toDouble() / 450.0)
        val preempt = difficulty.preempt
//        val hit100Window = 140.0 - 8.0 * difficulty.od.toDouble() Removed until judgment system is being implemented
//        val hit50Window = 200.0 - 10.0 * difficulty.od.toDouble()

        timeline = beatmap.objects.map { hitObject ->
            val approachFadeStart = hitObject.startTime - preempt
            val approachFadeInEnd = min(hitObject.startTime, approachFadeStart + fadeInDuration * 2.0)
            when(hitObject) {
                is HitCircle -> TimedObject(
                    hitObject = hitObject,
                    fadeInStart = approachFadeStart,
                    fadeInEnd = approachFadeStart + fadeInDuration,
                    fadeOutStart = hitObject.endTime,
                    fadeOutEnd = hitObject.endTime,
                    drawable = DrawableHitCircle(hitObject, 0.0),
                    approachCircleTiming = ApproachCircleTiming(
                        fadeStart = approachFadeStart,
                        fadeInEnd = approachFadeInEnd,
                        end = hitObject.startTime,
                    ),
                )

                is Slider -> TimedObject(
                    hitObject = hitObject,
                    fadeInStart = approachFadeStart,
                    fadeInEnd = approachFadeStart + fadeInDuration,
                    fadeOutStart = hitObject.endTime,
                    fadeOutEnd = hitObject.endTime + HIT_FADE_OUT,
                    drawable = DrawableSlider(hitObject, 0.0, hitObject.position, false),
                    approachCircleTiming = ApproachCircleTiming(
                        fadeStart = approachFadeStart,
                        fadeInEnd = approachFadeInEnd,
                        end = hitObject.startTime,
                    ),
                )

                is Spinner -> TimedObject(
                    hitObject = hitObject,
                    fadeInStart = hitObject.startTime - fadeInDuration,
                    fadeInEnd = hitObject.startTime,
                    fadeOutStart = hitObject.endTime,
                    fadeOutEnd = hitObject.endTime + HIT_FADE_OUT,
                    drawable = DrawableSpinner(hitObject, 0.0, 0.0),
                )
            }
        }.sortedBy { it.fadeInStart }

        preparedBeatmap = beatmap
        activeObjects.clear()
        nextObjectIndex = 0
        lastTime = Double.NEGATIVE_INFINITY
    }
}