package com.easypuzzlebox.games.blocks

import kotlinx.serialization.Serializable
import kotlin.random.Random

/** Cells of a piece as (row, column) from its top left corner. */
data class Shape(val cells: List<Pair<Int, Int>>) {
    val rows = cells.maxOf { it.first } + 1
    val cols = cells.maxOf { it.second } + 1
}

@Serializable
data class Piece(val shape: Int, val color: Int)

@Serializable
data class BlocksState(
    /** 64 cells, row by row: 0 is empty, anything else is a colour. */
    val grid: List<Int>,
    /** Three pieces to place; null once used. */
    val pieces: List<Piece?>,
    val score: Int = 0,
    /** How many placements in a row have cleared a line. */
    val streak: Int = 0,
    val seed: Long,
    val undos: Int = FREE_UNDOS,
    val swaps: Int = FREE_SWAPS,
    val rescues: Int = MAX_RESCUES,
    val over: Boolean = false,
    val before: Snapshot? = null,
) {
    companion object {
        const val FREE_UNDOS = 2
        const val FREE_SWAPS = 1
        const val MAX_RESCUES = 2
    }
}

@Serializable
data class Snapshot(val grid: List<Int>, val pieces: List<Piece?>, val score: Int, val streak: Int, val seed: Long)

/** Rules for Block Puzzle: place pieces on an 8 by 8 board, full rows and columns disappear. */
object BlocksGame {
    const val SIZE = 8
    const val COLORS = 6
    /** Up to this score, every set of three pieces can be placed by someone who looks for the way. */
    private const val GENTLE_SCORE = 1500

    private fun shape(vararg rows: String) = Shape(
        rows.flatMapIndexed { r, line -> line.mapIndexedNotNull { c, ch -> if (ch == '#') r to c else null } },
    )

    val shapes: List<Shape> = listOf(
        shape("#"), shape("##"), shape("#", "#"),
        shape("###"), shape("#", "#", "#"),
        shape("####"), shape("#", "#", "#", "#"),
        shape("#####"), shape("#", "#", "#", "#", "#"),
        shape("##", "##"), shape("###", "###"), shape("##", "##", "##"), shape("###", "###", "###"),
        shape("#.", "##"), shape(".#", "##"), shape("##", "#."), shape("##", ".#"),
        shape("#..", "###"), shape("..#", "###"), shape("###", "#.."), shape("###", "..#"),
        shape("#.", "#.", "##"), shape(".#", ".#", "##"), shape("##", "#.", "#."), shape("##", ".#", ".#"),
        shape("#..", "#..", "###"), shape("..#", "..#", "###"), shape("###", "#..", "#.."), shape("###", "..#", "..#"),
        shape("###", ".#."), shape(".#.", "###"), shape("#.", "##", "#."), shape(".#", "##", ".#"),
        shape("##.", ".##"), shape(".##", "##."), shape("#.", "##", ".#"), shape(".#", "##", "#."),
    )

    /** Shape numbers to draw from: small pieces come up more often than the big awkward ones. */
    private val bag: List<Int> = shapes.flatMapIndexed { i, shape ->
        val size = shape.cells.size
        List(if (size >= 9) 1 else if (size >= 5) 2 else if (size == 4) 4 else 5) { i }
    }

    fun newGame(seed: Long): BlocksState =
        dealPieces(BlocksState(grid = List(SIZE * SIZE) { 0 }, pieces = listOf(null, null, null), seed = seed))

    fun fits(grid: List<Int>, shape: Shape, row: Int, col: Int) = shape.cells.all { (r, c) ->
        val y = row + r
        val x = col + c
        y in 0 until SIZE && x in 0 until SIZE && grid[y * SIZE + x] == 0
    }

    fun fitsAnywhere(grid: List<Int>, shape: Shape) =
        (0..SIZE - shape.rows).any { r -> (0..SIZE - shape.cols).any { c -> fits(grid, shape, r, c) } }

    private fun put(grid: List<Int>, shape: Shape, row: Int, col: Int, color: Int) =
        grid.toMutableList().also { g -> shape.cells.forEach { (r, c) -> g[(row + r) * SIZE + col + c] = color } }

    /** Every cell that is part of a full row or column. */
    fun fullLines(grid: List<Int>): Pair<Set<Int>, Int> {
        val cells = HashSet<Int>()
        var lines = 0
        for (i in 0 until SIZE) {
            val row = (0 until SIZE).map { i * SIZE + it }
            val col = (0 until SIZE).map { it * SIZE + i }
            for (line in listOf(row, col)) if (line.all { grid[it] != 0 }) {
                cells += line
                lines++
            }
        }
        return cells to lines
    }

    private fun clear(grid: List<Int>, cells: Set<Int>) = grid.mapIndexed { i, v -> if (i in cells) 0 else v }

    /** The new state plus the cells that were cleared, or null when the piece does not fit there. */
    fun place(state: BlocksState, index: Int, row: Int, col: Int): Pair<BlocksState, Set<Int>>? {
        val piece = state.pieces[index] ?: return null
        val shape = shapes[piece.shape]
        if (state.over || !fits(state.grid, shape, row, col)) return null
        val filled = put(state.grid, shape, row, col, piece.color)
        val (cleared, lines) = fullLines(filled)
        val grid = clear(filled, cleared)
        val streak = if (lines > 0) state.streak + 1 else 0
        val lineScore = 10 * lines * (lines + 1) / 2 * maxOf(1, streak)
        val emptyBonus = if (lines > 0 && grid.all { it == 0 }) 100 else 0
        var next = state.copy(
            grid = grid,
            pieces = state.pieces.mapIndexed { i, p -> if (i == index) null else p },
            score = state.score + shape.cells.size + lineScore + emptyBonus,
            streak = streak,
            before = Snapshot(state.grid, state.pieces, state.score, state.streak, state.seed),
        )
        if (next.pieces.all { it == null }) next = dealPieces(next)
        return next.copy(over = !hasMove(next)) to cleared
    }

    fun hasMove(state: BlocksState) = state.pieces.any { it != null && fitsAnywhere(state.grid, shapes[it.shape]) }

    /** Where the player probably means: the piece's middle on the tapped cell, or as close as it fits. */
    fun nearestFit(grid: List<Int>, shape: Shape, row: Int, col: Int): Pair<Int, Int>? {
        val top = row - (shape.rows - 1) / 2
        val left = col - (shape.cols - 1) / 2
        return (-1..1).flatMap { dr -> (-1..1).map { dc -> dr to dc } }
            .sortedBy { (dr, dc) -> dr * dr + dc * dc }
            .map { (dr, dc) -> top + dr to left + dc }
            .firstOrNull { (r, c) -> fits(grid, shape, r, c) }
    }

    private fun dealPieces(state: BlocksState): BlocksState {
        val random = Random(state.seed)
        fun draw() = List(3) { Piece(bag.random(random), 1 + random.nextInt(COLORS)) }
        var best = draw()
        var found = false
        for (attempt in 0 until 60) {
            val fair = if (state.score < GENTLE_SCORE) {
                canPlaceAll(state.grid, best.map { shapes[it.shape] })
            } else {
                best.any { fitsAnywhere(state.grid, shapes[it.shape]) }
            }
            if (fair) {
                found = true
                break
            }
            best = draw()
        }
        if (!found) {
            // Crowded board: hand over the biggest piece that still fits, with two small ones.
            val fitting = shapes.indices.filter { fitsAnywhere(state.grid, shapes[it]) }
            val first = fitting.maxByOrNull { shapes[it].cells.size } ?: 0
            best = listOf(first, random.nextInt(3), random.nextInt(3)).map { Piece(it, 1 + random.nextInt(COLORS)) }
        }
        return state.copy(pieces = best, seed = random.nextLong())
    }

    private fun canPlaceAll(grid: List<Int>, left: List<Shape>): Boolean {
        var budget = 400
        fun search(grid: List<Int>, left: List<Shape>): Boolean {
            if (left.isEmpty()) return true
            for (shape in left.distinct()) for (r in 0..SIZE - shape.rows) for (c in 0..SIZE - shape.cols) {
                if (!fits(grid, shape, r, c)) continue
                if (--budget < 0) return false
                val filled = put(grid, shape, r, c, 1)
                if (search(clear(filled, fullLines(filled).first), left - shape)) return true
            }
            return false
        }
        return search(grid, left)
    }

    fun undo(state: BlocksState): BlocksState? {
        val before = state.before ?: return null
        if (state.undos <= 0) return null
        return state.copy(
            grid = before.grid, pieces = before.pieces, score = before.score, streak = before.streak,
            seed = before.seed, undos = state.undos - 1, over = false, before = null,
        )
    }

    /** Swaps the pieces that are left for new ones that can be placed. */
    fun swap(state: BlocksState): BlocksState? {
        if (state.swaps <= 0) return null
        val dealt = dealPieces(state)
        val next = dealt.copy(swaps = state.swaps - 1, before = null)
        return next.copy(over = !hasMove(next))
    }

    /** Second chance: empties the four middle rows and deals new pieces. */
    fun rescue(state: BlocksState): BlocksState {
        val grid = state.grid.mapIndexed { i, v -> if (i / SIZE in 2..5) 0 else v }
        return dealPieces(state.copy(grid = grid, streak = 0, rescues = state.rescues - 1, over = false, before = null))
    }
}
