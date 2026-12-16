package com.bilispeed.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BackIcon(color: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(w * 0.62f, h * 0.2f)
            lineTo(w * 0.30f, h * 0.5f)
            lineTo(w * 0.62f, h * 0.8f)
        }
        drawPath(path, color = color, style = stroke)
    }
}

@Composable
fun HomeIcon(color: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val roof = Path().apply {
            moveTo(w * 0.14f, h * 0.48f)
            lineTo(w * 0.50f, h * 0.16f)
            lineTo(w * 0.86f, h * 0.48f)
        }
        drawPath(roof, color = color, style = stroke)
        val body = Path().apply {
            moveTo(w * 0.24f, h * 0.45f)
            lineTo(w * 0.24f, h * 0.84f)
            lineTo(w * 0.76f, h * 0.84f)
            lineTo(w * 0.76f, h * 0.45f)
        }
        drawPath(body, color = color, style = stroke)
    }
}

@Composable
fun SearchIcon(color: Color, size: Dp = 15.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val stroke = Stroke(width = w * 0.12f, cap = StrokeCap.Round)
        drawCircle(
            color = color,
            radius = w * 0.28f,
            center = Offset(w * 0.44f, w * 0.44f),
            style = stroke
        )
        drawLine(
            color = color,
            start = Offset(w * 0.65f, w * 0.65f),
            end = Offset(w * 0.86f, w * 0.86f),
            strokeWidth = w * 0.12f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun RefreshIcon(color: Color, size: Dp = 17.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.105f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawArc(
            color = color,
            startAngle = -55f,
            sweepAngle = 295f,
            useCenter = false,
            topLeft = Offset(w * 0.17f, w * 0.17f),
            size = Size(w * 0.66f, w * 0.66f),
            style = stroke
        )
        val arrow = Path().apply {
            moveTo(w * 0.68f, h * 0.14f)
            lineTo(w * 0.83f, h * 0.30f)
            lineTo(w * 0.62f, h * 0.34f)
        }
        drawPath(arrow, color = color, style = stroke)
    }
}

@Composable
fun UserIcon(color: Color, size: Dp = 17.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.105f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(
            color = color,
            radius = w * 0.17f,
            center = Offset(w * 0.5f, h * 0.32f),
            style = stroke
        )
        drawArc(
            color = color,
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.16f, h * 0.56f),
            size = Size(w * 0.68f, h * 0.56f),
            style = stroke
        )
    }
}

@Composable
fun SlidersIcon(color: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.10f
        // 3 clean horizontal slider bars with knobs
        val ys = listOf(0.25f, 0.50f, 0.75f)
        val knobs = listOf(0.66f, 0.34f, 0.58f)
        for (i in ys.indices) {
            val y = h * ys[i]
            drawLine(color, Offset(w * 0.15f, y), Offset(w * 0.85f, y), strokeWidth = sw, cap = StrokeCap.Round)
            drawCircle(color, radius = w * 0.10f, center = Offset(w * knobs[i], y))
        }
    }
}

@Composable
fun BoltIcon(color: Color, size: Dp = 15.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.58f, h * 0.08f)
            lineTo(w * 0.22f, h * 0.55f)
            lineTo(w * 0.49f, h * 0.55f)
            lineTo(w * 0.42f, h * 0.92f)
            lineTo(w * 0.78f, h * 0.45f)
            lineTo(w * 0.51f, h * 0.45f)
            close()
        }
        drawPath(path, color = color)
    }
}

@Composable
fun CloseIcon(color: Color, size: Dp = 15.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val sw = w * 0.12f
        val m = w * 0.24f
        drawLine(color, Offset(m, m), Offset(w - m, w - m), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color, Offset(w - m, m), Offset(m, w - m), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

@Composable
fun PlayIcon(color: Color, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.28f, h * 0.18f)
            lineTo(w * 0.82f, h * 0.50f)
            lineTo(w * 0.28f, h * 0.82f)
            close()
        }
        drawPath(path, color = color)
    }
}

@Composable
fun PauseIcon(color: Color, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.24f, h * 0.20f),
            size = Size(w * 0.18f, h * 0.60f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.58f, h * 0.20f),
            size = Size(w * 0.18f, h * 0.60f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )
    }
}

@Composable
fun LockIcon(color: Color, locked: Boolean, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.22f, h * 0.46f),
            size = Size(w * 0.56f, h * 0.40f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
            style = stroke
        )
        val shackle = Path().apply {
            if (locked) {
                moveTo(w * 0.34f, h * 0.46f)
                lineTo(w * 0.34f, h * 0.32f)
                cubicTo(w * 0.34f, h * 0.16f, w * 0.66f, h * 0.16f, w * 0.66f, h * 0.32f)
                lineTo(w * 0.66f, h * 0.46f)
            } else {
                moveTo(w * 0.34f, h * 0.46f)
                lineTo(w * 0.34f, h * 0.28f)
                cubicTo(w * 0.34f, h * 0.13f, w * 0.66f, h * 0.13f, w * 0.66f, h * 0.28f)
            }
        }
        drawPath(shackle, color = color, style = stroke)
    }
}

@Composable
fun SunIcon(color: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = this.size.width * 0.20f
        val sw = this.size.width * 0.095f
        drawCircle(color = color, radius = r, center = Offset(cx, cy), style = Stroke(width = sw))
        for (i in 0 until 8) {
            val angle = i * (PI / 4.0)
            val r1 = this.size.width * 0.33f
            val r2 = this.size.width * 0.43f
            drawLine(
                color = color,
                start = Offset(cx + (r1 * cos(angle)).toFloat(), cy + (r1 * sin(angle)).toFloat()),
                end = Offset(cx + (r2 * cos(angle)).toFloat(), cy + (r2 * sin(angle)).toFloat()),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun VolumeIcon(color: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val speaker = Path().apply {
            moveTo(w * 0.16f, h * 0.38f)
            lineTo(w * 0.34f, h * 0.38f)
            lineTo(w * 0.56f, h * 0.20f)
            lineTo(w * 0.56f, h * 0.80f)
            lineTo(w * 0.34f, h * 0.62f)
            lineTo(w * 0.16f, h * 0.62f)
            close()
        }
        drawPath(speaker, color = color)
        val sw = w * 0.09f
        drawArc(
            color = color,
            startAngle = -45f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(w * 0.54f, h * 0.30f),
            size = Size(w * 0.22f, h * 0.40f),
            style = Stroke(width = sw, cap = StrokeCap.Round)
        )
        drawArc(
            color = color,
            startAngle = -50f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(w * 0.60f, h * 0.20f),
            size = Size(w * 0.30f, h * 0.60f),
            style = Stroke(width = sw, cap = StrokeCap.Round)
        )
    }
}
