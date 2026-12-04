package com.vodavodochka.osureplayviewer.ui.drawables

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import com.vodavodochka.osucore.beatmap.models.RgbColor
import com.vodavodochka.osucore.playfield.Playfield
import com.vodavodochka.osucore.processing.models.Slider
import com.vodavodochka.osucore.render.model.DrawableSlider
import com.vodavodochka.osucore.slider.CurveType
import com.vodavodochka.osucore.slider.SliderCurve
import com.vodavodochka.osucore.slider.SliderPath
import com.vodavodochka.osucore.slider.Vec2
import com.vodavodochka.osureplayviewer.ui.drawables.drawCenteredText

fun DrawScope.drawSlider(
    obj: DrawableSlider,
    playfield: Playfield,
    textMeasurer: TextMeasurer,
    x: Double,
    y: Double,
    radius: Double,
    alpha: Double,
    colors: List<RgbColor>,
) {

    val slider = obj.hitObject
    val color = colors[slider.comboIndex]
    val center = Offset(x.toFloat(), y.toFloat())

    val visiblePoints = obj.currentVisiblePoints()

    if (visiblePoints.size >= 2) {
        val path = Path().apply {
            val startPoint = playfield.objectToScreen(visiblePoints[0].x, visiblePoints[0].y)
            moveTo(startPoint.x.toFloat(), startPoint.y.toFloat())

            for (i in 1 until visiblePoints.size) {
                val point = visiblePoints[i]
                val screenPoint = playfield.objectToScreen(point.x, point.y)
                lineTo(screenPoint.x.toFloat(), screenPoint.y.toFloat())
            }
        }

        //slider border
        drawPath(
            path = path,
            color = Color.White.copy(alpha = (alpha * 0.5).toFloat()),
            style = Stroke(
                width = (radius * 2).toFloat(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )

        //slider body
        drawPath(
            path = path,
            color = Color(
                red = color.r.toFloat() / 255,
                green = color.g.toFloat() / 255,
                blue = color.b.toFloat() / 255,
                alpha = alpha.toFloat()
            ),
            style = Stroke(
                width = (radius * 1.8).toFloat(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        //slider head approach circle
        if (obj.approachCircleAlpha > 0.01) {
            val approachRadius = radius * obj.approachCircleScale
            drawCircle(
                color = Color(
                    red = color.r.toFloat() / 255,
                    green = color.g.toFloat() / 255,
                    blue = color.b.toFloat() / 255,
                    alpha = alpha.toFloat()
                ),
                radius = approachRadius.toFloat(),
                center = center,
                style = Stroke(width = (radius * 0.15).toFloat())
            )
        }

        //slider head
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

        drawCircle(
            color = Color.White.copy(alpha = obj.alpha.toFloat()),
            radius = radius.toFloat(),
            center = center,
            style = Stroke(width = (radius * 0.1).toFloat())
        )

        //slider ball
        if (obj.isBallActive) {
            val ballPos = playfield.objectToScreen(obj.ballPosition.x, obj.ballPosition.y)
            val ballCenter = Offset(ballPos.x.toFloat(), ballPos.y.toFloat())
            val ballRadius = radius * 1.1

            drawCircle(
                color = Color.Yellow.copy(alpha = alpha.toFloat()),
                radius = ballRadius.toFloat(),
                center = ballCenter
            )

            drawCircle(
                color = Color.White.copy(alpha = alpha.toFloat()),
                radius = ballRadius.toFloat(),
                center = ballCenter,
                style = Stroke(width = (radius * 0.1).toFloat())
            )
        }

        //combo number inside slider head
        if (!obj.isBallActive && !obj.isCompleted) {
            val comboNumber = slider.indexInCombo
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
    }
}

//@Preview
@Composable
private fun SliderPreview() {
    val playfield = Playfield(screenWidth = 800f, screenHeight = 600f, circleSize = 4f)
    val points = listOf(Vec2(100.0, 100.0), Vec2(300.0, 200.0), Vec2(400.0, 100.0))
    val sliderCurve = SliderCurve(type = CurveType.Linear, points = points)
    val sliderPath = SliderPath(curve = sliderCurve, expectedLength = 400.0)
    val slider = Slider(
        position = Vec2(100.0, 100.0),
        startTime = 0.0,
        hitSound = 0,
        isNewCombo = false,
        comboSkip = 0,
        path = sliderPath,
        slides = 1,
        duration = 1000.0
    ).apply {
        comboIndex = 0
    }
    val drawableSlider = DrawableSlider(
        hitObject = slider,
        alpha = 1.0,
        ballPosition = points[1],
        isBallActive = true
    ).apply {
        approachCircleAlpha = 1.0
        approachCircleScale = 2.5
    }

//    Canvas(modifier = Modifier.fillMaxSize()) {
//        drawSlider(
//            obj = drawableSlider,
//            playfield = playfield,
//            x = 200.0,
//            y = 200.0,
//            radius = playfield.circleRadiusPx,
//            alpha = 1.0,
//            colors = listOf(RgbColor(255, 0, 0)),
//        )
//    }
}