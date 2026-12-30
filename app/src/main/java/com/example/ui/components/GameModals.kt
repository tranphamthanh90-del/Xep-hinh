package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameEngine
import com.example.game.GameMode
import com.example.game.ScreenPhase
import com.example.ui.theme.AmberLabel
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldBright
import com.example.ui.theme.LoseBottomBg
import com.example.ui.theme.LoseTopBg
import com.example.ui.theme.ModalBottomBg
import com.example.ui.theme.ModalTopBg
import com.example.ui.theme.PauseBlueMid
import com.example.ui.theme.PauseBlueTop
import com.example.ui.theme.WinBottomBg
import com.example.ui.theme.WinTopBg
import com.example.viewmodel.GameUiState

@Composable
fun GameModalOverlay(
    state: GameUiState,
    onResume: () -> Unit,
    onRestartLevel: () -> Unit,
    onOpenLevelPicker: () -> Unit,
    onCloseLevelPicker: () -> Unit,
    onJumpInputChange: (String) -> Unit,
    onJumpToLevel: () -> Unit,
    onSelectPresetLevel: (Int) -> Unit,
    onToggleMode: () -> Unit,
    onToggleSound: () -> Unit,
    onResetSavedData: () -> Unit,
    onNextLevel: () -> Unit,
    onAddFiveMoves: () -> Unit,
) {
    if (state.phase == ScreenPhase.PLAYING) return

    BackHandler(enabled = state.phase == ScreenPhase.PAUSED) {
        if (state.showLevelPicker) onCloseLevelPicker() else onResume()
    }

    val backdropAlpha = if (state.phase == ScreenPhase.LOST) 0.72f else 0.66f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = backdropAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (state.phase) {
            ScreenPhase.PAUSED -> PauseAndLevelModal(
                state = state,
                onResume = onResume,
                onRestartLevel = onRestartLevel,
                onOpenLevelPicker = onOpenLevelPicker,
                onCloseLevelPicker = onCloseLevelPicker,
                onJumpInputChange = onJumpInputChange,
                onJumpToLevel = onJumpToLevel,
                onSelectPresetLevel = onSelectPresetLevel,
                onToggleMode = onToggleMode,
                onToggleSound = onToggleSound,
                onResetSavedData = onResetSavedData,
            )

            ScreenPhase.WON -> WinModal(
                state = state,
                onNextLevel = onNextLevel,
            )

            ScreenPhase.LOST -> LoseModal(
                state = state,
                onAddFiveMoves = onAddFiveMoves,
                onRestartLevel = onRestartLevel,
            )

            ScreenPhase.PLAYING -> Unit
        }
    }
}

@Composable
private fun PauseAndLevelModal(
    state: GameUiState,
    onResume: () -> Unit,
    onRestartLevel: () -> Unit,
    onOpenLevelPicker: () -> Unit,
    onCloseLevelPicker: () -> Unit,
    onJumpInputChange: (String) -> Unit,
    onJumpToLevel: () -> Unit,
    onSelectPresetLevel: (Int) -> Unit,
    onToggleMode: () -> Unit,
    onToggleSound: () -> Unit,
    onResetSavedData: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 340.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(ModalTopBg, ModalBottomBg)))
            .border(2.dp, GoldBright.copy(alpha = 0.85f), shape)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = if (state.showLevelPicker) {
                stringResource(R.string.modal_level_picker_title)
            } else {
                stringResource(R.string.modal_paused_fmt, state.config.label)
            },
            style = MaterialTheme.typography.titleLarge,
            color = AmberLabel,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(14.dp))

        if (state.showLevelPicker) {
            Text(
                text = stringResource(R.string.modal_level_picker_desc),
                style = MaterialTheme.typography.bodySmall,
                color = AmberSoft.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = state.jumpInput,
                onValueChange = onJumpInputChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.titleLarge.copy(
                    color = Color.White,
                    textAlign = TextAlign.Center,
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Go,
                ),
                keyboardActions = KeyboardActions(onGo = { onJumpToLevel() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AmberLabel,
                    unfocusedBorderColor = GoldBright.copy(alpha = 0.6f),
                    focusedContainerColor = Color.Black.copy(alpha = 0.4f),
                    unfocusedContainerColor = Color.Black.copy(alpha = 0.4f),
                    cursorColor = AmberLabel,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("level_jump_input"),
            )

            Spacer(Modifier.height(12.dp))

            val presets = listOf(1, 10, 21, 30, 50, 100)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEach { lv ->
                            Button(
                                onClick = { onSelectPresetLevel(lv) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0x38F59E0B),
                                    contentColor = AmberSoft,
                                ),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .border(1.dp, GoldBright.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                    .testTag("preset_level_$lv"),
                            ) {
                                Text(
                                    text = stringResource(R.string.level_preset_fmt, lv, GameEngine.formatLevelLabel(lv)),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onCloseLevelPicker,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White.copy(alpha = 0.12f),
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("level_picker_back_button"),
                ) {
                    Text(stringResource(R.string.btn_back), fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onJumpToLevel,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF59E0B),
                        contentColor = Color(0xFF0F172A),
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("level_picker_go_button"),
                ) {
                    Text(stringResource(R.string.btn_go_level), fontWeight = FontWeight.Black)
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GradientModalButton(
                    text = stringResource(R.string.btn_resume),
                    brush = Brush.verticalGradient(listOf(PauseBlueTop, PauseBlueMid)),
                    textColor = Color.White,
                    testTag = "resume_button",
                    onClick = onResume,
                )

                AmberOutlineModalButton(
                    text = stringResource(R.string.btn_restart_fmt, state.config.label),
                    testTag = "restart_level_button",
                    onClick = onRestartLevel,
                )

                AmberOutlineModalButton(
                    text = stringResource(R.string.btn_pick_level),
                    testTag = "open_level_picker_button",
                    onClick = onOpenLevelPicker,
                )

                SubtleModalButton(
                    text = if (state.mode == GameMode.MOVES) {
                        stringResource(R.string.btn_mode_moves)
                    } else {
                        stringResource(R.string.btn_mode_endless)
                    },
                    testTag = "toggle_mode_button",
                    onClick = onToggleMode,
                )

                SubtleModalButton(
                    text = if (state.soundOn) {
                        stringResource(R.string.btn_sound_on)
                    } else {
                        stringResource(R.string.btn_sound_off)
                    },
                    testTag = "toggle_sound_button",
                    onClick = onToggleSound,
                )

                TextButton(
                    onClick = onResetSavedData,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("reset_save_button"),
                ) {
                    Text(
                        text = stringResource(R.string.btn_reset_save),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFDA4AF),
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.author_credit),
            style = MaterialTheme.typography.bodySmall,
            color = AmberLabel.copy(alpha = 0.85f),
        )
    }
}

@Composable
private fun WinModal(
    state: GameUiState,
    onNextLevel: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 330.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(WinTopBg, WinBottomBg)))
            .border(2.dp, AmberLabel, shape)
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = null,
            tint = AmberLabel,
            modifier = Modifier.size(44.dp),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.win_title_fmt, state.config.label),
            style = MaterialTheme.typography.headlineSmall,
            color = AmberLabel,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.win_reward),
            style = MaterialTheme.typography.bodySmall,
            color = AmberSoft,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.Black.copy(alpha = 0.35f))
                .padding(vertical = 12.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.win_total_score),
                style = MaterialTheme.typography.labelSmall,
                color = AmberLabel.copy(alpha = 0.85f),
            )
            Text(
                text = state.score.toString(),
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
            )
            Text(
                text = stringResource(R.string.win_best_fmt, state.bestScore),
                style = MaterialTheme.typography.bodySmall,
                color = EmeraldGlow,
            )
        }

        Spacer(Modifier.height(16.dp))

        GradientModalButton(
            text = stringResource(R.string.win_next_fmt, GameEngine.formatLevelLabel(state.level + 1)),
            brush = Brush.verticalGradient(listOf(Color(0xFFFCD34D), Color(0xFFF97316))),
            textColor = Color(0xFF0F172A),
            testTag = "next_level_button",
            onClick = onNextLevel,
        )

        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.author_credit),
            style = MaterialTheme.typography.bodySmall,
            color = AmberLabel.copy(alpha = 0.78f),
        )
    }
}

@Composable
private fun LoseModal(
    state: GameUiState,
    onAddFiveMoves: () -> Unit,
    onRestartLevel: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    val iceRem = state.iceRemaining
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 330.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(LoseTopBg, LoseBottomBg)))
            .border(2.dp, CrimsonAlert.copy(alpha = 0.85f), shape)
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.lose_title),
            style = MaterialTheme.typography.headlineSmall,
            color = CrimsonAlert,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (iceRem > 0) {
                stringResource(R.string.lose_desc_fmt, iceRem, state.config.label)
            } else {
                stringResource(R.string.lose_desc_goals_fmt, state.config.label)
            },
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFFFE4E6).copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.Black.copy(alpha = 0.35f))
                .padding(vertical = 12.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.lose_current_score),
                style = MaterialTheme.typography.labelSmall,
                color = AmberLabel.copy(alpha = 0.85f),
            )
            Text(
                text = state.score.toString(),
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
                color = Color.White,
            )
        }

        Spacer(Modifier.height(16.dp))

        GradientModalButton(
            text = stringResource(R.string.lose_add_moves),
            brush = Brush.verticalGradient(listOf(EmeraldGlow, EmeraldSuccess)),
            textColor = Color.White,
            testTag = "add_five_moves_button",
            onClick = onAddFiveMoves,
        )
        Spacer(Modifier.height(10.dp))
        AmberOutlineModalButton(
            text = stringResource(R.string.btn_restart_fmt, state.config.label),
            testTag = "lose_restart_button",
            onClick = onRestartLevel,
        )

        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.author_credit),
            style = MaterialTheme.typography.bodySmall,
            color = AmberLabel.copy(alpha = 0.78f),
        )
    }
}

@Composable
private fun GradientModalButton(
    text: String,
    brush: Brush,
    textColor: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(brush)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = textColor,
            fontWeight = FontWeight.Black,
        )
    }
}

@Composable
private fun AmberOutlineModalButton(
    text: String,
    testTag: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(Color(0x33F59E0B))
            .border(1.dp, GoldBright.copy(alpha = 0.55f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = AmberSoft,
        )
    }
}

@Composable
private fun SubtleModalButton(
    text: String,
    testTag: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, Color.White.copy(alpha = 0.20f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
    }
}
