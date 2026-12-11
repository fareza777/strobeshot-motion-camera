package com.f7developer.strobeshot.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.f7developer.strobeshot.ui.theme.StrobeAmber
import com.f7developer.strobeshot.ui.theme.StrobeCyanBright
import kotlin.math.cos
import kotlin.math.sin

/** Custom aperture-and-trajectory mark; intentionally object-based and free of character imagery. */
@Composable
fun StrobeLogoMark(
    modifier: Modifier = Modifier,
    diameter: Dp = 96.dp,
    rotationDegrees: Float = 0f,
) {
    Canvas(modifier = modifier.size(diameter)) {
        val min = size.minDimension
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val radius = min * 0.34f
        val stroke = min * 0.045f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x332ED3FF), Color.Transparent),
                center = center,
                radius = radius * 1.8f,
            ),
            radius = radius * 1.8f,
            center = center,
        )

        rotate(rotationDegrees, pivot = center) {
            drawArc(
                color = StrobeCyanBright,
                startAngle = -70f,
                sweepAngle = 185f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
                color = StrobeAmber,
                startAngle = 140f,
                sweepAngle = 95f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }

        drawCircle(
            color = Color(0xFF151B27),
            radius = radius * 0.72f,
            center = center,
        )
        drawCircle(
            color = StrobeCyanBright.copy(alpha = 0.18f),
            radius = radius * 0.58f,
            center = center,
        )

        for (i in 0 until 6) {
            val angle = Math.toRadians((i * 60 + rotationDegrees * 0.35f).toDouble())
            val inner = radius * 0.24f
            val outer = radius * 0.62f
            drawLine(
                color = Color(0xFFDDEBF4).copy(alpha = 0.82f),
                start = Offset(
                    center.x + (cos(angle) * inner).toFloat(),
                    center.y + (sin(angle) * inner).toFloat(),
                ),
                end = Offset(
                    center.x + (cos(angle + 0.25) * outer).toFloat(),
                    center.y + (sin(angle + 0.25) * outer).toFloat(),
                ),
                strokeWidth = stroke * 0.55f,
                cap = StrokeCap.Round,
            )
        }

        drawCircle(
            color = StrobeAmber,
            radius = radius * 0.12f,
            center = center,
        )
    }
}
