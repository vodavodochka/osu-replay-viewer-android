package com.vodavodochka.osureplayviewer.ui.drawables

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.vodavodochka.osucore.render.model.DrawableSpinner


/**
 * Draw osu beatmap Spinner on canvas
 */
fun DrawScope.drawSpinner(
    obj: DrawableSpinner,
    x: Double,
    y: Double,
    radius: Double,
    alpha: Double
) {
    val center = Offset(x.toFloat(), y.toFloat())
    val progress = obj.progress
    val spinnerRadius = radius * 2.5

    //spinner background circle
    drawCircle(
        color = Color.Green.copy(alpha = (alpha * 0.5).toFloat()),
        radius = spinnerRadius.toFloat(),
        center = center
    )

    // Draw spinner progress arc
    val rect = androidx.compose.ui.geometry.Rect(
        (x - spinnerRadius).toFloat(), (y - spinnerRadius).toFloat(),
        (x + spinnerRadius).toFloat(), (y + spinnerRadius).toFloat()
    )
    drawArc(
        color = Color.Green.copy(alpha = alpha.toFloat()),
        startAngle = -90f,
        sweepAngle = (progress * 360f).toFloat(),
        useCenter = false,
        topLeft = rect.topLeft,
        size = rect.size,
        style = Stroke(width = (radius * 0.3).toFloat(), cap = StrokeCap.Round)
    )

    // Draw spinner center
    drawCircle(
        color = Color.Green.copy(alpha = alpha.toFloat()),
        radius = (radius * 0.5).toFloat(),
        center = center
    )
}