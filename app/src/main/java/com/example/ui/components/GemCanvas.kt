package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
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
import com.example.game.GemColor
import com.example.game.SpecialType
import com.example.ui.theme.ChainDark
import com.example.ui.theme.ChainLight

@Composable
fun GemGraphic(
    color: GemColor,
    special: SpecialType,
    modifier: Modifier = Modifier,
    locked: Boolean = false,
) {
    Canvas(modifier = modifier) {
        drawGem(color, special)
        if (locked) {
            drawChainLock()
        }
    }
}

fun DrawScope.drawGem(color: GemColor, special: SpecialType) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val sx = w / 100f
    val sy = h / 100f
    val s = minOf(sx, sy)

    fun pt(x: Float, y: Float) = Offset(x * sx, y * sy)
    fun poly(vararg coords: Pair<Float, Float>): Path = Path().apply {
        moveTo(coords[0].first * sx, coords[0].second * sy)
        for (i in 1 until coords.size) {
            lineTo(coords[i].first * sx, coords[i].second * sy)
        }
        close()
    }

    if (special == SpecialType.COLOR) {
        // Radiant 5-point rainbow star
        val star = poly(
            50f to 6f, 62f to 36f, 94f to 38f, 69f to 58f, 78f to 90f,
            50f to 72f, 22f to 90f, 31f to 58f, 6f to 38f, 38f to 36f,
        )
        val rainbowBrush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to Color.White,
                0.28f to Color(0xFFFDE047),
                0.56f to Color(0xFFEC4899),
                0.82f to Color(0xFF3B82F6),
                1.00f to Color(0xFF1E1B4B),
            ),
            center = pt(38f, 32f),
            radius = 65f * s,
        )
        drawPath(star, brush = rainbowBrush)
        drawPath(
            star,
            color = Color(0xFFFEF9C3),
            style = Stroke(width = 3.5f * s, join = StrokeJoin.Round),
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.88f),
            radius = 17f * s,
            center = pt(50f, 50f),
        )
        drawCircle(
            color = Color(0xFFFEF08A),
            radius = 6f * s,
            center = pt(44f, 43f),
        )
        val sparkle = poly(
            50f to 20f, 56f to 44f, 80f to 50f, 56f to 56f,
            50f to 80f, 44f to 56f, 20f to 50f, 44f to 44f,
        )
        drawPath(sparkle, color = Color.White.copy(alpha = 0.38f))
        return
    }

    val outerBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to color.light,
            0.40f to color.main,
            1.0f to color.dark,
        ),
        start = pt(15f, 5f),
        end = pt(85f, 95f),
    )
    val innerBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to Color.White.copy(alpha = 0.72f),
            0.45f to color.main.copy(alpha = 0.90f),
            1.0f to color.dark.copy(alpha = 0.85f),
        ),
        start = pt(20f, 15f),
        end = pt(80f, 85f),
    )

    when (color) {
        GemColor.EMERALD -> {
            // 0: Emerald Diamond
            val outer = poly(50f to 6f, 92f to 50f, 50f to 94f, 8f to 50f)
            val inner = poly(50f to 23f, 75f to 50f, 50f to 77f, 25f to 50f)
            drawPath(outer, brush = outerBrush)
            drawPath(outer, color = color.stroke, style = Stroke(2.5f * s, join = StrokeJoin.Round))
            drawPath(inner, brush = innerBrush)
            drawPath(inner, color = color.dark.copy(alpha = 0.45f), style = Stroke(1.5f * s))
            drawPath(poly(50f to 6f, 75f to 50f, 50f to 23f), color = Color.White.copy(alpha = 0.36f))
            drawPath(poly(50f to 6f, 25f to 50f, 8f to 50f), color = Color.White.copy(alpha = 0.22f))
            drawPath(poly(50f to 94f, 75f to 50f, 92f to 50f), color = Color.Black.copy(alpha = 0.24f))
            drawCircle(Color.White.copy(alpha = 0.82f), radius = 5f * s, center = pt(38f, 34f))
        }

        GemColor.RUBY -> {
            // 1: Ruby Cushion rounded square
            drawRoundRect(
                brush = outerBrush,
                topLeft = pt(11f, 11f),
                size = Size(78f * sx, 78f * sy),
                cornerRadius = CornerRadius(18f * s, 18f * s),
            )
            drawRoundRect(
                color = color.stroke,
                topLeft = pt(11f, 11f),
                size = Size(78f * sx, 78f * sy),
                cornerRadius = CornerRadius(18f * s, 18f * s),
                style = Stroke(2.5f * s),
            )
            drawRoundRect(
                brush = innerBrush,
                topLeft = pt(24f, 24f),
                size = Size(52f * sx, 52f * sy),
                cornerRadius = CornerRadius(11f * s, 11f * s),
            )
            drawRoundRect(
                color = color.dark.copy(alpha = 0.45f),
                topLeft = pt(24f, 24f),
                size = Size(52f * sx, 52f * sy),
                cornerRadius = CornerRadius(11f * s, 11f * s),
                style = Stroke(1.5f * s),
            )
            val topHighlight = Path().apply {
                moveTo(16f * sx, 27f * sy)
                quadraticTo(20f * sx, 15f * sy, 32f * sx, 14f * sy)
                lineTo(70f * sx, 14f * sy)
                lineTo(62f * sx, 25f * sy)
                lineTo(26f * sx, 25f * sy)
                close()
            }
            drawPath(topHighlight, color = Color.White.copy(alpha = 0.40f))
            val bottomShadow = Path().apply {
                moveTo(24f * sx, 76f * sy)
                lineTo(76f * sx, 76f * sy)
                lineTo(86f * sx, 85f * sy)
                quadraticTo(78f * sx, 89f * sy, 68f * sx, 89f * sy)
                lineTo(32f * sx, 89f * sy)
                quadraticTo(22f * sx, 89f * sy, 15f * sx, 84f * sy)
                close()
            }
            drawPath(bottomShadow, color = Color.Black.copy(alpha = 0.28f))
            rotate(degrees = -24f, pivot = pt(36f, 33f)) {
                drawOval(
                    color = Color.White.copy(alpha = 0.82f),
                    topLeft = pt(28f, 28.5f),
                    size = Size(16f * sx, 9f * sy),
                )
            }
        }

        GemColor.AMBER -> {
            // 2: Amber Inverted Triangle
            val outer = poly(10f to 16f, 90f to 16f, 50f to 92f)
            val inner = poly(24f to 26f, 76f to 26f, 50f to 74f)
            drawPath(outer, brush = outerBrush)
            drawPath(outer, color = color.stroke, style = Stroke(2.8f * s, join = StrokeJoin.Round))
            drawPath(inner, brush = innerBrush)
            drawPath(inner, color = color.dark.copy(alpha = 0.45f), style = Stroke(1.5f * s))
            drawPath(poly(10f to 16f, 90f to 16f, 76f to 26f, 24f to 26f), color = Color.White.copy(alpha = 0.46f))
            drawPath(poly(90f to 16f, 50f to 92f, 50f to 74f, 76f to 26f), color = Color.Black.copy(alpha = 0.25f))
            drawOval(
                color = Color.White.copy(alpha = 0.85f),
                topLeft = pt(29f, 28f),
                size = Size(18f * sx, 8f * sy),
            )
        }

        GemColor.SAPPHIRE -> {
            // 3: Sapphire Octagon
            val outer = poly(
                31f to 9f, 69f to 9f, 91f to 31f, 91f to 69f,
                69f to 91f, 31f to 91f, 9f to 69f, 9f to 31f,
            )
            val inner = poly(
                36f to 24f, 64f to 24f, 76f to 36f, 76f to 64f,
                64f to 76f, 36f to 76f, 24f to 64f, 24f to 36f,
            )
            drawPath(outer, brush = outerBrush)
            drawPath(outer, color = color.stroke, style = Stroke(2.6f * s, join = StrokeJoin.Round))
            drawPath(inner, brush = innerBrush)
            drawPath(inner, color = color.dark.copy(alpha = 0.40f), style = Stroke(1.5f * s))
            drawPath(poly(31f to 9f, 69f to 9f, 64f to 24f, 36f to 24f), color = Color.White.copy(alpha = 0.44f))
            drawPath(poly(91f to 31f, 91f to 69f, 76f to 64f, 76f to 36f), color = Color.Black.copy(alpha = 0.22f))
            drawRoundRect(
                color = Color.White.copy(alpha = 0.72f),
                topLeft = pt(33f, 29f),
                size = Size(22f * sx, 9f * sy),
                cornerRadius = CornerRadius(4.5f * s, 4.5f * s),
            )
        }

        GemColor.CITRINE -> {
            // 4: Citrine Vertical Hexagon
            val outer = poly(50f to 7f, 87f to 28f, 87f to 72f, 50f to 93f, 13f to 72f, 13f to 28f)
            val inner = poly(50f to 23f, 73f to 36f, 73f to 64f, 50f to 77f, 27f to 64f, 27f to 36f)
            drawPath(outer, brush = outerBrush)
            drawPath(outer, color = color.stroke, style = Stroke(2.6f * s, join = StrokeJoin.Round))
            drawPath(inner, brush = innerBrush)
            drawPath(inner, color = color.dark.copy(alpha = 0.40f), style = Stroke(1.5f * s))
            drawPath(poly(50f to 7f, 87f to 28f, 73f to 36f, 50f to 23f), color = Color.White.copy(alpha = 0.38f))
            drawPath(poly(50f to 7f, 13f to 28f, 27f to 36f, 50f to 23f), color = Color.White.copy(alpha = 0.52f))
            drawPath(poly(50f to 93f, 87f to 72f, 73f to 64f, 50f to 77f), color = Color.Black.copy(alpha = 0.25f))
            drawCircle(Color.White.copy(alpha = 0.86f), radius = 5f * s, center = pt(40f, 36f))
        }

        GemColor.AMETHYST -> {
            // 5: Amethyst Teardrop
            val outer = Path().apply {
                moveTo(50f * sx, 7f * sy)
                cubicTo(62f * sx, 25f * sy, 87f * sx, 44f * sy, 87f * sx, 64f * sy)
                cubicTo(87f * sx, 82f * sy, 70f * sx, 93f * sy, 50f * sx, 93f * sy)
                cubicTo(30f * sx, 93f * sy, 13f * sx, 82f * sy, 13f * sx, 64f * sy)
                cubicTo(13f * sx, 44f * sy, 38f * sx, 25f * sy, 50f * sx, 7f * sy)
                close()
            }
            val inner = Path().apply {
                moveTo(50f * sx, 25f * sy)
                cubicTo(59f * sx, 39f * sy, 72f * sx, 51f * sy, 72f * sx, 64f * sy)
                cubicTo(72f * sx, 74f * sy, 62f * sx, 81f * sy, 50f * sx, 81f * sy)
                cubicTo(38f * sx, 81f * sy, 28f * sx, 74f * sy, 28f * sx, 64f * sy)
                cubicTo(28f * sx, 51f * sy, 41f * sx, 39f * sy, 50f * sx, 25f * sy)
                close()
            }
            drawPath(outer, brush = outerBrush)
            drawPath(outer, color = color.stroke, style = Stroke(2.6f * s, join = StrokeJoin.Round))
            drawPath(inner, brush = innerBrush)
            drawPath(inner, color = color.dark.copy(alpha = 0.35f), style = Stroke(1.5f * s))
            rotate(degrees = 18f, pivot = pt(38f, 52f)) {
                drawOval(
                    color = Color.White.copy(alpha = 0.65f),
                    topLeft = pt(31.5f, 40f),
                    size = Size(13f * sx, 24f * sy),
                )
            }
            drawCircle(Color.White.copy(alpha = 0.90f), radius = 3.5f * s, center = pt(48f, 24f))
        }
    }

    // Special gem overlays
    when (special) {
        SpecialType.H_LINE -> {
            drawRoundRect(
                color = Color(0xFFFEF08A).copy(alpha = 0.38f),
                topLeft = pt(4f, 42f),
                size = Size(92f * sx, 16f * sy),
                cornerRadius = CornerRadius(8f * s, 8f * s),
            )
            drawRoundRect(
                color = Color.White,
                topLeft = pt(4f, 42f),
                size = Size(92f * sx, 16f * sy),
                cornerRadius = CornerRadius(8f * s, 8f * s),
                style = Stroke(2.5f * s),
            )
            drawPath(poly(10f to 50f, 26f to 38f, 26f to 62f), color = Color.White)
            drawPath(poly(90f to 50f, 74f to 38f, 74f to 62f), color = Color.White)
        }

        SpecialType.V_LINE -> {
            drawRoundRect(
                color = Color(0xFFFEF08A).copy(alpha = 0.38f),
                topLeft = pt(42f, 4f),
                size = Size(16f * sx, 92f * sy),
                cornerRadius = CornerRadius(8f * s, 8f * s),
            )
            drawRoundRect(
                color = Color.White,
                topLeft = pt(42f, 4f),
                size = Size(16f * sx, 92f * sy),
                cornerRadius = CornerRadius(8f * s, 8f * s),
                style = Stroke(2.5f * s),
            )
            drawPath(poly(50f to 10f, 38f to 26f, 62f to 26f), color = Color.White)
            drawPath(poly(50f to 90f, 38f to 74f, 62f to 74f), color = Color.White)
        }

        SpecialType.BOMB -> {
            drawCircle(
                color = Color(0xFFFEF08A),
                radius = 42f * s,
                center = pt(50f, 50f),
                style = Stroke(
                    width = 4.5f * s,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f * s, 6f * s)),
                ),
            )
            drawCircle(
                color = Color(0xFFFEF08A).copy(alpha = 0.20f),
                radius = 35f * s,
                center = pt(50f, 50f),
            )
            drawCircle(
                color = Color.White,
                radius = 35f * s,
                center = pt(50f, 50f),
                style = Stroke(2f * s),
            )
            drawCircle(Color(0xFFFB923C), radius = 6f * s, center = pt(50f, 10f))
            drawCircle(Color.White, radius = 6f * s, center = pt(50f, 10f), style = Stroke(2f * s))
        }

        SpecialType.NONE, SpecialType.COLOR -> Unit
    }
}

private fun DrawScope.drawChainLock() {
    val s = minOf(size.width, size.height) / 60f
    val pad = 6f * s
    drawLine(
        color = ChainLight,
        start = Offset(pad, pad),
        end = Offset(size.width - pad, size.height - pad),
        strokeWidth = 5.5f * s,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = ChainLight,
        start = Offset(size.width - pad, pad),
        end = Offset(pad, size.height - pad),
        strokeWidth = 5.5f * s,
        cap = StrokeCap.Round,
    )
    val dash = PathEffect.dashPathEffect(floatArrayOf(4f * s, 4f * s))
    drawLine(
        color = ChainDark,
        start = Offset(pad, pad),
        end = Offset(size.width - pad, size.height - pad),
        strokeWidth = 2.5f * s,
        pathEffect = dash,
    )
    drawLine(
        color = ChainDark,
        start = Offset(size.width - pad, pad),
        end = Offset(pad, size.height - pad),
        strokeWidth = 2.5f * s,
        pathEffect = dash,
    )
}
