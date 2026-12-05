package com.vodavodochka.osureplayviewer.ui.drawables

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import com.vodavodochka.osucore.beatmap.models.RgbColor
import com.vodavodochka.osucore.playfield.Playfield
import com.vodavodochka.osucore.processing.models.HitCircle
import com.vodavodochka.osucore.render.model.DrawableHitCircle
import com.vodavodochka.osucore.slider.Vec2


/**
 * Draw osu beatmap Hit Circle on canvas
 */
fun DrawScope.drawHitCircle(
    obj: DrawableHitCircle,
    textMeasurer: TextMeasurer,
    x: Double,
    y: Double,
    radius: Double,
    alpha: Double,
    colors: List<RgbColor>,
) {
    val hitCircle = obj.hitObject
    val color = colors[hitCircle.comboIndex % colors.size]
    val center = Offset(x.toFloat(), y.toFloat())

    //approach circle
    if (obj.approachCircleAlpha > 0.01) {
        val approachRadius = radius * obj.approachCircleScale
        drawCircle(
            color = Color(
                red = color.r.toFloat() / 255,
                green = color.g.toFloat() / 255,
                blue = color.b.toFloat() / 255,
                alpha = obj.approachCircleAlpha.toFloat()
            ),
            radius = approachRadius.toFloat(),
            center = center,
            style = Stroke(width = (radius * 0.15).toFloat())
        )
    }

    //hitCircle body
    drawCircle(
        color = Color(
            red = color.r.toFloat() / 255,
            green = color.g.toFloat() / 255,
            blue = color.b.toFloat() / 255,
            alpha = alpha.toFloat()
        ),
        radius = radius.toFloat(),
        center = center
    )

    //hitCircle border
    drawCircle(
        color = Color.White.copy(alpha = alpha.toFloat()),
        radius = radius.toFloat(),
        center = center,
        style = Stroke(width = (radius * 0.1).toFloat())
    )

    //combo number
    val comboNumber = obj.hitObject.indexInCombo
    if (comboNumber > 0) {
        drawCenteredText(
            textMeasurer = textMeasurer,
            text = comboNumber.toString(),
            center = center,
            color = Color.White.copy(alpha = alpha.toFloat()),
            fontSize = (radius * 0.8).toFloat()
        )
    }
}