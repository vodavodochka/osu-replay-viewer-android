package com.vodavodochka.osucore.processing

import com.vodavodochka.osucore.exceptions.UnsupportedVersionException
import com.vodavodochka.osucore.mods.models.AdjustedDifficulty
import com.vodavodochka.osucore.processing.models.OsuObject
import com.vodavodochka.osucore.processing.models.Slider
import com.vodavodochka.osucore.processing.models.Spinner
import kotlin.math.floor

object StackCalculator {
    private const val STACK_DISTANCE = 3.0

    fun applyStacking(
        objects: List<OsuObject>,
        difficulty: AdjustedDifficulty,
        stackLeniency: Double,
        version: Int,
    ) {
        val stackThreshold = floor(difficulty.preempt * stackLeniency).toInt()

        for (obj in objects) {
            obj.stackHeight = 0
        }

        if (version >= 6) {
            applyNewStacking(objects, stackThreshold)
        } else {
            throw UnsupportedVersionException("Versions before 6 are not supported")
        }

        for (obj in objects) {
            if (obj is Spinner) {
                obj.stackHeight = 0
            }
        }
    }

    private fun applyNewStacking(
        hitObjects: List<OsuObject>,
        stackThreshold: Int,
    ) {
        val stackThresholdF = stackThreshold.toDouble()

        for (i in hitObjects.lastIndex downTo 1) {
            var objectI = hitObjects[i]

            if (objectI.stackHeight != 0 || objectI is Spinner) {
                continue
            }

            if (objectI !is Slider) {
                for (n in (i - 1) downTo 0) {
                    val objectN = hitObjects[n]

                    if (objectN is Spinner) continue
                    if (objectI.startTime - objectN.endTime > stackThresholdF) break

                    if (objectN is Slider &&
                        objectN.getEndPosition().distanceTo(objectI.getStartPosition()) < STACK_DISTANCE) {
                        val offset =
                            objectI.stackHeight - objectN.stackHeight + 1

                        for (j in (n + 1)..i) {
                            val objectJ = hitObjects[j]

                            if (objectN.getEndPosition().distanceTo(objectJ.getStartPosition()) < STACK_DISTANCE) {
                                objectJ.stackHeight = objectJ.stackHeight - offset
                            }
                        }

                        break
                    }

                    if (objectN.getStartPosition().distanceTo(objectI.getStartPosition()) < STACK_DISTANCE) {
                        objectN.stackHeight = objectI.stackHeight + 1
                        objectI = objectN
                    }
                }
            } else {
                for (n in (i - 1) downTo 0) {
                    val objectN = hitObjects[n]

                    if (objectN is Spinner) continue
                    if (objectI.startTime - objectN.startTime > stackThresholdF) break

                    if (objectN.getEndPosition().distanceTo(objectI.getStartPosition()) < STACK_DISTANCE) {
                        objectN.stackHeight = objectI.stackHeight + 1
                        objectI = objectN
                    }
                }
            }
        }
    }
}