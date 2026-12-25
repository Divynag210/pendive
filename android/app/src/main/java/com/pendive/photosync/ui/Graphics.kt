package com.pendive.photosync.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.sin

/** A phone sending photos along an arc into a pendrive. */
@Composable
fun HeroIllustration(syncing: Boolean, modifier: Modifier = Modifier) {
    val speed by rememberUpdatedState(if (syncing) 0.75f else 0.22f)
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                time = (time + (now - last) / 1_000_000_000f * speed) % 1000f
                last = now
            }
        }
    }

    Canvas(modifier) {
        val unit = size.height / 100f
        val phone = Offset(size.width * 0.17f, size.height * 0.56f)
        val drive = Offset(size.width * 0.83f, size.height * 0.60f)
        val start = Offset(phone.x + 20 * unit, phone.y - 12 * unit)
        val end = Offset(drive.x - 4 * unit, drive.y - 40 * unit)
        val control = Offset(size.width * 0.5f, -size.height * 0.22f)

        // Soft glow behind each device
        for (center in listOf(phone, drive)) {
            drawCircle(Color.White.copy(alpha = 0.08f), 48 * unit, center)
            drawCircle(Color.White.copy(alpha = 0.07f), 36 * unit, center)
        }

        val track = Path().apply {
            moveTo(start.x, start.y)
            quadraticTo(control.x, control.y, end.x, end.y)
        }
        drawPath(
            track,
            Color.White.copy(alpha = 0.45f),
            style = Stroke(
                width = 1.6f * unit,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(2 * unit, 5 * unit), -time * 60 * unit)
            )
        )

        drawPhone(phone, unit)
        drawPendrive(drive, unit, time)

        val accents = listOf(Amber, Coral, Teal)
        for (index in accents.indices) {
            val t = (time + index / 3f) % 1f
            val point = bezier(start, control, end, t)
            val fade = (minOf(t, 1f - t) * 6f).coerceIn(0f, 1f)
            drawPhotoCard(point, unit * (0.8f + 0.35f * sin(t * PI).toFloat()), -18f + 36f * t, accents[index], fade)
        }
    }
}

private fun bezier(a: Offset, b: Offset, c: Offset, t: Float): Offset {
    val u = 1f - t
    return Offset(
        u * u * a.x + 2 * u * t * b.x + t * t * c.x,
        u * u * a.y + 2 * u * t * b.y + t * t * c.y
    )
}

private fun DrawScope.drawPhone(center: Offset, unit: Float) {
    val body = Size(40 * unit, 72 * unit)
    val topLeft = Offset(center.x - body.width / 2, center.y - body.height / 2)
    drawRoundRect(Color.White, topLeft, body, CornerRadius(8 * unit))
    val screen = Offset(topLeft.x + 3 * unit, topLeft.y + 3 * unit)
    drawRoundRect(
        Brush.verticalGradient(listOf(Indigo, Violet), startY = screen.y, endY = screen.y + 66 * unit),
        screen,
        Size(34 * unit, 66 * unit),
        CornerRadius(6 * unit)
    )
    val tiles = listOf(Amber, Teal, Coral, Mint, Coral, Amber, Teal, Mint, Amber)
    tiles.forEachIndexed { index, color ->
        drawRoundRect(
            color,
            Offset(screen.x + (3 + index % 3 * 10) * unit, screen.y + (14 + index / 3 * 12) * unit),
            Size(8 * unit, 10 * unit),
            CornerRadius(2 * unit)
        )
    }
    drawRoundRect(
        Color.White.copy(alpha = 0.8f),
        Offset(center.x - 7 * unit, screen.y + 4 * unit),
        Size(14 * unit, 3 * unit),
        CornerRadius(2 * unit)
    )
}

private fun DrawScope.drawPendrive(center: Offset, unit: Float, time: Float) {
    // Metal plug
    drawRoundRect(
        Color(0xFFE4E8F5),
        Offset(center.x - 10 * unit, center.y - 36 * unit),
        Size(20 * unit, 20 * unit),
        CornerRadius(2 * unit)
    )
    for (dx in listOf(-6f, 2f)) {
        drawRect(Indigo, Offset(center.x + dx * unit, center.y - 31 * unit), Size(4 * unit, 5 * unit))
    }
    val topLeft = Offset(center.x - 16 * unit, center.y - 20 * unit)
    drawRoundRect(
        Brush.linearGradient(
            listOf(Mint, Teal),
            start = topLeft,
            end = Offset(topLeft.x + 32 * unit, topLeft.y + 54 * unit)
        ),
        topLeft,
        Size(32 * unit, 54 * unit),
        CornerRadius(9 * unit)
    )
    drawRoundRect(
        Color.White.copy(alpha = 0.45f),
        Offset(topLeft.x + 5 * unit, topLeft.y + 6 * unit),
        Size(5 * unit, 32 * unit),
        CornerRadius(3 * unit)
    )
    val blink = 0.35f + 0.65f * (0.5f + 0.5f * sin(time * 2 * PI * 3).toFloat())
    drawCircle(Color.White.copy(alpha = blink), 3 * unit, Offset(center.x, center.y + 24 * unit))
}

private fun DrawScope.drawPhotoCard(center: Offset, unit: Float, degrees: Float, accent: Color, alpha: Float) {
    rotate(degrees, center) {
        val topLeft = Offset(center.x - 11 * unit, center.y - 9 * unit)
        drawRoundRect(Color.White, topLeft, Size(22 * unit, 18 * unit), CornerRadius(3 * unit), alpha = alpha)
        drawRoundRect(
            accent,
            Offset(topLeft.x + 2 * unit, topLeft.y + 2 * unit),
            Size(18 * unit, 14 * unit),
            CornerRadius(2 * unit),
            alpha = alpha
        )
        drawCircle(Color.White, 2.2f * unit, Offset(topLeft.x + 6.5f * unit, topLeft.y + 6 * unit), alpha = alpha)
        val hill = Path().apply {
            moveTo(topLeft.x + 3 * unit, topLeft.y + 15 * unit)
            lineTo(topLeft.x + 10 * unit, topLeft.y + 8 * unit)
            lineTo(topLeft.x + 13 * unit, topLeft.y + 11 * unit)
            lineTo(topLeft.x + 15 * unit, topLeft.y + 9 * unit)
            lineTo(topLeft.x + 19 * unit, topLeft.y + 15 * unit)
            close()
        }
        drawPath(hill, Color.White, alpha = alpha * 0.9f)
    }
}

/** Circular progress with a colour sweep. */
@Composable
fun ProgressRing(fraction: Float, modifier: Modifier = Modifier) {
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    Canvas(modifier) {
        val stroke = size.minDimension * 0.09f
        val arc = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(stroke / 2, stroke / 2)
        drawArc(track, 0f, 360f, false, topLeft, arc, style = Stroke(stroke))
        // Turned so the colours begin at twelve o'clock.
        rotate(-90f) {
            drawArc(
                Brush.sweepGradient(listOf(Violet, Color(0xFF3D7BFF), Teal, Violet)),
                0f,
                360f * fraction.coerceIn(0f, 1f),
                false,
                topLeft,
                arc,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
        }
    }
}

/** A circle that pops in and then draws a tick, or an exclamation mark. */
@Composable
fun ResultMark(success: Boolean, modifier: Modifier = Modifier) {
    val drawn = remember { Animatable(0f) }
    LaunchedEffect(success) {
        drawn.snapTo(0f)
        drawn.animateTo(1f, tween(800, easing = FastOutSlowInEasing))
    }
    Canvas(modifier) {
        val colors = if (success) listOf(Teal, Color(0xFF2FD47A)) else listOf(Amber, Coral)
        val radius = size.minDimension / 2
        val grow = (drawn.value * 2).coerceAtMost(1f)
        drawCircle(colors[0].copy(alpha = 0.18f), radius * grow)
        drawCircle(Brush.linearGradient(colors), radius * 0.72f * grow)

        val line = ((drawn.value - 0.4f) / 0.6f).coerceIn(0f, 1f)
        if (line == 0f) return@Canvas
        val s = size.minDimension
        val style = Stroke(s * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        if (success) {
            val path = Path().apply {
                moveTo(s * 0.33f, s * 0.52f)
                val first = (line * 2).coerceAtMost(1f)
                lineTo(s * (0.33f + 0.12f * first), s * (0.52f + 0.12f * first))
                if (line > 0.5f) {
                    val second = (line - 0.5f) * 2
                    lineTo(s * (0.45f + 0.23f * second), s * (0.64f - 0.25f * second))
                }
            }
            drawPath(path, Color.White, style = style)
        } else {
            drawLine(
                Color.White, Offset(s * 0.5f, s * 0.33f), Offset(s * 0.5f, s * (0.33f + 0.22f * line)),
                s * 0.08f, StrokeCap.Round
            )
            drawCircle(Color.White, s * 0.045f * line, Offset(s * 0.5f, s * 0.68f))
        }
    }
}

/** Small pendrive badge for the drive card. */
@Composable
fun DriveGlyph(connected: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val unit = size.minDimension / 100f
        val colors = if (connected) listOf(Violet, Teal) else listOf(Color(0xFF9A97AE), Color(0xFFB9B6CC))
        drawRoundRect(Brush.linearGradient(colors), cornerRadius = CornerRadius(28 * unit))
        rotate(45f) {
            drawRoundRect(Color.White, Offset(39 * unit, 18 * unit), Size(22 * unit, 20 * unit), CornerRadius(3 * unit))
            drawRoundRect(Color.White, Offset(33 * unit, 36 * unit), Size(34 * unit, 46 * unit), CornerRadius(10 * unit))
            drawCircle(colors[0], 5 * unit, Offset(50 * unit, 68 * unit))
        }
    }
}
