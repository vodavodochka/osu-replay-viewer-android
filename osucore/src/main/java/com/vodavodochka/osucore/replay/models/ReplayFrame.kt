package com.vodavodochka.osucore.replay.models

data class ReplayFrame(
    val deltaTime: Long,
    val x: Float,
    val y: Float,
    val keys: Int
)
