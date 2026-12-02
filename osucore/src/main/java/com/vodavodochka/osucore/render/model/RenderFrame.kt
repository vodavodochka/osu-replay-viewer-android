package com.vodavodochka.osucore.render.model

import com.vodavodochka.osucore.slider.Vec2

data class CursorState(
    val position: Vec2,
    val keys: Int,
)

data class RenderFrame(
    val objects: List<DrawableObject>,
    val cursor: CursorState?,
    val cursorTrail: List<Vec2>,
)
