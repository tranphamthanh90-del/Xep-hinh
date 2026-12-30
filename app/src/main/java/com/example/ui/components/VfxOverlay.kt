package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import com.example.game.BOARD_SIZE
import com.example.game.ExplosionPower
import com.example.game.VfxCommand
import kotlinx.coroutines.flow.SharedFlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private enum class ParticleShape { CIRCLE, DIAMOND, SHARD, SPARK, SMOKE }

private class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val size: Float,
    val color: Color,
    val alpha: Float,
    var life: Float,
    val maxLife: Float,
    val gravity: Float,
    var rotation: Float,
    val vr: Float,
    val shape: ParticleShape,
)

private class Shockwave(
    val x: Float,
    val y: Float,
    var radius: Float,
    val maxRadius: Float,
    var alpha: Float,
    val color: Color,
    val lineWidth: Float,
)

private class BeamEffect(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    var life: Float,
    val maxLife: Float,
    val color: Color,
    val widthPx: Float,
)

private class FloatingScoreText(
    val x: Float,
    var y: Float,
    val vy: Float,
    val text: String,
    val color: Color,
    val stroke: Color,
    val sizePx: Float,
    var life: Float,
    val maxLife: Float,
)

private class VfxState {
    val particles = mutableListOf<Particle>()
    val shockwaves = mutableListOf<Shockwave>()
    val beams = mutableListOf<BeamEffect>()
    val texts = mutableListOf<FloatingScoreText>()
    var boardWidthPx: Float = 0f
    var shakeIntensity: Float = 0f

    val hasActiveEffects: Boolean
        get() = particles.isNotEmpty() || shockwaves.isNotEmpty() || beams.isNotEmpty() || texts.isNotEmpty() || shakeIntensity > 0.1f

    private fun cellCenter(r: Int, c: Int): Pair<Offset, Float> {
        val boardPx = boardWidthPx
        if (boardPx <= 0f) return Offset.Zero to 0f
        val cellPx = boardPx / BOARD_SIZE
        return Offset((c + 0.5f) * cellPx, (r + 0.5f) * cellPx) to cellPx
    }

    fun applyCommand(cmd: VfxCommand, density: Float) {
        when (cmd) {
            VfxCommand.ClearAll -> {
                particles.clear()
                shockwaves.clear()
                beams.clear()
                texts.clear()
                shakeIntensity = 0f
            }

            is VfxCommand.ScreenShake -> {
                shakeIntensity = maxOf(shakeIntensity, cmd.intensity * density)
            }

            is VfxCommand.Beam -> {
                val (p1, cellPx) = cellCenter(cmd.r1, cmd.c1)
                val (p2, _) = cellCenter(cmd.r2, cmd.c2)
                if (cellPx <= 0f) return
                beams.add(
                    BeamEffect(
                        x1 = p1.x,
                        y1 = p1.y,
                        x2 = p2.x,
                        y2 = p2.y,
                        life = 0f,
                        maxLife = 0.28f,
                        color = cmd.color,
                        widthPx = cmd.widthDp * density,
                    )
                )
            }

            is VfxCommand.FloatingText -> {
                val (center, cellPx) = cellCenter(cmd.r, cmd.c)
                if (cellPx <= 0f) return
                texts.add(
                    FloatingScoreText(
                        x = center.x,
                        y = center.y,
                        vy = -58f * density,
                        text = cmd.text,
                        color = cmd.color,
                        stroke = cmd.stroke,
                        sizePx = cmd.sizeSp * density,
                        life = 0f,
                        maxLife = 0.78f,
                    )
                )
            }

            is VfxCommand.Explosion -> {
                val (center, cellPx) = cellCenter(cmd.r, cmd.c)
                if (cellPx <= 0f) return
                val count = when (cmd.power) {
                    ExplosionPower.BOMB -> 30
                    ExplosionPower.LINE -> 18
                    ExplosionPower.ICE -> 14
                    ExplosionPower.NORMAL -> 11
                }

                if (cmd.power == ExplosionPower.BOMB || cmd.power == ExplosionPower.NORMAL) {
                    shockwaves.add(
                        Shockwave(
                            x = center.x,
                            y = center.y,
                            radius = cellPx * 0.18f,
                            maxRadius = cellPx * if (cmd.power == ExplosionPower.BOMB) 2.3f else 1.15f,
                            alpha = if (cmd.power == ExplosionPower.BOMB) 0.95f else 0.72f,
                            color = if (cmd.power == ExplosionPower.BOMB) Color(0xFFFEF08A) else cmd.color,
                            lineWidth = (if (cmd.power == ExplosionPower.BOMB) 4.5f else 2.5f) * density,
                        )
                    )
                    val smokeCount = if (cmd.power == ExplosionPower.BOMB) 8 else 3
                    for (i in 0 until smokeCount) {
                        val ang = Random.nextFloat() * (2f * PI.toFloat())
                        val spd = (Random.nextFloat() * 0.9f + 0.2f) * (if (cmd.power == ExplosionPower.BOMB) 45f else 22f) * density
                        particles.add(
                            Particle(
                                x = center.x + cos(ang) * cellPx * 0.18f,
                                y = center.y + sin(ang) * cellPx * 0.18f,
                                vx = cos(ang) * spd,
                                vy = sin(ang) * spd - 12f * density,
                                size = cellPx * (if (cmd.power == ExplosionPower.BOMB) 0.56f else 0.35f) * (0.8f + Random.nextFloat() * 0.45f),
                                color = if (i % 2 == 0) Color(0xFFFEF9C3) else Color(0xFFFDBA74),
                                alpha = if (cmd.power == ExplosionPower.BOMB) 0.82f else 0.55f,
                                life = 0f,
                                maxLife = if (cmd.power == ExplosionPower.BOMB) 0.56f else 0.34f,
                                gravity = -18f * density,
                                rotation = 0f,
                                vr = 0f,
                                shape = ParticleShape.SMOKE,
                            )
                        )
                    }
                }

                val shapePool = if (cmd.power == ExplosionPower.ICE) {
                    arrayOf(ParticleShape.SHARD, ParticleShape.SPARK)
                } else {
                    arrayOf(ParticleShape.DIAMOND, ParticleShape.CIRCLE, ParticleShape.SPARK)
                }
                for (i in 0 until count) {
                    val ang = Random.nextFloat() * (2f * PI.toFloat())
                    val speed = (65f + Random.nextFloat() * if (cmd.power == ExplosionPower.BOMB) 250f else 160f) * (cellPx / 46f)
                    val pCol = when {
                        cmd.power == ExplosionPower.ICE -> if (i % 2 == 0) Color(0xFFE0F2FE) else Color(0xFF7DD3FC)
                        i % 4 == 0 -> Color(0xFFFEF08A)
                        else -> cmd.color
                    }
                    particles.add(
                        Particle(
                            x = center.x,
                            y = center.y,
                            vx = cos(ang) * speed,
                            vy = sin(ang) * speed - (if (cmd.power == ExplosionPower.ICE) 40f else 65f) * (cellPx / 46f),
                            size = ((if (cmd.power == ExplosionPower.ICE) 4.2f else 3.8f) + Random.nextFloat() * if (cmd.power == ExplosionPower.BOMB) 6f else 4f) * density,
                            color = pCol,
                            alpha = 1f,
                            life = 0f,
                            maxLife = 0.42f + Random.nextFloat() * 0.34f,
                            gravity = (if (cmd.power == ExplosionPower.ICE) 440f else 320f) * (cellPx / 46f),
                            rotation = Random.nextFloat() * 360f,
                            vr = (Random.nextFloat() - 0.5f) * 540f,
                            shape = shapePool[Random.nextInt(shapePool.size)],
                        )
                    )
                }
            }
        }
    }

    fun step(dt: Float, density: Float): Offset {
        // Screen shake decay
        val shakeOffset = if (shakeIntensity > 0.25f) {
            val sx = (Random.nextFloat() - 0.5f) * shakeIntensity * 2f
            val sy = (Random.nextFloat() - 0.5f) * shakeIntensity * 2f
            shakeIntensity = (shakeIntensity - dt * 36f * density).coerceAtLeast(0f)
            Offset(sx, sy)
        } else {
            shakeIntensity = 0f
            Offset.Zero
        }

        // Beams
        val bIter = beams.listIterator()
        while (bIter.hasNext()) {
            val b = bIter.next()
            b.life += dt
            if (b.life >= b.maxLife) bIter.remove()
        }

        // Shockwaves
        val sIter = shockwaves.listIterator()
        while (sIter.hasNext()) {
            val sw = sIter.next()
            sw.radius += (sw.maxRadius - sw.radius) * min(1f, dt * 11f)
            sw.alpha -= dt * 2.4f
            if (sw.alpha <= 0f) sIter.remove()
        }

        // Particles
        val pIter = particles.listIterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            p.life += dt
            if (p.life >= p.maxLife) {
                pIter.remove()
            } else {
                p.vy += p.gravity * dt
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.rotation += p.vr * dt
            }
        }

        // Floating texts
        val tIter = texts.listIterator()
        while (tIter.hasNext()) {
            val tx = tIter.next()
            tx.life += dt
            if (tx.life >= tx.maxLife) {
                tIter.remove()
            } else {
                val progress = tx.life / tx.maxLife
                tx.y += tx.vy * dt * (1f - progress * 0.55f)
            }
        }

        return shakeOffset
    }
}

@Composable
fun VfxOverlay(
    vfxCommands: SharedFlow<VfxCommand>,
    boardWidthPx: Float,
    onShakeOffsetChange: (Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current.density
    val state = remember { VfxState() }
    state.boardWidthPx = boardWidthPx

    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(vfxCommands, density) {
        vfxCommands.collect { cmd ->
            state.applyCommand(cmd, density)
            frameTick++
        }
    }

    LaunchedEffect(density) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (lastNanos == 0L) 0.016f else min(0.05f, (now - lastNanos) / 1_000_000_000f)
                lastNanos = now
                if (state.hasActiveEffects) {
                    val shake = state.step(dt, density)
                    onShakeOffsetChange(shake)
                    frameTick = now
                } else {
                    onShakeOffsetChange(Offset.Zero)
                }
            }
        }
    }

    val strokePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            strokeJoin = Paint.Join.ROUND
        }
    }
    val fillPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Canvas(modifier = modifier) {
        // Observe frameTick to trigger redraw at 60fps while effects are active
        @Suppress("UNUSED_EXPRESSION")
        frameTick

        // Laser beams
        for (b in state.beams) {
            val t = (1f - b.life / b.maxLife).coerceIn(0f, 1f)
            drawLine(
                color = b.color.copy(alpha = t * 0.45f),
                start = Offset(b.x1, b.y1),
                end = Offset(b.x2, b.y2),
                strokeWidth = b.widthPx * 1.55f * t,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = b.color.copy(alpha = t),
                start = Offset(b.x1, b.y1),
                end = Offset(b.x2, b.y2),
                strokeWidth = b.widthPx * t,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = Color.White.copy(alpha = t),
                start = Offset(b.x1, b.y1),
                end = Offset(b.x2, b.y2),
                strokeWidth = b.widthPx * 0.42f * t,
                cap = StrokeCap.Round,
            )
        }

        // Shockwaves
        for (sw in state.shockwaves) {
            drawCircle(
                color = sw.color.copy(alpha = sw.alpha.coerceIn(0f, 1f)),
                radius = sw.radius,
                center = Offset(sw.x, sw.y),
                style = Stroke(width = sw.lineWidth),
            )
        }

        // Particles
        for (p in state.particles) {
            val progress = (p.life / p.maxLife).coerceIn(0f, 1f)
            val a = (p.alpha * (1f - progress)).coerceIn(0f, 1f)
            val center = Offset(p.x, p.y)
            when (p.shape) {
                ParticleShape.SMOKE -> {
                    val r = (p.size * (0.7f + progress * 0.65f)).coerceAtLeast(1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Color.White.copy(alpha = a),
                                0.45f to p.color.copy(alpha = a),
                                1.0f to Color(0xFFFB923C).copy(alpha = 0f),
                            ),
                            center = center,
                            radius = r,
                        ),
                        radius = r,
                        center = center,
                    )
                }

                ParticleShape.DIAMOND -> {
                    rotate(degrees = p.rotation, pivot = center) {
                        val path = Path().apply {
                            moveTo(p.x, p.y - p.size)
                            lineTo(p.x + p.size * 0.85f, p.y)
                            lineTo(p.x, p.y + p.size)
                            lineTo(p.x - p.size * 0.85f, p.y)
                            close()
                        }
                        drawPath(path, color = p.color.copy(alpha = a))
                        drawPath(path, color = Color.White.copy(alpha = a * 0.85f), style = Stroke(1.2f))
                    }
                }

                ParticleShape.SHARD -> {
                    rotate(degrees = p.rotation, pivot = center) {
                        val path = Path().apply {
                            moveTo(p.x - p.size, p.y - p.size * 0.4f)
                            lineTo(p.x + p.size, p.y)
                            lineTo(p.x - p.size * 0.2f, p.y + p.size)
                            close()
                        }
                        drawPath(path, color = p.color.copy(alpha = a))
                    }
                }

                ParticleShape.SPARK -> {
                    rotate(degrees = p.rotation, pivot = center) {
                        val sparkColor = Color(0xFFFFFDE7).copy(alpha = a)
                        drawRect(
                            color = sparkColor,
                            topLeft = Offset(p.x - p.size * 0.35f, p.y - p.size),
                            size = Size(p.size * 0.7f, p.size * 2f),
                        )
                        drawRect(
                            color = sparkColor,
                            topLeft = Offset(p.x - p.size, p.y - p.size * 0.35f),
                            size = Size(p.size * 2f, p.size * 0.7f),
                        )
                    }
                }

                ParticleShape.CIRCLE -> {
                    drawCircle(
                        color = p.color.copy(alpha = a),
                        radius = p.size * 0.65f,
                        center = center,
                    )
                }
            }
        }

        // Outlined floating score popups
        if (state.texts.isNotEmpty()) {
            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas
                for (tx in state.texts) {
                    val progress = (tx.life / tx.maxLife).coerceIn(0f, 1f)
                    val alpha = if (progress > 0.65f) ((1f - progress) / 0.35f).coerceIn(0f, 1f) else 1f
                    val scale = if (progress < 0.2f) 0.6f + progress * 2.6f else 1.05f
                    val textSize = tx.sizePx * scale
                    strokePaint.textSize = textSize
                    strokePaint.strokeWidth = 4.2f * density
                    strokePaint.color = tx.stroke.copy(alpha = alpha).toArgb()
                    fillPaint.textSize = textSize
                    fillPaint.color = tx.color.copy(alpha = alpha).toArgb()
                    native.drawText(tx.text, tx.x, tx.y, strokePaint)
                    native.drawText(tx.text, tx.x, tx.y, fillPaint)
                }
            }
        }
    }
}
