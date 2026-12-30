package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.GemAmberDark
import com.example.ui.theme.GemAmberLight
import com.example.ui.theme.GemAmberMain
import com.example.ui.theme.GemAmberParticle
import com.example.ui.theme.GemAmethystDark
import com.example.ui.theme.GemAmethystLight
import com.example.ui.theme.GemAmethystMain
import com.example.ui.theme.GemAmethystParticle
import com.example.ui.theme.GemCitrineDark
import com.example.ui.theme.GemCitrineLight
import com.example.ui.theme.GemCitrineMain
import com.example.ui.theme.GemCitrineParticle
import com.example.ui.theme.GemEmeraldDark
import com.example.ui.theme.GemEmeraldLight
import com.example.ui.theme.GemEmeraldMain
import com.example.ui.theme.GemEmeraldParticle
import com.example.ui.theme.GemRubyDark
import com.example.ui.theme.GemRubyLight
import com.example.ui.theme.GemRubyMain
import com.example.ui.theme.GemRubyParticle
import com.example.ui.theme.GemSapphireDark
import com.example.ui.theme.GemSapphireLight
import com.example.ui.theme.GemSapphireMain
import com.example.ui.theme.GemSapphireParticle

const val BOARD_SIZE = 8

enum class GemColor(
    val index: Int,
    val displayName: String,
    val main: Color,
    val light: Color,
    val dark: Color,
    val particle: Color,
    val stroke: Color,
) {
    EMERALD(
        index = 0,
        displayName = "Ngọc lục bảo",
        main = GemEmeraldMain,
        light = GemEmeraldLight,
        dark = GemEmeraldDark,
        particle = GemEmeraldParticle,
        stroke = Color(0xFFBBF7D0),
    ),
    RUBY(
        index = 1,
        displayName = "Hồng ngọc",
        main = GemRubyMain,
        light = GemRubyLight,
        dark = GemRubyDark,
        particle = GemRubyParticle,
        stroke = Color(0xFFFECACA),
    ),
    AMBER(
        index = 2,
        displayName = "Hổ phách",
        main = GemAmberMain,
        light = GemAmberLight,
        dark = GemAmberDark,
        particle = GemAmberParticle,
        stroke = Color(0xFFFEF08A),
    ),
    SAPPHIRE(
        index = 3,
        displayName = "Lam ngọc",
        main = GemSapphireMain,
        light = GemSapphireLight,
        dark = GemSapphireDark,
        particle = GemSapphireParticle,
        stroke = Color(0xFFE0F2FE),
    ),
    CITRINE(
        index = 4,
        displayName = "Chanh vàng",
        main = GemCitrineMain,
        light = GemCitrineLight,
        dark = GemCitrineDark,
        particle = GemCitrineParticle,
        stroke = Color(0xFFF7FEE7),
    ),
    AMETHYST(
        index = 5,
        displayName = "Thạch anh tím",
        main = GemAmethystMain,
        light = GemAmethystLight,
        dark = GemAmethystDark,
        particle = GemAmethystParticle,
        stroke = Color(0xFFFAE8FF),
    );

    companion object {
        fun fromIndex(idx: Int): GemColor = entries[idx.coerceIn(0, entries.lastIndex)]
    }
}

enum class SpecialType {
    NONE,
    H_LINE,
    V_LINE,
    BOMB,
    COLOR,
}

enum class GameMode {
    MOVES,
    ENDLESS,
}

enum class BoosterKey {
    HAMMER,
    SHUFFLE,
    HINT,
}

enum class ScreenPhase {
    PLAYING,
    PAUSED,
    WON,
    LOST,
}

data class GridPos(val r: Int, val c: Int)

data class Gem(
    val id: Long,
    val color: GemColor,
    val special: SpecialType = SpecialType.NONE,
    val popping: Boolean = false,
    val newlySpawned: Boolean = false,
)

data class Cell(
    val r: Int,
    val c: Int,
    val active: Boolean,
    val ice: Int = 0, // 0: none, 1: thin ice, 2: thick ice
    val locked: Boolean = false,
    val gem: Gem? = null,
)

data class IcePos(val r: Int, val c: Int, val layers: Int)

data class GoalItem(
    val color: GemColor,
    val target: Int,
    val collected: Int = 0,
) {
    val remaining: Int get() = (target - collected).coerceAtLeast(0)
    val isDone: Boolean get() = collected >= target
}

data class LevelConfig(
    val level: Int,
    val label: String,
    val maskIndex: Int,
    val numColors: Int,
    val maxMoves: Int,
    val icePositions: List<IcePos>,
    val lockPositions: List<GridPos>,
    val goals: List<GoalItem>,
)

data class BoostersState(
    val hammer: Int = 3,
    val shuffle: Int = 3,
    val hint: Int = 5,
) {
    operator fun get(key: BoosterKey): Int = when (key) {
        BoosterKey.HAMMER -> hammer
        BoosterKey.SHUFFLE -> shuffle
        BoosterKey.HINT -> hint
    }

    fun adjust(key: BoosterKey, delta: Int): BoostersState = when (key) {
        BoosterKey.HAMMER -> copy(hammer = (hammer + delta).coerceAtLeast(0))
        BoosterKey.SHUFFLE -> copy(shuffle = (shuffle + delta).coerceAtLeast(0))
        BoosterKey.HINT -> copy(hint = (hint + delta).coerceAtLeast(0))
    }
}

data class SavedData(
    val bestScore: Int = 0,
    val highestLevel: Int = 1,
    val currentLevel: Int = 1,
    val mode: GameMode = GameMode.MOVES,
    val soundOn: Boolean = true,
    val boosters: BoostersState = BoostersState(),
)

data class MatchGroup(
    val color: GemColor,
    val cells: List<GridPos>,
    val maxH: Int,
    val maxV: Int,
    val anchor: GridPos,
    val spawnSpecial: SpecialType,
)

data class ValidMove(val a: GridPos, val b: GridPos)

enum class ExplosionPower {
    NORMAL,
    ICE,
    BOMB,
    LINE,
}

sealed interface VfxCommand {
    data class Explosion(
        val r: Int,
        val c: Int,
        val color: Color,
        val power: ExplosionPower = ExplosionPower.NORMAL,
    ) : VfxCommand

    data class Beam(
        val r1: Int,
        val c1: Int,
        val r2: Int,
        val c2: Int,
        val color: Color,
        val widthDp: Float = 14f,
    ) : VfxCommand

    data class FloatingText(
        val r: Int,
        val c: Int,
        val text: String,
        val color: Color = Color(0xFF4ADE80),
        val stroke: Color = Color(0xFF14532D),
        val sizeSp: Float = 19f,
    ) : VfxCommand

    data class ScreenShake(val intensity: Float) : VfxCommand

    data object ClearAll : VfxCommand
}
