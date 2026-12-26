package com.easypuzzlebox.games.tiles

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.random.Random

/** Position in half-tile steps, so an upper layer can sit between the tiles below it. */
@Serializable
data class Spot(val x: Int, val y: Int, val layer: Int)

@Serializable
data class Pick(val tile: Int, val trayBefore: List<Int>)

@Serializable
data class TilesState(
    val level: Int,
    val spots: List<Spot>,
    /** Picture on each tile, by tile number. */
    val pictures: List<Int>,
    val board: Set<Int>,
    /** Tile numbers waiting in the tray, equal pictures side by side. */
    val tray: List<Int> = emptyList(),
    val history: List<Pick> = emptyList(),
    val undos: Int = FREE_UNDOS,
    val hints: Int = FREE_HINTS,
    val shuffles: Int = FREE_SHUFFLES,
    val solved: Boolean = false,
    val lost: Boolean = false,
) {
    companion object {
        const val FREE_UNDOS = 3
        const val FREE_HINTS = 2
        const val FREE_SHUFFLES = 1
    }
}

/** Rules for Tile Match: move free tiles to the tray, three alike disappear, a full tray ends the round. */
object TilesGame {
    const val TRAY = 7
    const val COLUMNS = 6
    const val ROWS = 7
    const val PICTURES = 16
    private const val RESCUE_TILES = 3

    /** A level together with an order of taps that is known to win it. */
    class Dealt(val state: TilesState, val winningOrder: List<Int>)

    fun tileCountFor(level: Int): Int {
        val steady = 12 + 3 * minOf(level, 14)
        // Every fifth level is a breather.
        return if (level > 5 && level % 5 == 0) steady - 12 else steady
    }

    fun newLevel(level: Int): TilesState = deal(level).state

    fun deal(level: Int): Dealt {
        val random = Random(level * 104_729L + 11)
        val count = tileCountFor(level)
        val spots = layout(count, layers = (2 + level / 4).coerceAtMost(4), random)
        val order = removalOrder(spots, spots.indices.toSet(), random)
        val kinds = minOf(3 + level / 2, PICTURES, count / 3)
        val pool = (0 until PICTURES).shuffled(random).take(kinds)
        val sets = List(count / 3) { pool[it % kinds] }.shuffled(random)
        val pictures = IntArray(count)

        // Hand out pictures along a winning order, with a few sets mixed into each other.
        val mixed = (1 + level / 4).coerceAtMost(3)
        val open = ArrayList<IntArray>() // picture, how many still to place
        var next = 0
        for (tile in order) {
            val canOpen = next < sets.size && open.size < mixed
            if (open.isEmpty() || canOpen && random.nextInt(100) < 55) {
                open += intArrayOf(sets[next++], 3)
            }
            val set = open[random.nextInt(open.size)]
            pictures[tile] = set[0]
            if (--set[1] == 0) open.remove(set)
        }
        val state = TilesState(level, spots, pictures.toList(), spots.indices.toSet())
        return Dealt(state, order)
    }

    /** Left-right mirrored layers, each one half a step in from the one below. */
    private fun layout(count: Int, layers: Int, random: Random): List<Spot> {
        val share = when (layers) {
            2 -> listOf(0.6, 0.4)
            3 -> listOf(0.45, 0.33, 0.22)
            else -> listOf(0.4, 0.3, 0.2, 0.1)
        }
        val spots = ArrayList<Spot>()
        for (layer in layers - 1 downTo 0) {
            val wanted = if (layer == 0) count - spots.size else (count * share[layer]).toInt() / 2 * 2
            val columns = COLUMNS - layer
            val rows = ROWS - layer
            val spotsHere = (0 until rows).flatMap { r -> (0 until columns).map { c -> Spot(layer + c * 2, layer + r * 2, layer) } }
            val middleX = COLUMNS - 1
            val middleY = ROWS - 1
            // Pick mirrored groups, close to the middle first, with some chance in it.
            val groups = spotsHere.groupBy { it.y to abs(it.x - middleX) }.values
                .sortedBy { g -> abs(g[0].x - middleX) + abs(g[0].y - middleY) * 0.8 + random.nextDouble() * 6 }
            val chosen = ArrayList<Spot>()
            for (group in groups) if (chosen.size + group.size <= wanted) chosen += group
            for (spot in spotsHere) if (chosen.size < wanted && spot !in chosen) chosen += spot
            spots += chosen
        }
        return spots.sortedWith(compareBy({ it.layer }, { it.y }, { it.x }))
    }

    private fun covers(upper: Spot, lower: Spot) =
        upper.layer > lower.layer && abs(upper.x - lower.x) < 2 && abs(upper.y - lower.y) < 2

    fun isFree(spots: List<Spot>, board: Set<Int>, tile: Int) =
        tile in board && board.none { covers(spots[it], spots[tile]) }

    private fun removalOrder(spots: List<Spot>, board: Set<Int>, random: Random): List<Int> {
        val left = board.toMutableSet()
        val order = ArrayList<Int>()
        while (left.isNotEmpty()) {
            val tile = left.filter { isFree(spots, left, it) }.random(random)
            left -= tile
            order += tile
        }
        return order
    }

    fun pick(state: TilesState, tile: Int): TilesState? {
        if (state.solved || state.lost || !isFree(state.spots, state.board, tile)) return null
        val picture = state.pictures[tile]
        val same = state.tray.indexOfLast { state.pictures[it] == picture }
        val tray = state.tray.toMutableList().also { it.add(if (same >= 0) same + 1 else it.size, tile) }
        val alike = tray.filter { state.pictures[it] == picture }
        if (alike.size == 3) tray.removeAll(alike)
        val board = state.board - tile
        return state.copy(
            board = board,
            tray = tray,
            history = state.history + Pick(tile, state.tray),
            solved = board.isEmpty() && tray.isEmpty(),
            lost = tray.size >= TRAY,
        )
    }

    fun undo(state: TilesState): TilesState? {
        val last = state.history.lastOrNull() ?: return null
        if (state.undos <= 0 || state.solved || state.lost) return null
        return state.copy(
            board = state.board + last.tile,
            tray = last.trayBefore,
            history = state.history.dropLast(1),
            undos = state.undos - 1,
        )
    }

    /** Free tiles worth tapping next: finishes a set if possible, otherwise starts the most open one. */
    fun suggest(state: TilesState): Int? {
        val free = state.board.filter { isFree(state.spots, state.board, it) }
        val inTray = state.tray.groupingBy { state.pictures[it] }.eachCount()
        val freeCount = free.groupingBy { state.pictures[it] }.eachCount()
        return free.maxByOrNull { tile ->
            val picture = state.pictures[tile]
            val held = inTray[picture] ?: 0
            val finishes = held + (freeCount[picture] ?: 0) >= 3
            val uncovers = state.board.count { covers(state.spots[tile], state.spots[it]) }
            (if (finishes) 100 else 0) + held * 30 + uncovers
        }
    }

    /** Deals the same pictures again over the tiles still on the board, so that there is a way to win. */
    fun shuffle(state: TilesState, random: Random = Random.Default): TilesState? {
        if (state.shuffles <= 0 || state.solved || state.lost || state.board.isEmpty()) return null
        return redeal(state, random).copy(shuffles = state.shuffles - 1)
    }

    private fun redeal(state: TilesState, random: Random): TilesState {
        val order = removalOrder(state.spots, state.board, random)
        val held = state.tray.groupingBy { state.pictures[it] }.eachCount()
        val onBoard = state.board.groupingBy { state.pictures[it] }.eachCount()
        // First finish what is in the tray, fullest sets first, then complete sets.
        val finish = held.entries.sortedByDescending { it.value }.flatMap { (picture, n) -> List(3 - n) { picture } }
        val rest = onBoard.flatMap { (picture, n) ->
            val used = held[picture]?.let { 3 - it } ?: 0
            List((n - used) / 3) { picture }
        }.shuffled(random).flatMap { picture -> List(3) { picture } }
        val pictures = state.pictures.toMutableList()
        order.zip(finish + rest).forEach { (tile, picture) -> pictures[tile] = picture }
        return state.copy(pictures = pictures, history = emptyList())
    }

    /** Second chance after losing: the newest tray tiles go back and the board is dealt again. */
    fun rescue(state: TilesState, random: Random = Random.Default): TilesState {
        val back = state.tray.takeLast(RESCUE_TILES)
        val opened = state.copy(
            board = state.board + back,
            tray = state.tray.dropLast(RESCUE_TILES),
            lost = false,
        )
        return redeal(opened, random)
    }
}
