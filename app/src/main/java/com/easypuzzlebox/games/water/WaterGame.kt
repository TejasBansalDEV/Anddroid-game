package com.easypuzzlebox.games.water

import kotlinx.serialization.Serializable
import kotlin.random.Random

typealias Tube = List<Int>

@Serializable
data class Pour(val from: Int, val to: Int, val count: Int)

@Serializable
data class WaterState(
    val level: Int,
    /** Each tube lists its colours from bottom to top. */
    val tubes: List<Tube>,
    val history: List<Pour> = emptyList(),
    val undos: Int = FREE_UNDOS,
    val hints: Int = FREE_HINTS,
    val extraTubes: Int = FREE_EXTRA_TUBES,
    val solved: Boolean = false,
) {
    companion object {
        const val FREE_UNDOS = 5
        const val FREE_HINTS = 2
        const val FREE_EXTRA_TUBES = 1
    }
}

/** Rules for Water Sort. Every level is dealt from its number, so level 12 is always the same level 12. */
object WaterGame {
    const val CAPACITY = 4
    const val MAX_COLORS = 9
    private const val EMPTY_TUBES = 2
    private const val SEARCH_LIMIT = 60_000

    /** Grows slowly, then settles into a gentle up-and-down so late levels never become a wall. */
    fun colorsFor(level: Int): Int = when {
        level <= 1 -> 3
        level <= 4 -> 4
        level <= 9 -> 5
        level <= 19 -> 6
        level <= 34 -> 7
        level <= 59 -> 8
        else -> 7 + level % 3
    }

    fun newLevel(level: Int): WaterState {
        val random = Random(level * 7919L + 13)
        val colors = colorsFor(level)
        while (true) {
            val units = (0 until colors).flatMap { c -> List(CAPACITY) { c } }.shuffled(random)
            val tubes = units.chunked(CAPACITY) + List(EMPTY_TUBES) { emptyList() }
            if (tubes.none(::isComplete) && solve(tubes) != null) {
                return WaterState(level = level, tubes = tubes)
            }
        }
    }

    fun isComplete(tube: Tube) = tube.size == CAPACITY && tube.all { it == tube[0] }

    fun isSolved(tubes: List<Tube>) = tubes.all { it.isEmpty() || isComplete(it) }

    /** How many units would move from [from] to [to]; 0 when the pour is not allowed. */
    fun pourCount(tubes: List<Tube>, from: Int, to: Int): Int {
        if (from == to) return 0
        val source = tubes[from]
        val target = tubes[to]
        if (source.isEmpty() || target.size == CAPACITY) return 0
        val color = source.last()
        if (target.isNotEmpty() && target.last() != color) return 0
        val run = source.takeLastWhile { it == color }.size
        return minOf(run, CAPACITY - target.size)
    }

    fun move(tubes: List<Tube>, from: Int, to: Int, count: Int): List<Tube> {
        val moved = tubes[from].takeLast(count)
        return tubes.mapIndexed { i, tube ->
            when (i) {
                from -> tube.dropLast(count)
                to -> tube + moved
                else -> tube
            }
        }
    }

    /** Null when the pour is not allowed. */
    fun pour(state: WaterState, from: Int, to: Int): WaterState? {
        if (state.solved) return null
        val count = pourCount(state.tubes, from, to)
        if (count == 0) return null
        val tubes = move(state.tubes, from, to, count)
        return state.copy(
            tubes = tubes,
            history = state.history + Pour(from, to, count),
            solved = isSolved(tubes),
        )
    }

    fun undo(state: WaterState): WaterState? {
        val last = state.history.lastOrNull() ?: return null
        if (state.undos <= 0 || state.solved) return null
        return state.copy(
            tubes = move(state.tubes, last.to, last.from, last.count),
            history = state.history.dropLast(1),
            undos = state.undos - 1,
        )
    }

    fun addTube(state: WaterState): WaterState? {
        if (state.extraTubes <= 0 || state.solved) return null
        return state.copy(tubes = state.tubes + listOf(emptyList()), extraTubes = state.extraTubes - 1)
    }

    /** A pour that changes something. Tipping a one-colour tube into an empty one does not. */
    private fun isUseful(tubes: List<Tube>, from: Int, to: Int): Boolean {
        if (pourCount(tubes, from, to) == 0 || isComplete(tubes[from])) return false
        return tubes[to].isNotEmpty() || tubes[from].any { it != tubes[from][0] }
    }

    fun isStuck(tubes: List<Tube>): Boolean =
        !isSolved(tubes) && tubes.indices.none { a -> tubes.indices.any { b -> isUseful(tubes, a, b) } }

    /** Finds a list of pours that finishes the level, or null if there is none (or it is too deep to find). */
    fun solve(start: List<Tube>): List<Pour>? {
        val seen = HashSet<List<Tube>>()
        val path = ArrayList<Pour>()
        val byContent = Comparator<Tube> { a, b ->
            if (a.size != b.size) return@Comparator a.size - b.size
            for (i in a.indices) if (a[i] != b[i]) return@Comparator a[i] - b[i]
            0
        }

        fun search(tubes: List<Tube>): Boolean {
            if (isSolved(tubes)) return true
            // Tube order does not matter, so sorted tubes count as the same position.
            if (seen.size > SEARCH_LIMIT || !seen.add(tubes.sortedWith(byContent))) return false
            val options = ArrayList<Pour>()
            for (from in tubes.indices) {
                var triedEmpty = false
                for (to in tubes.indices) {
                    if (!isUseful(tubes, from, to)) continue
                    if (tubes[to].isEmpty()) {
                        if (triedEmpty) continue
                        triedEmpty = true
                    }
                    options += Pour(from, to, pourCount(tubes, from, to))
                }
            }
            // Joining colours first, empty tubes last: finds an answer much sooner.
            options.sortBy { if (tubes[it.to].isEmpty()) 100 else -(tubes[it.to].size + it.count) }
            for (option in options) {
                path += option
                if (search(move(tubes, option.from, option.to, option.count))) return true
                path.removeAt(path.lastIndex)
            }
            return false
        }
        return if (search(start)) path else null
    }
}
