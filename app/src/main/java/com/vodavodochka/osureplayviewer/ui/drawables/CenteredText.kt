package com.vodavodochka.osureplayviewer.ui.drawables

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp

fun DrawScope.drawCenteredText(
    textMeasurer: TextMeasurer?,
    text: String,
    center: Offset,
    color: Color,
    fontSize: Float
) {
    val layout = textMeasurer?.measure(
        text = text,
        style = TextStyle(
            color = color,
            fontSize = fontSize.sp,
            textAlign = TextAlign.Center
        ),
        overflow = TextOverflow.Clip
    )
    if (layout != null) {
        drawText(
            textLayoutResult = layout,
            topLeft = Offset(
                x = center.x - layout.size.width / 2f,
                y = center.y - layout.size.height / 2f
            )
        )
    }
}