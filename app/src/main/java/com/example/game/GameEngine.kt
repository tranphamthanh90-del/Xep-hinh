package com.example.game

import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

object GameEngine {

    private val gemIdCounter = AtomicLong(1L)

    // 8 continuous-column board masks guaranteeing smooth gravity with zero stuck columns
    val BOARD_MASKS: List<Array<IntArray>> = listOf(
        // 0: Soft octagon cut corners
        arrayOf(
            intArrayOf(0, 1, 1, 1, 1, 1, 1, 0),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(0, 1, 1, 1, 1, 1, 1, 0),
        ),
        // 1: Full 8x8 square
        Array(BOARD_SIZE) { IntArray(BOARD_SIZE) { 1 } },
        // 2: Stepped diamond top & bottom
        arrayOf(
            intArrayOf(0, 0, 1, 1, 1, 1, 0, 0),
            intArrayOf(0, 1, 1, 1, 1, 1, 1, 0),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(0, 1, 1, 1, 1, 1, 1, 0),
            intArrayOf(0, 0, 1, 1, 1, 1, 0, 0),
        ),
        // 3: Soft top bevel + tapered bottom
        arrayOf(
            intArrayOf(0, 1, 1, 1, 1, 1, 1, 0),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(0, 1, 1, 1, 1, 1, 1, 0),
            intArrayOf(0, 0, 1, 1, 1, 1, 0, 0),
        ),
        // 4: Castle crown top
        arrayOf(
            intArrayOf(0, 1, 1, 0, 0, 1, 1, 0),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
        ),
        // 5: Arched dome top
        arrayOf(
            intArrayOf(0, 0, 1, 1, 1, 1, 0, 0),
            intArrayOf(0, 1, 1, 1, 1, 1, 1, 0),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
        ),
        // 6: Double cut bottom
        arrayOf(
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(0, 1, 1, 1, 1, 1, 1, 0),
            intArrayOf(0, 0, 1, 1, 1, 1, 0, 0),
        ),
        // 7: Bird wings
        arrayOf(
            intArrayOf(1, 1, 0, 1, 1, 0, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(1, 1, 1, 1, 1, 1, 1, 1),
            intArrayOf(0, 1, 1, 1, 1, 1, 1, 0),
        ),
    )

    fun createSeededRandom(seed: Int): () -> Double {
        var s = seed.toUInt()
        return {
            s = s * 1664525u + 1013904223u
            s.toDouble() / 4294967296.0
        }
    }

    fun formatLevelLabel(level: Int): String {
        val safe = max(1, level)
        val world = (safe - 1) / 30 + 1
        val stage = (safe - 1) % 30 + 1
        return "$world-$stage"
    }

    fun randomColor(numColors: Int): GemColor {
        return GemColor.fromIndex(Random.nextInt(numColors.coerceIn(1, GemColor.entries.size)))
    }

    fun createGem(
        color: GemColor,
        special: SpecialType = SpecialType.NONE,
        newlySpawned: Boolean = false,
    ): Gem = Gem(
        id = gemIdCounter.getAndIncrement(),
        color = color,
        special = special,
        popping = false,
        newlySpawned = newlySpawned,
    )

    fun generateLevelConfig(level: Int): LevelConfig {
        val safeLv = max(1, level)
        val rand = createSeededRandom(safeLv * 9301 + 49297)
        val maskIndex = when (safeLv) {
            1, 21 -> 0
            else -> floor(rand() * BOARD_MASKS.size).toInt() % BOARD_MASKS.size
        }
        val mask = BOARD_MASKS[maskIndex]
        val activeCells = mutableListOf<GridPos>()
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                if (mask[r][c] == 1) activeCells.add(GridPos(r, c))
            }
        }

        val numColors = if (safeLv <= 2) 5 else 6

        val targetIceCount = min(
            activeCells.size - 10,
            max(5, floor(6.0 + safeLv * 0.9 + sin(safeLv * 0.7) * 3.0).toInt()),
        )

        val styleRoll = safeLv % 3
        val scoredCandidates = activeCells.map { pos ->
            val score = when (styleRoll) {
                0 -> -(pos.r * 2.0 + pos.c) + (rand() - 0.5) * 4.0
                1 -> abs(pos.r - 3.5) + abs(pos.c - 3.5) + (rand() - 0.5) * 2.5
                else -> rand()
            }
            pos to score
        }.sortedBy { it.second }.map { it.first }

        val doubleLayerChance = if (safeLv < 4) 0.0 else min(0.65, 0.14 + (safeLv - 4) * 0.028)
        val icePositions = mutableListOf<IcePos>()
        val seenIce = mutableSetOf<GridPos>()
        for (p in scoredCandidates.take(min(targetIceCount, scoredCandidates.size))) {
            if (seenIce.add(p)) {
                val layers = if (rand() < doubleLayerChance) 2 else 1
                icePositions.add(IcePos(p.r, p.c, layers))
            }
        }

        // Chain locks appear from level 10+
        val lockPositions = mutableListOf<GridPos>()
        if (safeLv >= 10) {
            val lockCount = min(10, floor((safeLv - 8) * 0.45).toInt() + 1)
            val lockPool = activeCells
                .filter { it.r in 2..6 }
                .map { it to rand() }
                .sortedBy { it.second }
                .map { it.first }
            lockPositions.addAll(lockPool.take(min(lockCount, lockPool.size)))
        }

        // 4 gem goals
        val palette = (0 until numColors).map { GemColor.fromIndex(it) }.toMutableList()
        for (i in palette.lastIndex downTo 1) {
            val j = floor(rand() * (i + 1)).toInt()
            val tmp = palette[i]
            palette[i] = palette[j]
            palette[j] = tmp
        }
        val chosenColors = palette.take(4)
        val baseGoal = min(48, floor(8.0 + sqrt(safeLv.toDouble()) * 3.8).toInt())
        val goals = chosenColors.mapIndexed { idx, col ->
            val offset = when (idx) {
                0 -> 2
                3 -> -1
                else -> 0
            }
            GoalItem(color = col, target = max(4, baseGoal + offset), collected = 0)
        }

        val totalIceLayers = icePositions.sumOf { it.layers }
        val maxMoves = max(
            18,
            min(46, (16.0 + totalIceLayers * 0.45 + goals.size * 2.2 + if (safeLv < 6) 6.0 else 2.0).roundToInt()),
        )

        return LevelConfig(
            level = safeLv,
            label = formatLevelLabel(safeLv),
            maskIndex = maskIndex,
            numColors = numColors,
            maxMoves = maxMoves,
            icePositions = icePositions,
            lockPositions = lockPositions,
            goals = goals,
        )
    }

    fun isAdjacent(a: GridPos, b: GridPos): Boolean = abs(a.r - b.r) + abs(a.c - b.c) == 1

    fun cloneBoard(board: List<List<Cell>>): MutableList<MutableList<Cell>> {
        return MutableList(BOARD_SIZE) { r ->
            MutableList(BOARD_SIZE) { c ->
                val cell = board[r][c]
                cell.copy(gem = cell.gem?.copy())
            }
        }
    }

    fun toImmutable(board: List<List<Cell>>): List<List<Cell>> {
        return List(BOARD_SIZE) { r ->
            List(BOARD_SIZE) { c ->
                val cell = board[r][c]
                cell.copy(gem = cell.gem?.copy())
            }
        }
    }

    data class RawRun(
        val color: GemColor,
        val isHorizontal: Boolean,
        val cells: List<GridPos>,
    )

    fun findRawRuns(board: List<List<Cell>>): List<RawRun> {
        val runs = mutableListOf<RawRun>()

        // Horizontal scan
        for (r in 0 until BOARD_SIZE) {
            var c = 0
            while (c < BOARD_SIZE) {
                val cell = board[r][c]
                val gem = cell.gem
                if (!cell.active || gem == null || gem.special == SpecialType.COLOR) {
                    c++
                    continue
                }
                val color = gem.color
                var end = c + 1
                while (end < BOARD_SIZE) {
                    val nextCell = board[r][end]
                    val nextGem = nextCell.gem
                    if (nextCell.active && nextGem != null && nextGem.special != SpecialType.COLOR && nextGem.color == color) {
                        end++
                    } else {
                        break
                    }
                }
                if (end - c >= 3) {
                    runs.add(RawRun(color, true, (c until end).map { GridPos(r, it) }))
                }
                c = end
            }
        }

        // Vertical scan
        for (c in 0 until BOARD_SIZE) {
            var r = 0
            while (r < BOARD_SIZE) {
                val cell = board[r][c]
                val gem = cell.gem
                if (!cell.active || gem == null || gem.special == SpecialType.COLOR) {
                    r++
                    continue
                }
                val color = gem.color
                var end = r + 1
                while (end < BOARD_SIZE) {
                    val nextCell = board[end][c]
                    val nextGem = nextCell.gem
                    if (nextCell.active && nextGem != null && nextGem.special != SpecialType.COLOR && nextGem.color == color) {
                        end++
                    } else {
                        break
                    }
                }
                if (end - r >= 3) {
                    runs.add(RawRun(color, false, (r until end).map { GridPos(it, c) }))
                }
                r = end
            }
        }

        return runs
    }

    fun findMatchGroups(
        board: List<List<Cell>>,
        preferredAnchors: List<GridPos> = emptyList(),
    ): List<MatchGroup> {
        val runs = findRawRuns(board)
        if (runs.isEmpty()) return emptyList()

        val visited = BooleanArray(runs.size)
        val groups = mutableListOf<MatchGroup>()

        for (i in runs.indices) {
            if (visited[i]) continue
            visited[i] = true
            val queue = ArrayDeque<Int>()
            queue.add(i)
            val cluster = mutableListOf(runs[i])
            val color = runs[i].color

            while (queue.isNotEmpty()) {
                val cur = queue.removeFirst()
                val curSet = runs[cur].cells.toHashSet()
                for (j in runs.indices) {
                    if (visited[j] || runs[j].color != color) continue
                    if (runs[j].cells.any { it in curSet }) {
                        visited[j] = true
                        queue.add(j)
                        cluster.add(runs[j])
                    }
                }
            }

            val cellSet = LinkedHashSet<GridPos>()
            var maxH = 0
            var maxV = 0
            for (rItem in cluster) {
                if (rItem.isHorizontal) maxH = max(maxH, rItem.cells.size)
                else maxV = max(maxV, rItem.cells.size)
                cellSet.addAll(rItem.cells)
            }
            val cells = cellSet.toList()

            val spawnSpecial = when {
                maxH >= 5 || maxV >= 5 -> SpecialType.COLOR
                maxH >= 3 && maxV >= 3 -> SpecialType.BOMB
                maxH == 4 -> SpecialType.H_LINE
                maxV == 4 -> SpecialType.V_LINE
                else -> SpecialType.NONE
            }

            var anchor = cells[cells.size / 2]
            for (pref in preferredAnchors) {
                if (pref in cellSet) {
                    anchor = pref
                    break
                }
            }

            groups.add(
                MatchGroup(
                    color = color,
                    cells = cells,
                    maxH = maxH,
                    maxV = maxV,
                    anchor = anchor,
                    spawnSpecial = spawnSpecial,
                )
            )
        }

        return groups
    }

    fun findValidMove(board: List<List<Cell>>): ValidMove? {
        val work = cloneBoard(board)
        val dirs = arrayOf(0 to 1, 1 to 0)
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                val ca = work[r][c]
                val ga = ca.gem
                if (!ca.active || ga == null || ca.locked) continue
                for ((dr, dc) in dirs) {
                    val nr = r + dr
                    val nc = c + dc
                    if (nr >= BOARD_SIZE || nc >= BOARD_SIZE) continue
                    val cb = work[nr][nc]
                    val gb = cb.gem
                    if (!cb.active || gb == null || cb.locked) continue

                    if (ga.special == SpecialType.COLOR ||
                        gb.special == SpecialType.COLOR ||
                        (ga.special != SpecialType.NONE && gb.special != SpecialType.NONE)
                    ) {
                        return ValidMove(GridPos(r, c), GridPos(nr, nc))
                    }

                    work[r][c] = ca.copy(gem = gb)
                    work[nr][nc] = cb.copy(gem = ga)
                    val hasMatch = findRawRuns(work).isNotEmpty()
                    work[r][c] = ca
                    work[nr][nc] = cb
                    if (hasMatch) {
                        return ValidMove(GridPos(r, c), GridPos(nr, nc))
                    }
                }
            }
        }
        return null
    }

    fun buildInitialBoard(config: LevelConfig): List<List<Cell>> {
        val mask = BOARD_MASKS[config.maskIndex]
        val iceLookup = config.icePositions.associate { GridPos(it.r, it.c) to it.layers }
        val lockLookup = config.lockPositions.toHashSet()

        repeat(25) {
            val board = MutableList(BOARD_SIZE) { mutableListOf<Cell>() }
            for (r in 0 until BOARD_SIZE) {
                for (c in 0 until BOARD_SIZE) {
                    val active = mask[r][c] == 1
                    if (!active) {
                        board[r].add(Cell(r, c, active = false))
                        continue
                    }
                    val forbidden = mutableSetOf<GemColor>()
                    if (c >= 2) {
                        val g1 = board[r][c - 1].gem
                        val g2 = board[r][c - 2].gem
                        if (g1 != null && g2 != null && g1.color == g2.color) {
                            forbidden.add(g1.color)
                        }
                    }
                    if (r >= 2) {
                        val g1 = board[r - 1][c].gem
                        val g2 = board[r - 2][c].gem
                        if (g1 != null && g2 != null && g1.color == g2.color) {
                            forbidden.add(g1.color)
                        }
                    }
                    val options = (0 until config.numColors)
                        .map { GemColor.fromIndex(it) }
                        .filter { it !in forbidden }
                    val chosen = if (options.isNotEmpty()) {
                        options[Random.nextInt(options.size)]
                    } else {
                        randomColor(config.numColors)
                    }
                    val pos = GridPos(r, c)
                    board[r].add(
                        Cell(
                            r = r,
                            c = c,
                            active = true,
                            ice = iceLookup[pos] ?: 0,
                            locked = pos in lockLookup,
                            gem = createGem(chosen),
                        )
                    )
                }
            }
            if (findValidMove(board) != null) {
                return toImmutable(board)
            }
        }

        // Guaranteed fallback with a rainbow gem
        val fallback = MutableList(BOARD_SIZE) { r ->
            MutableList(BOARD_SIZE) { c ->
                val active = mask[r][c] == 1
                val pos = GridPos(r, c)
                Cell(
                    r = r,
                    c = c,
                    active = active,
                    ice = if (active) iceLookup[pos] ?: 0 else 0,
                    locked = active && pos in lockLookup,
                    gem = if (active) createGem(randomColor(config.numColors)) else null,
                )
            }
        }
        for (r in 2 until 6) {
            for (c in 2 until 6) {
                val cell = fallback[r][c]
                if (cell.active && !cell.locked && cell.gem != null) {
                    fallback[r][c] = cell.copy(gem = cell.gem.copy(special = SpecialType.COLOR))
                    return toImmutable(fallback)
                }
            }
        }
        return toImmutable(fallback)
    }

    fun shuffleBoardGems(currentBoard: List<List<Cell>>): List<List<Cell>> {
        val next = cloneBoard(currentBoard)
        val coords = mutableListOf<GridPos>()
        val colors = mutableListOf<GemColor>()

        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                val cell = next[r][c]
                if (cell.active && !cell.locked && cell.gem != null && cell.gem.special == SpecialType.NONE) {
                    coords.add(GridPos(r, c))
                    colors.add(cell.gem.color)
                }
            }
        }
        if (coords.size < 3) return toImmutable(next)

        repeat(30) {
            colors.shuffle()
            coords.forEachIndexed { idx, p ->
                next[p.r][p.c] = next[p.r][p.c].copy(
                    gem = createGem(colors[idx], SpecialType.NONE, newlySpawned = true)
                )
            }
            if (findRawRuns(next).isEmpty() && findValidMove(next) != null) {
                return toImmutable(next)
            }
        }

        val first = coords.first()
        val cell = next[first.r][first.c]
        if (cell.gem != null) {
            next[first.r][first.c] = cell.copy(gem = cell.gem.copy(special = SpecialType.COLOR))
        }
        return toImmutable(next)
    }

    fun getMostCommonColor(board: List<List<Cell>>): GemColor {
        val counts = IntArray(GemColor.entries.size)
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                val cell = board[r][c]
                val gem = cell.gem
                if (cell.active && gem != null && gem.special != SpecialType.COLOR) {
                    counts[gem.color.index]++
                }
            }
        }
        var bestIdx = 0
        for (i in 1 until counts.size) {
            if (counts[i] > counts[bestIdx]) bestIdx = i
        }
        return GemColor.fromIndex(bestIdx)
    }

    fun countIceRemaining(board: List<List<Cell>>): Int {
        var total = 0
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                if (board[r][c].active && board[r][c].ice > 0) total++
            }
        }
        return total
    }
}
