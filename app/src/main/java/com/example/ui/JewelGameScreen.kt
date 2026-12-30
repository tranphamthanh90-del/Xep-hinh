package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Hardware
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.game.BoosterKey
import com.example.game.GameEngine
import com.example.game.GameMode
import com.example.game.GoalItem
import com.example.game.SpecialType
import com.example.ui.components.GameBoard
import com.example.ui.components.GameModalOverlay
import com.example.ui.components.GemGraphic
import com.example.ui.theme.AmberLabel
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonDarkBg
import com.example.ui.theme.DesertDeep
import com.example.ui.theme.DesertGold
import com.example.ui.theme.DuneBack
import com.example.ui.theme.DuneFront
import com.example.ui.theme.DuskPeach
import com.example.ui.theme.EmeraldDarkBg
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldBright
import com.example.ui.theme.HudBottomBg
import com.example.ui.theme.HudTopBg
import com.example.ui.theme.IceDeep
import com.example.ui.theme.IceLight
import com.example.ui.theme.IceMid
import com.example.ui.theme.OrangeActive
import com.example.ui.theme.PauseBlueBorder
import com.example.ui.theme.PauseBlueBottom
import com.example.ui.theme.PauseBlueMid
import com.example.ui.theme.PauseBlueTop
import com.example.ui.theme.SkyMid
import com.example.ui.theme.SkyTop
import com.example.ui.theme.SkyUpper
import com.example.viewmodel.JewelViewModel

@Composable
fun JewelGameScreen(
    viewModel: JewelViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed Sunset Desert Twilight atmosphere with drifting clouds & dunes
        SunsetDesertBackground(modifier = Modifier.fillMaxSize())

        // Main adaptive game column respecting status bar & navigation bar safe areas
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
            ) {
                // Top HUD: LEVEL / SCORE / BEST + Glossy Blue Pause Button
                HeaderHudRow(
                    levelLabel = state.config.label,
                    score = state.score,
                    bestScore = state.bestScore,
                    onLevelClick = { viewModel.openLevelPicker() },
                    onPauseClick = { viewModel.togglePause() },
                )

                Spacer(Modifier.height(8.dp))

                // Goals row: 4 Target Gems + Ice Remaining + Moves Counter
                GoalsAndMovesRow(
                    goals = state.goals,
                    iceRemaining = state.iceRemaining,
                    mode = state.mode,
                    movesLeft = state.movesLeft,
                )
            }

            // Center 8x8 Gold-Framed Board + Floating Combo Banner & Toast Pill
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                GameBoard(
                    board = state.board,
                    selected = state.selected,
                    hintCells = state.hintCells,
                    activeBooster = state.activeBooster,
                    vfxCommands = viewModel.vfxCommands,
                    onCellTap = { r, c -> viewModel.onCellTap(r, c) },
                    onCellSwipe = { pos, dr, dc -> viewModel.onCellSwipe(pos, dr, dc) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 432.dp),
                )

                // Combo Banner
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.comboBanner != null,
                    enter = fadeIn() + scaleIn(initialScale = 0.85f),
                    exit = fadeOut() + scaleOut(targetScale = 0.9f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 2.dp),
                ) {
                    val bannerText = state.comboBanner ?: ""
                    Box(
                        modifier = Modifier
                            .shadow(8.dp, CircleShape)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xF2D97706), Color(0xF2EAB308), Color(0xF2F97316))
                                )
                            )
                            .border(1.5.dp, AmberSoft.copy(alpha = 0.85f), CircleShape)
                            .padding(horizontal = 16.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = bannerText,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }

                // Quick Toast Notification
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.toastMessage != null,
                    enter = fadeIn() + scaleIn(initialScale = 0.92f),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 34.dp),
                ) {
                    val toastText = state.toastMessage ?: ""
                    Box(
                        modifier = Modifier
                            .shadow(6.dp, CircleShape)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.82f))
                            .border(1.dp, AmberSoft.copy(alpha = 0.7f), CircleShape)
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = toastText,
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberSoft,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // Bottom Booster Action Bar + Author Credit
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    BoosterButton(
                        label = stringResource(R.string.booster_hammer),
                        count = state.boosters.hammer,
                        icon = Icons.Rounded.Hardware,
                        isActive = state.activeBooster == BoosterKey.HAMMER,
                        testTag = "booster_hammer_button",
                        onClick = { viewModel.onBoosterClick(BoosterKey.HAMMER) },
                        modifier = Modifier.weight(1f),
                    )
                    BoosterButton(
                        label = stringResource(R.string.booster_shuffle),
                        count = state.boosters.shuffle,
                        icon = Icons.Rounded.Shuffle,
                        isActive = state.activeBooster == BoosterKey.SHUFFLE,
                        testTag = "booster_shuffle_button",
                        onClick = { viewModel.onBoosterClick(BoosterKey.SHUFFLE) },
                        modifier = Modifier.weight(1f),
                    )
                    BoosterButton(
                        label = stringResource(R.string.booster_hint),
                        count = state.boosters.hint,
                        icon = Icons.Rounded.Lightbulb,
                        isActive = state.activeBooster == BoosterKey.HINT,
                        testTag = "booster_hint_button",
                        onClick = { viewModel.onBoosterClick(BoosterKey.HINT) },
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(6.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.author_credit),
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberSoft.copy(alpha = 0.92f),
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberSoft.copy(alpha = 0.55f),
                    )
                    Text(
                        text = stringResource(
                            R.string.highest_level_fmt,
                            GameEngine.formatLevelLabel(state.highestLevel),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberSoft.copy(alpha = 0.92f),
                    )
                }
            }
        }

        // Pause / Level Picker / Victory / Out of Moves Modals
        GameModalOverlay(
            state = state,
            onResume = { viewModel.togglePause() },
            onRestartLevel = { viewModel.startLevel(state.level, keepScore = false) },
            onOpenLevelPicker = { viewModel.openLevelPicker() },
            onCloseLevelPicker = { viewModel.closeLevelPicker() },
            onJumpInputChange = { viewModel.updateJumpInput(it) },
            onJumpToLevel = { viewModel.jumpToInputLevel() },
            onSelectPresetLevel = { lv -> viewModel.startLevel(lv, keepScore = false) },
            onToggleMode = { viewModel.toggleMode() },
            onToggleSound = { viewModel.toggleSound() },
            onResetSavedData = { viewModel.resetSavedData() },
            onNextLevel = { viewModel.startLevel(state.level + 1, keepScore = true) },
            onAddFiveMoves = { viewModel.continueWithExtraMoves() },
        )
    }
}

@Composable
private fun SunsetDesertBackground(modifier: Modifier = Modifier) {
    val driftTransition = rememberInfiniteTransition(label = "cloudDrift")
    val drift by driftTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "drift",
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Multi-stop sunset desert sky gradient
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to SkyTop,
                    0.24f to SkyUpper,
                    0.48f to SkyMid,
                    0.72f to DuskPeach,
                    0.88f to DesertGold,
                    1.00f to DesertDeep,
                )
            )
        )

        // Drifting golden dusk cloud glows
        val cloud1Center = Offset(w * (0.18f + drift * 0.08f), h * 0.14f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x44FDE68A), Color(0x28C08497), Color.Transparent),
                center = cloud1Center,
                radius = w * 0.48f,
            ),
            radius = w * 0.48f,
            center = cloud1Center,
        )

        val cloud2Center = Offset(w * (0.82f - drift * 0.08f), h * 0.25f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x40F1C0B9), Color(0x267C5870), Color.Transparent),
                center = cloud2Center,
                radius = w * 0.52f,
            ),
            radius = w * 0.52f,
            center = cloud2Center,
        )

        // Layered desert dunes along bottom
        val duneHeight = h * 0.16f
        val duneTop = h - duneHeight
        val backDune = Path().apply {
            moveTo(0f, duneTop + duneHeight * 0.62f)
            quadraticTo(w * 0.22f, duneTop + duneHeight * 0.36f, w * 0.44f, duneTop + duneHeight * 0.58f)
            quadraticTo(w * 0.72f, duneTop + duneHeight * 0.80f, w, duneTop + duneHeight * 0.48f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(backDune, color = DuneBack.copy(alpha = 0.48f))

        val frontDune = Path().apply {
            moveTo(0f, duneTop + duneHeight * 0.76f)
            quadraticTo(w * 0.30f, duneTop + duneHeight * 0.56f, w * 0.58f, duneTop + duneHeight * 0.74f)
            quadraticTo(w * 0.82f, duneTop + duneHeight * 0.86f, w, duneTop + duneHeight * 0.64f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(frontDune, color = DuneFront.copy(alpha = 0.52f))
    }
}

@Composable
private fun HeaderHudRow(
    levelLabel: String,
    score: Int,
    bestScore: Int,
    onLevelClick: () -> Unit,
    onPauseClick: () -> Unit,
) {
    val hudShape = RoundedCornerShape(14.dp)
    val levelDesc = stringResource(R.string.cd_level_picker)
    val pauseDesc = stringResource(R.string.cd_pause)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Gold-framed HUD pill
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 54.dp)
                .shadow(6.dp, hudShape)
                .clip(hudShape)
                .background(Brush.verticalGradient(listOf(HudTopBg, HudBottomBg)))
                .border(2.dp, GoldBorder, hudShape)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            // Clickable LEVEL opens infinite level picker
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onLevelClick)
                    .semantics { contentDescription = levelDesc }
                    .testTag("hud_level_button"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stringResource(R.string.hud_level),
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberLabel,
                )
                Text(
                    text = levelLabel,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 1,
                )
            }

            HudDivider()

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stringResource(R.string.hud_score),
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberLabel,
                )
                Text(
                    text = score.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 1,
                )
            }

            HudDivider()

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stringResource(R.string.hud_best),
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberLabel,
                )
                Text(
                    text = bestScore.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 1,
                )
            }
        }

        // Glossy blue Pause button (52dp x 52dp)
        val pauseShape = RoundedCornerShape(14.dp)
        Box(
            modifier = Modifier
                .size(52.dp)
                .shadow(6.dp, pauseShape)
                .clip(pauseShape)
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to PauseBlueTop,
                            0.55f to PauseBlueMid,
                            1.0f to PauseBlueBottom,
                        )
                    )
                )
                .border(2.dp, PauseBlueBorder, pauseShape)
                .clickable(onClick = onPauseClick)
                .testTag("pause_button"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Pause,
                contentDescription = pauseDesc,
                tint = Color.White,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}

@Composable
private fun HudDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(28.dp)
            .background(AmberLabel.copy(alpha = 0.25f))
    )
}

@Composable
private fun GoalsAndMovesRow(
    goals: List<GoalItem>,
    iceRemaining: Int,
    mode: GameMode,
    movesLeft: Int,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            goals.forEach { goal ->
                GoalGemBadge(goal = goal)
            }

            // Ice remaining tile badge
            val iceDone = iceRemaining == 0
            val iceShape = RoundedCornerShape(11.dp)
            val iceCd = stringResource(R.string.cd_ice_remaining)
            Column(
                modifier = Modifier
                    .height(44.dp)
                    .widthIn(min = 46.dp)
                    .clip(iceShape)
                    .background(if (iceDone) EmeraldDarkBg else IceMid.copy(alpha = 0.22f))
                    .border(
                        width = 1.2.dp,
                        color = if (iceDone) EmeraldGlow.copy(alpha = 0.8f) else IceMid.copy(alpha = 0.8f),
                        shape = iceShape,
                    )
                    .semantics { contentDescription = iceCd }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Brush.linearGradient(listOf(IceLight, IceMid, IceDeep)))
                        .border(1.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(3.dp))
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (iceDone) stringResource(R.string.hud_ice_done) else iceRemaining.toString(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = if (iceDone) Color(0xFFA7F3D0) else Color.White,
                    lineHeight = 11.sp,
                )
            }
        }

        // Moves left or Endless badge
        val isLowMoves = mode == GameMode.MOVES && movesLeft <= 5
        val movesShape = RoundedCornerShape(12.dp)
        Column(
            modifier = Modifier
                .height(44.dp)
                .widthIn(min = 56.dp)
                .clip(movesShape)
                .background(if (isLowMoves) CrimsonDarkBg else Color(0xE0181226))
                .border(2.dp, if (isLowMoves) CrimsonAlert else GoldBorder, movesShape)
                .padding(horizontal = 8.dp, vertical = 3.dp)
                .testTag("moves_counter"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = if (mode == GameMode.ENDLESS) {
                    stringResource(R.string.hud_relax)
                } else {
                    stringResource(R.string.hud_moves)
                },
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                color = AmberLabel,
                lineHeight = 10.sp,
            )
            Text(
                text = if (mode == GameMode.ENDLESS) "∞" else movesLeft.toString(),
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                color = Color.White,
                lineHeight = 18.sp,
            )
        }
    }
}

@Composable
private fun GoalGemBadge(goal: GoalItem) {
    val badgeShape = RoundedCornerShape(11.dp)
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(badgeShape)
            .background(if (goal.isDone) EmeraldDarkBg else Color.Black.copy(alpha = 0.28f))
            .then(
                if (goal.isDone) {
                    Modifier.border(1.2.dp, EmeraldGlow.copy(alpha = 0.75f), badgeShape)
                } else {
                    Modifier
                }
            )
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        GemGraphic(
            color = goal.color,
            special = SpecialType.NONE,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .clip(CircleShape)
                .background(if (goal.isDone) EmeraldSuccess else Color(0xFF1F1629))
                .border(
                    width = 1.dp,
                    color = if (goal.isDone) Color(0xFFA7F3D0) else AmberLabel.copy(alpha = 0.8f),
                    shape = CircleShape,
                )
                .padding(horizontal = 4.dp, vertical = 1.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (goal.isDone) "✓" else goal.remaining.toString(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = if (goal.isDone) Color.White else AmberSoft,
                lineHeight = 11.sp,
            )
        }
    }
}

@Composable
private fun BoosterButton(
    label: String,
    count: Int,
    icon: ImageVector,
    isActive: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    val bgBrush = if (isActive) {
        Brush.verticalGradient(listOf(OrangeActive, Color(0xFFD97706)))
    } else {
        Brush.verticalGradient(listOf(Color(0xE82D2040), Color(0xEB1E152C)))
    }
    val borderColor = if (isActive) Color(0xFFFEF08A) else GoldBright.copy(alpha = 0.72f)

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .shadow(4.dp, shape)
            .clip(shape)
            .background(bgBrush)
            .border(2.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isActive) Color.White else AmberSoft,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.ExtraBold,
            color = if (isActive) Color.White else AmberSoft,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(5.dp))
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(Color(0xFFFBBF24))
                .padding(horizontal = 5.dp, vertical = 1.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = count.toString(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF0F172A),
                lineHeight = 12.sp,
            )
        }
    }
}
