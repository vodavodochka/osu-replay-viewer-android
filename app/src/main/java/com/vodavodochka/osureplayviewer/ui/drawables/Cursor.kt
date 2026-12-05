package com.vodavodochka.osureplayviewer.ui.drawables

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.vodavodochka.osucore.playfield.Playfield
import com.vodavodochka.osucore.slider.Vec2


/**
 * Draw osu replay cursor trail
 */
fun DrawScope.drawCursorTrail(
    trail: List<Vec2>,
    playfield: Playfield,
    radius: Double
) {
    if (trail.size < 2) return

    val path = Path().apply {
        var first = true
        for ((x, y) in trail) {
            val screenPos = playfield.cursorToScreen(x, y)
            if (first) {
                moveTo(screenPos.x.toFloat(), screenPos.y.toFloat())
                first = false
            } else {
                lineTo(screenPos.x.toFloat(), screenPos.y.toFloat())
            }
        }
    }
    drawPath(
        path = path,
        color = Color.White.copy(alpha = 0.3f),
        style = Stroke(
            width = (radius * 0.4).toFloat(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}


/**
 * Draw osu replay cursor
 */
fun DrawScope.drawCursor(
    cursor: com.vodavodochka.osucore.render.model.CursorState,
    playfield: Playfield,
    radius: Double
) {
    val screenPos = playfield.cursorToScreen(cursor.position.x, cursor.position.y)
    val cursorRadius = radius * 0.3
    val center = Offset(screenPos.x.toFloat(), screenPos.y.toFloat())

    drawCircle(
        color = Color.Red.copy(alpha = 0.8f),
        radius = cursorRadius.toFloat(),
        center = center
    )

    drawCircle(
        color = Color.White.copy(alpha = 0.8f),
        radius = cursorRadius.toFloat(),
        center = center,
        style = Stroke(width = (radius * 0.08).toFloat())
    )
}