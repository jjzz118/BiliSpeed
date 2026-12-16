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
fun FullscreenIcon(color: Color, size: Dp = 17.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val d = w * 0.22f
        val p = w * 0.18f
        val q = w - p
        // Top-left
        drawPath(Path().apply { moveTo(p, p + d); lineTo(p, p); lineTo(p + d, p) }, color, style = stroke)
        // Top-right
        drawPath(Path().apply { moveTo(q - d, p); lineTo(q, p); lineTo(q, p + d) }, color, style = stroke)
        // Bottom-left
        drawPath(Path().apply { moveTo(p, q - d); lineTo(p, q); lineTo(p + d, q) }, color, style = stroke)
        // Bottom-right
        drawPath(Path().apply { moveTo(q - d, q); lineTo(q, q); lineTo(q, q - d) }, color, style = stroke)
    }
}

@Composable
fun ImmersiveIcon(color: Color, size: Dp = 17.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.105f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.14f, h * 0.22f),
            size = Size(w * 0.72f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
            style = stroke
        )
        // Small play triangle inside
        val tri = Path().apply {
            moveTo(w * 0.43f, h * 0.38f)
            lineTo(w * 0.62f, h * 0.50f)
            lineTo(w * 0.43f, h * 0.62f)
            close()
        }
        drawPath(tri, color = color)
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
