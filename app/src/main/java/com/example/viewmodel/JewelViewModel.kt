package com.example.viewmodel

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.audio.SynthSfx
import com.example.data.GameRepository
import com.example.game.BOARD_SIZE
import com.example.game.BoosterKey
import com.example.game.BoostersState
import com.example.game.Cell
import com.example.game.ExplosionPower
import com.example.game.GameEngine
import com.example.game.GameMode
import com.example.game.Gem
import com.example.game.GemColor
import com.example.game.GoalItem
import com.example.game.GridPos
import com.example.game.LevelConfig
import com.example.game.SavedData
import com.example.game.ScreenPhase
import com.example.game.SpecialType
import com.example.game.VfxCommand
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.max

data class GameUiState(
    val level: Int = 1,
    val highestLevel: Int = 1,
    val score: Int = 0,
    val bestScore: Int = 0,
    val mode: GameMode = GameMode.MOVES,
    val soundOn: Boolean = true,
    val boosters: BoostersState = BoostersState(),
    val config: LevelConfig = GameEngine.generateLevelConfig(1),
    val board: List<List<Cell>> = GameEngine.buildInitialBoard(GameEngine.generateLevelConfig(1)),
    val goals: List<GoalItem> = config.goals,
    val movesLeft: Int = config.maxMoves,
    val phase: ScreenPhase = ScreenPhase.PLAYING,
    val selected: GridPos? = null,
    val hintCells: Set<GridPos> = emptySet(),
    val activeBooster: BoosterKey? = null,
    val toastMessage: String? = null,
    val comboBanner: String? = null,
    val showLevelPicker: Boolean = false,
    val jumpInput: String = "1",
    val isBusy: Boolean = false,
) {
    val iceRemaining: Int get() = GameEngine.countIceRemaining(board)
}

class JewelViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GameRepository(application.applicationContext)
    private val sfx = SynthSfx()

    private val initialConfig = GameEngine.generateLevelConfig(1)
    private val _uiState = MutableStateFlow(
        GameUiState(
            config = initialConfig,
            board = GameEngine.buildInitialBoard(initialConfig),
            goals = initialConfig.goals,
            movesLeft = initialConfig.maxMoves,
        )
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val _vfxCommands = MutableSharedFlow<VfxCommand>(extraBufferCapacity = 128)
    val vfxCommands: SharedFlow<VfxCommand> = _vfxCommands.asSharedFlow()

    private val runToken = AtomicInteger(0)
    private var idleHintJob: Job? = null
    private var toastJob: Job? = null
    private var comboJob: Job? = null

    init {
        viewModelScope.launch {
            val saved = repository.loadSavedData()
            sfx.enabled = saved.soundOn
            val cfg = GameEngine.generateLevelConfig(saved.currentLevel)
            val freshBoard = GameEngine.buildInitialBoard(cfg)
            _uiState.update {
                it.copy(
                    level = saved.currentLevel,
                    highestLevel = saved.highestLevel,
                    bestScore = saved.bestScore,
                    mode = saved.mode,
                    soundOn = saved.soundOn,
                    boosters = saved.boosters,
                    config = cfg,
                    board = freshBoard,
                    goals = cfg.goals,
                    movesLeft = cfg.maxMoves,
                    jumpInput = saved.currentLevel.toString(),
                    phase = ScreenPhase.PLAYING,
                )
            }
            resetIdleHint()
        }
    }

    private fun resString(id: Int, vararg args: Any): String =
        getApplication<Application>().getString(id, *args)

    private fun persistCurrentState() {
        val s = _uiState.value
        val payload = SavedData(
            bestScore = s.bestScore,
            highestLevel = s.highestLevel,
            currentLevel = s.level,
            mode = s.mode,
            soundOn = s.soundOn,
            boosters = s.boosters,
        )
        viewModelScope.launch {
            repository.save(payload)
        }
    }

    private fun emitVfx(cmd: VfxCommand) {
        _vfxCommands.tryEmit(cmd)
    }

    private fun showToast(msg: String, durationMs: Long = 1500L) {
        toastJob?.cancel()
        _uiState.update { it.copy(toastMessage = msg) }
        toastJob = viewModelScope.launch {
            delay(durationMs)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    private fun showComboBanner(msg: String) {
        comboJob?.cancel()
        _uiState.update { it.copy(comboBanner = msg) }
        comboJob = viewModelScope.launch {
            delay(1000L)
            _uiState.update { it.copy(comboBanner = null) }
        }
    }

    private fun resetIdleHint() {
        idleHintJob?.cancel()
        _uiState.update { it.copy(hintCells = emptySet()) }
        idleHintJob = viewModelScope.launch {
            delay(4500L)
            val s = _uiState.value
            if (s.phase != ScreenPhase.PLAYING || s.isBusy) return@launch
            val mv = GameEngine.findValidMove(s.board)
            if (mv != null) {
                _uiState.update { it.copy(hintCells = setOf(mv.a, mv.b)) }
            }
        }
    }

    fun startLevel(targetLevel: Int, keepScore: Boolean = false) {
        val safeLv = max(1, targetLevel)
        runToken.incrementAndGet()
        idleHintJob?.cancel()

        val cfg = GameEngine.generateLevelConfig(safeLv)
        val freshBoard = GameEngine.buildInitialBoard(cfg)
        emitVfx(VfxCommand.ClearAll)

        _uiState.update { state ->
            state.copy(
                level = safeLv,
                highestLevel = max(state.highestLevel, safeLv),
                score = if (keepScore) state.score else 0,
                config = cfg,
                board = freshBoard,
                goals = cfg.goals,
                movesLeft = cfg.maxMoves,
                phase = ScreenPhase.PLAYING,
                selected = null,
                hintCells = emptySet(),
                activeBooster = null,
                showLevelPicker = false,
                jumpInput = safeLv.toString(),
                isBusy = false,
            )
        }
        persistCurrentState()
        resetIdleHint()
    }

    fun togglePause() {
        val cur = _uiState.value.phase
        if (cur == ScreenPhase.PAUSED) {
            _uiState.update { it.copy(phase = ScreenPhase.PLAYING, showLevelPicker = false) }
            resetIdleHint()
        } else if (cur == ScreenPhase.PLAYING) {
            idleHintJob?.cancel()
            _uiState.update { it.copy(phase = ScreenPhase.PAUSED, showLevelPicker = false) }
        }
    }

    fun openLevelPicker() {
        idleHintJob?.cancel()
        _uiState.update {
            it.copy(
                phase = ScreenPhase.PAUSED,
                showLevelPicker = true,
                jumpInput = it.level.toString(),
            )
        }
    }

    fun closeLevelPicker() {
        _uiState.update { it.copy(showLevelPicker = false) }
    }

    fun updateJumpInput(input: String) {
        val digitsOnly = input.filter { it.isDigit() }.take(5)
        _uiState.update { it.copy(jumpInput = digitsOnly) }
    }

    fun jumpToInputLevel() {
        val parsed = _uiState.value.jumpInput.toIntOrNull()?.coerceAtLeast(1) ?: 1
        startLevel(parsed, keepScore = false)
    }

    fun toggleMode() {
        _uiState.update { state ->
            val nextMode = if (state.mode == GameMode.MOVES) GameMode.ENDLESS else GameMode.MOVES
            state.copy(mode = nextMode)
        }
        persistCurrentState()
    }

    fun toggleSound() {
        _uiState.update { state ->
            val next = !state.soundOn
            sfx.enabled = next
            state.copy(soundOn = next)
        }
        persistCurrentState()
    }

    fun resetSavedData() {
        _uiState.update {
            it.copy(
                bestScore = 0,
                highestLevel = 1,
                boosters = BoostersState(),
            )
        }
        startLevel(1, keepScore = false)
    }

    fun continueWithExtraMoves() {
        _uiState.update {
            it.copy(
                movesLeft = 5,
                phase = ScreenPhase.PLAYING,
            )
        }
        showToast(resString(R.string.toast_added_moves))
        resetIdleHint()
    }

    fun onCellTap(r: Int, c: Int) {
        val state = _uiState.value
        if (state.isBusy || state.phase != ScreenPhase.PLAYING) return
        if (r !in 0 until BOARD_SIZE || c !in 0 until BOARD_SIZE) return
        val cell = state.board[r][c]
        if (!cell.active) return

        if (state.activeBooster == BoosterKey.HAMMER) {
            useHammerAt(r, c)
            return
        }

        if (cell.locked || cell.gem == null) {
            showToast(resString(R.string.toast_locked_cell), 1000L)
            return
        }

        resetIdleHint()
        val pos = GridPos(r, c)
        val sel = state.selected
        when {
            sel == null -> _uiState.update { it.copy(selected = pos) }
            sel == pos -> _uiState.update { it.copy(selected = null) }
            GameEngine.isAdjacent(sel, pos) -> trySwap(sel, pos)
            else -> _uiState.update { it.copy(selected = pos) }
        }
    }

    fun onCellSwipe(from: GridPos, dr: Int, dc: Int) {
        val state = _uiState.value
        if (state.isBusy || state.phase != ScreenPhase.PLAYING) return
        if (state.activeBooster == BoosterKey.HAMMER) {
            useHammerAt(from.r, from.c)
            return
        }
        val to = GridPos(from.r + dr, from.c + dc)
        if (to.r !in 0 until BOARD_SIZE || to.c !in 0 until BOARD_SIZE) return
        val fromCell = state.board[from.r][from.c]
        if (!fromCell.active || fromCell.locked || fromCell.gem == null) {
            if (fromCell.active && fromCell.locked) {
                showToast(resString(R.string.toast_locked_cell), 1000L)
            }
            return
        }
        trySwap(from, to)
    }

    fun onBoosterClick(key: BoosterKey) {
        val state = _uiState.value
        if (state.isBusy || state.phase != ScreenPhase.PLAYING) return

        if (state.boosters[key] <= 0) {
            showToast(resString(R.string.toast_out_of_boosters))
            return
        }

        when (key) {
            BoosterKey.HINT -> {
                val mv = GameEngine.findValidMove(state.board)
                if (mv != null) {
                    _uiState.update {
                        it.copy(
                            hintCells = setOf(mv.a, mv.b),
                            boosters = it.boosters.adjust(BoosterKey.HINT, -1),
                        )
                    }
                    sfx.swap()
                    persistCurrentState()
                } else {
                    showToast(resString(R.string.toast_no_hint))
                }
            }

            BoosterKey.SHUFFLE -> {
                val token = runToken.get()
                viewModelScope.launch {
                    idleHintJob?.cancel()
                    _uiState.update {
                        it.copy(
                            isBusy = true,
                            selected = null,
                            hintCells = emptySet(),
                            activeBooster = null,
                            boosters = it.boosters.adjust(BoosterKey.SHUFFLE, -1),
                        )
                    }
                    persistCurrentState()
                    val shuffled = GameEngine.shuffleBoardGems(_uiState.value.board)
                    _uiState.update { it.copy(board = shuffled) }
                    sfx.rainbow()
                    showToast(resString(R.string.toast_shuffled), 1000L)
                    delay(220L)
                    if (token == runToken.get()) {
                        _uiState.update { it.copy(isBusy = false) }
                        resetIdleHint()
                    }
                }
            }

            BoosterKey.HAMMER -> {
                if (state.activeBooster == BoosterKey.HAMMER) {
                    _uiState.update { it.copy(activeBooster = null) }
                } else {
                    _uiState.update { it.copy(activeBooster = BoosterKey.HAMMER, selected = null) }
                    showToast(resString(R.string.toast_hammer_prompt), 1800L)
                }
            }
        }
    }

    private fun useHammerAt(r: Int, c: Int) {
        val state = _uiState.value
        if (state.isBusy) return
        val cell = state.board[r][c]
        if (!cell.active) return

        val token = runToken.get()
        viewModelScope.launch {
            idleHintJob?.cancel()
            _uiState.update {
                it.copy(
                    isBusy = true,
                    activeBooster = null,
                    selected = null,
                    hintCells = emptySet(),
                    boosters = it.boosters.adjust(BoosterKey.HAMMER, -1),
                )
            }
            persistCurrentState()
            sfx.bomb()
            emitVfx(VfxCommand.ScreenShake(8f))
            resolveBoard(
                initialBoard = _uiState.value.board,
                seedClears = listOf(GridPos(r, c)),
                spawnList = emptyList(),
                preferredAnchors = emptyList(),
                myToken = token,
            )
        }
    }

    private fun addScore(points: Int) {
        if (points <= 0) return
        _uiState.update { state ->
            val updated = state.score + points
            state.copy(
                score = updated,
                bestScore = max(state.bestScore, updated),
            )
        }
    }

    private fun trySwap(a: GridPos, b: GridPos) {
        val state = _uiState.value
        if (state.isBusy || state.phase != ScreenPhase.PLAYING) return
        if (!GameEngine.isAdjacent(a, b)) return

        val ca = state.board[a.r][a.c]
        val cb = state.board[b.r][b.c]
        if (!ca.active || !cb.active || ca.locked || cb.locked || ca.gem == null || cb.gem == null) return

        val token = runToken.get()
        viewModelScope.launch {
            idleHintJob?.cancel()
            _uiState.update {
                it.copy(
                    isBusy = true,
                    selected = null,
                    hintCells = emptySet(),
                )
            }

            val originalBoard = _uiState.value.board
            val swapped = GameEngine.cloneBoard(originalBoard)
            val tmp = swapped[a.r][a.c].gem
            swapped[a.r][a.c] = swapped[a.r][a.c].copy(gem = swapped[b.r][b.c].gem)
            swapped[b.r][b.c] = swapped[b.r][b.c].copy(gem = tmp)

            sfx.swap()
            _uiState.update { it.copy(board = GameEngine.toImmutable(swapped)) }
            delay(175L)
            if (token != runToken.get()) return@launch

            val gA = swapped[a.r][a.c].gem ?: return@launch
            val gB = swapped[b.r][b.c].gem ?: return@launch

            val isDoubleSpecial =
                gA.special == SpecialType.COLOR ||
                    gB.special == SpecialType.COLOR ||
                    (gA.special != SpecialType.NONE && gB.special != SpecialType.NONE)

            if (isDoubleSpecial) {
                if (_uiState.value.mode == GameMode.MOVES) {
                    _uiState.update { it.copy(movesLeft = max(0, it.movesLeft - 1)) }
                }

                val seed = mutableListOf(a, b)

                when {
                    gA.special == SpecialType.COLOR && gB.special == SpecialType.COLOR -> {
                        sfx.rainbow()
                        sfx.bomb()
                        emitVfx(VfxCommand.ScreenShake(14f))
                        showComboBanner(resString(R.string.banner_rainbow_storm))
                        for (r in 0 until BOARD_SIZE) {
                            for (c in 0 until BOARD_SIZE) {
                                if (swapped[r][c].active) seed.add(GridPos(r, c))
                            }
                        }
                    }

                    gA.special == SpecialType.COLOR || gB.special == SpecialType.COLOR -> {
                        val other = if (gA.special == SpecialType.COLOR) gB else gA
                        val colorCell = if (gA.special == SpecialType.COLOR) a else b
                        val targetColor = if (other.special == SpecialType.COLOR) {
                            GameEngine.getMostCommonColor(swapped)
                        } else {
                            other.color
                        }
                        sfx.rainbow()
                        emitVfx(VfxCommand.ScreenShake(10f))
                        for (r in 0 until BOARD_SIZE) {
                            for (c in 0 until BOARD_SIZE) {
                                val g = swapped[r][c].gem
                                if (swapped[r][c].active && g != null && g.color == targetColor) {
                                    emitVfx(
                                        VfxCommand.Beam(
                                            colorCell.r,
                                            colorCell.c,
                                            r,
                                            c,
                                            targetColor.particle,
                                            widthDp = 8f,
                                        )
                                    )
                                    if (other.special != SpecialType.NONE) {
                                        val upgraded = if (other.special == SpecialType.BOMB) {
                                            SpecialType.BOMB
                                        } else if ((r + c) % 2 == 0) {
                                            SpecialType.H_LINE
                                        } else {
                                            SpecialType.V_LINE
                                        }
                                        swapped[r][c] = swapped[r][c].copy(gem = g.copy(special = upgraded))
                                    }
                                    seed.add(GridPos(r, c))
                                }
                            }
                        }
                    }

                    gA.special == SpecialType.BOMB && gB.special == SpecialType.BOMB -> {
                        sfx.bomb()
                        emitVfx(VfxCommand.ScreenShake(13f))
                        showComboBanner(resString(R.string.banner_mega_bomb))
                        for (dr in -2..2) {
                            for (dc in -2..2) {
                                val nr = b.r + dr
                                val nc = b.c + dc
                                if (nr in 0 until BOARD_SIZE && nc in 0 until BOARD_SIZE && swapped[nr][nc].active) {
                                    seed.add(GridPos(nr, nc))
                                }
                            }
                        }
                    }

                    gA.special == SpecialType.BOMB || gB.special == SpecialType.BOMB -> {
                        sfx.bomb()
                        sfx.laser()
                        emitVfx(VfxCommand.ScreenShake(12f))
                        showComboBanner(resString(R.string.banner_cross_3x3))
                        for (d in -1..1) {
                            val rr = b.r + d
                            val cc = b.c + d
                            if (rr in 0 until BOARD_SIZE) {
                                emitVfx(VfxCommand.Beam(rr, 0, rr, BOARD_SIZE - 1, Color(0xFFFB923C), 16f))
                                for (k in 0 until BOARD_SIZE) {
                                    if (swapped[rr][k].active) seed.add(GridPos(rr, k))
                                }
                            }
                            if (cc in 0 until BOARD_SIZE) {
                                emitVfx(VfxCommand.Beam(0, cc, BOARD_SIZE - 1, cc, Color(0xFFFB923C), 16f))
                                for (k in 0 until BOARD_SIZE) {
                                    if (swapped[k][cc].active) seed.add(GridPos(k, cc))
                                }
                            }
                        }
                    }

                    else -> {
                        // Two line specials -> full row + column cross
                        sfx.laser()
                        emitVfx(VfxCommand.ScreenShake(9f))
                        emitVfx(VfxCommand.Beam(b.r, 0, b.r, BOARD_SIZE - 1, Color(0xFFFEF08A), 18f))
                        emitVfx(VfxCommand.Beam(0, b.c, BOARD_SIZE - 1, b.c, Color(0xFFFEF08A), 18f))
                        for (k in 0 until BOARD_SIZE) {
                            if (swapped[b.r][k].active) seed.add(GridPos(b.r, k))
                            if (swapped[k][b.c].active) seed.add(GridPos(k, b.c))
                        }
                    }
                }

                // Clear original specials on the two swapped cells to avoid re-trigger loop
                swapped[a.r][a.c] = swapped[a.r][a.c].copy(gem = swapped[a.r][a.c].gem?.copy(special = SpecialType.NONE))
                swapped[b.r][b.c] = swapped[b.r][b.c].copy(gem = swapped[b.r][b.c].gem?.copy(special = SpecialType.NONE))

                resolveBoard(
                    initialBoard = GameEngine.toImmutable(swapped),
                    seedClears = seed,
                    spawnList = emptyList(),
                    preferredAnchors = listOf(a, b),
                    myToken = token,
                )
                return@launch
            }

            // Regular match-3+ check
            val matches = GameEngine.findMatchGroups(swapped, listOf(b, a))
            if (matches.isEmpty()) {
                sfx.invalid()
                _uiState.update { it.copy(board = originalBoard) }
                delay(165L)
                if (token != runToken.get()) return@launch
                _uiState.update { it.copy(isBusy = false) }
                resetIdleHint()
                return@launch
            }

            if (_uiState.value.mode == GameMode.MOVES) {
                _uiState.update { it.copy(movesLeft = max(0, it.movesLeft - 1)) }
            }

            val seedClears = mutableListOf<GridPos>()
            val spawnList = mutableListOf<Triple<GridPos, GemColor, SpecialType>>()
            for (m in matches) {
                seedClears.addAll(m.cells)
                if (m.spawnSpecial != SpecialType.NONE) {
                    spawnList.add(Triple(m.anchor, m.color, m.spawnSpecial))
                }
            }

            resolveBoard(
                initialBoard = GameEngine.toImmutable(swapped),
                seedClears = seedClears,
                spawnList = spawnList,
                preferredAnchors = listOf(b, a),
                myToken = token,
            )
        }
    }

    private suspend fun resolveBoard(
        initialBoard: List<List<Cell>>,
        seedClears: List<GridPos>,
        spawnList: List<Triple<GridPos, GemColor, SpecialType>>,
        preferredAnchors: List<GridPos>,
        myToken: Int,
    ) {
        var curBoard = GameEngine.cloneBoard(initialBoard)
        val curGoals = _uiState.value.goals.toMutableList()
        var combo = 0
        var pendingSeed = seedClears
        var pendingSpawns = spawnList
        var anchors = preferredAnchors

        while (myToken == runToken.get()) {
            val spawnMap = mutableMapOf<GridPos, Pair<GemColor, SpecialType>>()
            val clearQueue = mutableListOf<GridPos>()

            if (pendingSeed.isNotEmpty()) {
                clearQueue.addAll(pendingSeed)
                pendingSpawns.forEach { (pos, col, sp) -> spawnMap[pos] = col to sp }
                pendingSeed = emptyList()
                pendingSpawns = emptyList()
            } else {
                val groups = GameEngine.findMatchGroups(curBoard, anchors)
                anchors = emptyList()
                if (groups.isEmpty()) break
                for (g in groups) {
                    clearQueue.addAll(g.cells)
                    if (g.spawnSpecial != SpecialType.NONE) {
                        spawnMap[g.anchor] = g.color to g.spawnSpecial
                    }
                }
            }

            combo++
            sfx.match(combo)

            when {
                combo == 2 -> showComboBanner(resString(R.string.banner_combo_2))
                combo == 3 -> showComboBanner(resString(R.string.banner_combo_3))
                combo >= 4 -> showComboBanner(resString(R.string.banner_combo_super_fmt, combo))
            }

            // BFS special chain trigger
            val queuedSet = mutableSetOf<GridPos>()
            val triggeredSpecials = mutableSetOf<GridPos>()
            val expanded = mutableListOf<GridPos>()

            fun pushCell(r: Int, c: Int) {
                if (r !in 0 until BOARD_SIZE || c !in 0 until BOARD_SIZE) return
                if (!curBoard[r][c].active) return
                val pos = GridPos(r, c)
                if (queuedSet.add(pos)) {
                    expanded.add(pos)
                }
            }

            clearQueue.forEach { pushCell(it.r, it.c) }

            var head = 0
            var hasBombBlast = false
            while (head < expanded.size) {
                val pos = expanded[head++]
                val gem = curBoard[pos.r][pos.c].gem
                if (gem == null || gem.special == SpecialType.NONE || !triggeredSpecials.add(pos)) continue

                when (gem.special) {
                    SpecialType.H_LINE -> {
                        sfx.laser()
                        emitVfx(VfxCommand.Beam(pos.r, 0, pos.r, BOARD_SIZE - 1, Color(0xFFFEF08A), 18f))
                        emitVfx(VfxCommand.ScreenShake(6f))
                        for (cc in 0 until BOARD_SIZE) pushCell(pos.r, cc)
                    }

                    SpecialType.V_LINE -> {
                        sfx.laser()
                        emitVfx(VfxCommand.Beam(0, pos.c, BOARD_SIZE - 1, pos.c, Color(0xFFFEF08A), 18f))
                        emitVfx(VfxCommand.ScreenShake(6f))
                        for (rr in 0 until BOARD_SIZE) pushCell(rr, pos.c)
                    }

                    SpecialType.BOMB -> {
                        hasBombBlast = true
                        sfx.bomb()
                        emitVfx(VfxCommand.Explosion(pos.r, pos.c, Color(0xFFFB923C), ExplosionPower.BOMB))
                        emitVfx(VfxCommand.ScreenShake(10f))
                        for (dr in -1..1) {
                            for (dc in -1..1) {
                                pushCell(pos.r + dr, pos.c + dc)
                            }
                        }
                    }

                    SpecialType.COLOR -> {
                        sfx.rainbow()
                        val targetColor = GameEngine.getMostCommonColor(curBoard)
                        emitVfx(VfxCommand.ScreenShake(8f))
                        for (rr in 0 until BOARD_SIZE) {
                            for (cc in 0 until BOARD_SIZE) {
                                val tg = curBoard[rr][cc].gem
                                if (curBoard[rr][cc].active && tg != null && tg.color == targetColor) {
                                    emitVfx(VfxCommand.Beam(pos.r, pos.c, rr, cc, targetColor.particle, 8f))
                                    pushCell(rr, cc)
                                }
                            }
                        }
                    }

                    SpecialType.NONE -> Unit
                }
            }

            // Popping anticipation frame
            for (pos in expanded) {
                val cell = curBoard[pos.r][pos.c]
                if (cell.gem != null && !cell.locked) {
                    curBoard[pos.r][pos.c] = cell.copy(gem = cell.gem.copy(popping = true))
                }
            }
            _uiState.update { it.copy(board = GameEngine.toImmutable(curBoard)) }
            delay(if (hasBombBlast) 130L else 95L)
            if (myToken != runToken.get()) return

            // Clear gems, break ice, unlock chains, tally score & goals
            var stepScore = 0
            var brokeIce = false

            for (pos in expanded) {
                val cell = curBoard[pos.r][pos.c]
                if (!cell.active) continue

                if (cell.locked) {
                    curBoard[pos.r][pos.c] = cell.copy(locked = false)
                    emitVfx(VfxCommand.Explosion(pos.r, pos.c, Color(0xFFE2E8F0), ExplosionPower.ICE))
                    emitVfx(
                        VfxCommand.FloatingText(
                            pos.r,
                            pos.c,
                            "+10",
                            Color(0xFFF8FAFC),
                            Color(0xFF334155),
                            18f,
                        )
                    )
                    stepScore += 10
                    continue
                }

                val g = cell.gem ?: continue
                val pColor = if (g.special == SpecialType.COLOR) Color(0xFFFEF08A) else g.color.particle
                val power = if (g.special == SpecialType.BOMB) ExplosionPower.BOMB else ExplosionPower.NORMAL
                emitVfx(VfxCommand.Explosion(pos.r, pos.c, pColor, power))

                val pts = (if (g.special != SpecialType.NONE) 20 else 5) * combo
                stepScore += pts
                val textColor = when {
                    combo >= 3 -> Color(0xFFFDE047)
                    combo == 2 -> Color(0xFF86EFAC)
                    else -> Color(0xFF4ADE80)
                }
                emitVfx(
                    VfxCommand.FloatingText(
                        pos.r,
                        pos.c,
                        "$pts",
                        textColor,
                        Color(0xFF14532D),
                        if (combo >= 2) 22f else 18f,
                    )
                )

                if (g.special == SpecialType.NONE) {
                    val goalIdx = curGoals.indexOfFirst { it.color == g.color }
                    if (goalIdx != -1 && curGoals[goalIdx].collected < curGoals[goalIdx].target) {
                        val old = curGoals[goalIdx]
                        curGoals[goalIdx] = old.copy(collected = old.collected + 1)
                    }
                }

                val newIce = if (cell.ice > 0) {
                    brokeIce = true
                    emitVfx(VfxCommand.Explosion(pos.r, pos.c, Color(0xFFBAE6FD), ExplosionPower.ICE))
                    cell.ice - 1
                } else {
                    0
                }
                curBoard[pos.r][pos.c] = cell.copy(ice = newIce, gem = null)
            }

            if (brokeIce) sfx.ice()
            addScore(stepScore)
            _uiState.update { it.copy(goals = curGoals.toList()) }

            // Place newly formed special gems
            for ((pos, info) in spawnMap) {
                val cell = curBoard[pos.r][pos.c]
                if (cell.active && !cell.locked) {
                    curBoard[pos.r][pos.c] = cell.copy(
                        gem = GameEngine.createGem(info.first, info.second, newlySpawned = false)
                    )
                }
            }

            _uiState.update { it.copy(board = GameEngine.toImmutable(curBoard)) }
            delay(110L)
            if (myToken != runToken.get()) return

            // Gravity drop per column (skipping locked cells)
            val numColors = _uiState.value.config.numColors
            for (c in 0 until BOARD_SIZE) {
                val unlockedRows = mutableListOf<Int>()
                for (r in 0 until BOARD_SIZE) {
                    if (curBoard[r][c].active && !curBoard[r][c].locked) {
                        unlockedRows.add(r)
                    }
                }
                val survivors = mutableListOf<Gem>()
                for (i in unlockedRows.lastIndex downTo 0) {
                    val g = curBoard[unlockedRows[i]][c].gem
                    if (g != null) {
                        survivors.add(g.copy(popping = false, newlySpawned = false))
                    }
                }
                for (i in unlockedRows.lastIndex downTo 0) {
                    val rr = unlockedRows[i]
                    val idx = unlockedRows.lastIndex - i
                    val nextGem = if (idx < survivors.size) {
                        survivors[idx]
                    } else {
                        GameEngine.createGem(GameEngine.randomColor(numColors), SpecialType.NONE, newlySpawned = true)
                    }
                    curBoard[rr][c] = curBoard[rr][c].copy(gem = nextGem)
                }
            }

            _uiState.update { it.copy(board = GameEngine.toImmutable(curBoard)) }
            delay(230L)
            if (myToken != runToken.get()) return

            // Reset newlySpawned flag for next cascade iteration
            for (r in 0 until BOARD_SIZE) {
                for (c in 0 until BOARD_SIZE) {
                    val g = curBoard[r][c].gem
                    if (g != null && g.newlySpawned) {
                        curBoard[r][c] = curBoard[r][c].copy(gem = g.copy(newlySpawned = false))
                    }
                }
            }
        }

        if (myToken != runToken.get()) return

        // Evaluate win / lose / deadlock shuffle
        val iceLeft = GameEngine.countIceRemaining(curBoard)
        val goalsDone = curGoals.all { it.isDone }
        val state = _uiState.value

        if (iceLeft == 0 && goalsDone) {
            val moveBonus = if (state.mode == GameMode.MOVES) max(0, state.movesLeft) * 50 else 0
            if (moveBonus > 0) {
                addScore(moveBonus)
                showToast(resString(R.string.toast_move_bonus_fmt, moveBonus), 2000L)
            }
            val giftPool = listOf(BoosterKey.HAMMER, BoosterKey.SHUFFLE, BoosterKey.HINT)
            val gift = giftPool[state.config.level % giftPool.size]
            _uiState.update {
                it.copy(
                    boosters = it.boosters.adjust(gift, 1),
                    highestLevel = max(it.highestLevel, it.config.level + 1),
                    phase = ScreenPhase.WON,
                    isBusy = false,
                )
            }
            persistCurrentState()
            sfx.win()
            return
        }

        if (state.mode == GameMode.MOVES && state.movesLeft <= 0) {
            _uiState.update { it.copy(phase = ScreenPhase.LOST, isBusy = false) }
            persistCurrentState()
            sfx.lose()
            return
        }

        if (GameEngine.findValidMove(curBoard) == null) {
            showToast(resString(R.string.toast_auto_shuffle), 1300L)
            delay(380L)
            if (myToken != runToken.get()) return
            val shuffled = GameEngine.shuffleBoardGems(curBoard)
            _uiState.update { it.copy(board = shuffled) }
        }

        _uiState.update { it.copy(isBusy = false) }
        persistCurrentState()
        resetIdleHint()
    }

    override fun onCleared() {
        super.onCleared()
        sfx.release()
    }
}
