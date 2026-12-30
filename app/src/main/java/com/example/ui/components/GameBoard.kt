package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.game.BOARD_SIZE
import com.example.game.BoosterKey
import com.example.game.Cell
import com.example.game.Gem
import com.example.game.GridPos
import com.example.game.VfxCommand
import com.example.ui.theme.BoardCellDark
import com.example.ui.theme.BoardCellLight
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.IceDeep
import com.example.ui.theme.IceLight
import com.example.ui.theme.IceMid
import com.example.ui.theme.OrangeActive
import kotlinx.coroutines.flow.SharedFlow
import kotlin.math.abs
import kotlin.math.roundToInt

private data class PositionedGem(
    val r: Int,
    val c: Int,
    val gem: Gem,
    val locked: Boolean,
)

@Composable
fun GameBoard(
    board: List<List<Cell>>,
    selected: GridPos?,
    hintCells: Set<GridPos>,
    activeBooster: BoosterKey?,
    vfxCommands: SharedFlow<VfxCommand>,
    onCellTap: (Int, Int) -> Unit,
    onCellSwipe: (GridPos, Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var boardWidthPx by remember { mutableFloatStateOf(0f) }
    var shakeOffset by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current

    val hintPulseTransition = rememberInfiniteTransition(label = "hintPulse")
    val hintScale by hintPulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.13f,
        animationSpec = infiniteRepeatable(
            animation = tween(450, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "hintScale",
    )

    val activeGems = remember(board) {
        buildList {
            for (r in 0 until BOARD_SIZE) {
                for (c in 0 until BOARD_SIZE) {
                    val cell = board[r][c]
                    val g = cell.gem
                    if (cell.active && g != null) {
                        add(PositionedGem(r, c, g, cell.locked))
                    }
                }
            }
        }.sortedBy { it.gem.id }
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .testTag("game_board")
            .onSizeChanged { boardWidthPx = it.width.toFloat() }
            .graphicsLayer {
                translationX = shakeOffset.x
                translationY = shakeOffset.y
            }
            .pointerInput(boardWidthPx, onCellTap, onCellSwipe) {
                val thresholdPx = with(density) { 18.dp.toPx() }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val width = boardWidthPx
                    if (width <= 0f) return@awaitEachGesture
                    val cellPx = width / BOARD_SIZE
                    val startC = (down.position.x / cellPx).toInt().coerceIn(0, BOARD_SIZE - 1)
                    val startR = (down.position.y / cellPx).toInt().coerceIn(0, BOARD_SIZE - 1)
                    val startPos = down.position
                    var swapped = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) {
                            if (!swapped) {
                                onCellTap(startR, startC)
                            }
                            break
                        }
                        if (!swapped) {
                            val dx = change.position.x - startPos.x
                            val dy = change.position.y - startPos.y
                            if (abs(dx) >= thresholdPx || abs(dy) >= thresholdPx) {
                                swapped = true
                                change.consume()
                                val dr = if (abs(dy) > abs(dx)) (if (dy > 0f) 1 else -1) else 0
                                val dc = if (abs(dx) >= abs(dy)) (if (dx > 0f) 1 else -1) else 0
                                onCellSwipe(GridPos(startR, startC), dr, dc)
                            }
                        }
                    }
                }
            },
    ) {
        // 1) Board cells, gold outer bevel borders, selection highlight & crystalline ice layers
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cellSize = size.width / BOARD_SIZE
            val goldStroke = 2.6.dp.toPx()
            val innerStroke = 1.dp.toPx()

            for (r in 0 until BOARD_SIZE) {
                for (c in 0 until BOARD_SIZE) {
                    val cell = board[r][c]
                    if (!cell.active) continue

                    val left = c * cellSize
                    val top = r * cellSize
                    val right = left + cellSize
                    val bottom = top + cellSize
                    val topActive = r > 0 && board[r - 1][c].active
                    val bottomActive = r < BOARD_SIZE - 1 && board[r + 1][c].active
                    val leftActive = c > 0 && board[r][c - 1].active
                    val rightActive = c < BOARD_SIZE - 1 && board[r][c + 1].active

                    val bg = if ((r + c) % 2 == 0) BoardCellDark else BoardCellLight
                    drawRect(
                        color = bg,
                        topLeft = Offset(left, top),
                        size = Size(cellSize, cellSize),
                    )

                    // Subtle inner grid separator or thick gold outer bevel
                    drawLine(
                        color = if (topActive) Color.White.copy(alpha = 0.08f) else GoldBright,
                        start = Offset(left, top),
                        end = Offset(right, top),
                        strokeWidth = if (topActive) innerStroke else goldStroke,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = if (bottomActive) Color.White.copy(alpha = 0.08f) else GoldDeep,
                        start = Offset(left, bottom),
                        end = Offset(right, bottom),
                        strokeWidth = if (bottomActive) innerStroke else goldStroke,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = if (leftActive) Color.White.copy(alpha = 0.08f) else GoldBright,
                        start = Offset(left, top),
                        end = Offset(left, bottom),
                        strokeWidth = if (leftActive) innerStroke else goldStroke,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = if (rightActive) Color.White.copy(alpha = 0.08f) else GoldDeep,
                        start = Offset(right, top),
                        end = Offset(right, bottom),
                        strokeWidth = if (rightActive) innerStroke else goldStroke,
                        cap = StrokeCap.Round,
                    )

                    // Ice overlay (1 layer frosted glass / 2 layers bright crystalline cracked ice)
                    if (cell.ice > 0) {
                        val inset = 2.dp.toPx()
                        val iceTopLeft = Offset(left + inset, top + inset)
                        val iceSize = Size(cellSize - inset * 2f, cellSize - inset * 2f)
                        val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        val iceBrush = if (cell.ice >= 2) {
                            Brush.linearGradient(
                                colors = listOf(
                                    IceLight.copy(alpha = 0.90f),
                                    IceMid.copy(alpha = 0.72f),
                                    IceDeep.copy(alpha = 0.85f),
                                ),
                                start = iceTopLeft,
                                end = Offset(left + cellSize, top + cellSize),
                            )
                        } else {
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFFE0F2FE).copy(alpha = 0.62f),
                                    Color(0xFF94A3B8).copy(alpha = 0.45f),
                                    Color(0xFFCBD5E1).copy(alpha = 0.62f),
                                ),
                                start = iceTopLeft,
                                end = Offset(left + cellSize, top + cellSize),
                            )
                        }
                        drawRoundRect(
                            brush = iceBrush,
                            topLeft = iceTopLeft,
                            size = iceSize,
                            cornerRadius = corner,
                        )
                        drawRoundRect(
                            color = if (cell.ice >= 2) Color.White.copy(alpha = 0.95f) else Color(0xFFE0F2FE).copy(alpha = 0.85f),
                            topLeft = iceTopLeft,
                            size = iceSize,
                            cornerRadius = corner,
                            style = Stroke(width = if (cell.ice >= 2) 2.dp.toPx() else 1.4.dp.toPx()),
                        )
                        if (cell.ice >= 2) {
                            drawLine(
                                color = Color.White.copy(alpha = 0.65f),
                                start = Offset(left + cellSize * 0.14f, top + cellSize * 0.86f),
                                end = Offset(left + cellSize * 0.46f, top + cellSize * 0.46f),
                                strokeWidth = 1.5.dp.toPx(),
                            )
                            drawLine(
                                color = Color.White.copy(alpha = 0.65f),
                                start = Offset(left + cellSize * 0.46f, top + cellSize * 0.46f),
                                end = Offset(left + cellSize * 0.60f, top + cellSize * 0.56f),
                                strokeWidth = 1.5.dp.toPx(),
                            )
                            drawLine(
                                color = Color.White.copy(alpha = 0.65f),
                                start = Offset(left + cellSize * 0.60f, top + cellSize * 0.56f),
                                end = Offset(left + cellSize * 0.86f, top + cellSize * 0.14f),
                                strokeWidth = 1.5.dp.toPx(),
                            )
                        }
                    }

                    // Selection glow or hammer target outline
                    if (selected?.r == r && selected.c == c) {
                        val selInset = 1.5.dp.toPx()
                        drawRect(
                            color = Color(0xFFFDE047).copy(alpha = 0.28f),
                            topLeft = Offset(left + selInset, top + selInset),
                            size = Size(cellSize - selInset * 2f, cellSize - selInset * 2f),
                        )
                        drawRect(
                            color = Color(0xFFFEF08A),
                            topLeft = Offset(left + selInset, top + selInset),
                            size = Size(cellSize - selInset * 2f, cellSize - selInset * 2f),
                            style = Stroke(width = 2.5.dp.toPx()),
                        )
                    } else if (activeBooster == BoosterKey.HAMMER) {
                        drawRect(
                            color = OrangeActive.copy(alpha = 0.5f),
                            topLeft = Offset(left + 1.dp.toPx(), top + 1.dp.toPx()),
                            size = Size(cellSize - 2.dp.toPx(), cellSize - 2.dp.toPx()),
                            style = Stroke(width = 1.2.dp.toPx()),
                        )
                    }
                }
            }
        }

        // 2) Smoothly animated gems layer
        if (boardWidthPx > 0f) {
            val cellPx = boardWidthPx / BOARD_SIZE
            val cellDp = with(density) { cellPx.toDp() }
            val gemPadDp = cellDp * 0.09f

            for (item in activeGems) {
                key(item.gem.id) {
                    val animRow by animateFloatAsState(
                        targetValue = item.r.toFloat(),
                        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                        label = "gemRow",
                    )
                    val animCol by animateFloatAsState(
                        targetValue = item.c.toFloat(),
                        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                        label = "gemCol",
                    )
                    val dropOffset = remember { Animatable(if (item.gem.newlySpawned) -1.35f else 0f) }
                    LaunchedEffect(Unit) {
                        if (dropOffset.value != 0f) {
                            dropOffset.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
                            )
                        }
                    }

                    val isSel = selected?.r == item.r && selected.c == item.c
                    val isHint = GridPos(item.r, item.c) in hintCells

                    val targetScale = when {
                        item.gem.popping -> 1.22f
                        isSel -> 1.12f
                        else -> 1.0f
                    }
                    val animScale by animateFloatAsState(
                        targetValue = targetScale,
                        animationSpec = tween(durationMillis = 140),
                        label = "gemScale",
                    )
                    val animAlpha by animateFloatAsState(
                        targetValue = if (item.gem.popping) 0.25f else 1.0f,
                        animationSpec = tween(durationMillis = 120),
                        label = "gemAlpha",
                    )

                    val finalScale = animScale * (if (isHint) hintScale else 1f)

                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (animCol * cellPx).roundToInt(),
                                    y = ((animRow + dropOffset.value) * cellPx).roundToInt(),
                                )
                            }
                            .size(cellDp)
                            .graphicsLayer {
                                scaleX = finalScale
                                scaleY = finalScale
                                alpha = animAlpha
                            },
                    ) {
                        GemGraphic(
                            color = item.gem.color,
                            special = item.gem.special,
                            locked = item.locked,
                            modifier = Modifier
                                .fillMaxSize()
                                .offset { IntOffset(0, 0) }
                                .graphicsLayer {
                                    val insetScale = 1f - (gemPadDp.value * 2f / cellDp.value).coerceIn(0f, 0.25f)
                                    scaleX = insetScale
                                    scaleY = insetScale
                                },
                        )
                    }
                }
            }
        }

        // 3) 60fps Canvas VFX overlay (explosions, laser beams, shockwaves, floating scores)
        VfxOverlay(
            vfxCommands = vfxCommands,
            boardWidthPx = boardWidthPx,
            onShakeOffsetChange = { shakeOffset = it },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
