package com.easypuzzlebox.games.sudoku

import kotlinx.serialization.Serializable
import kotlin.random.Random

@Serializable
enum class Difficulty(val givens: Int) { EASY(44), MEDIUM(35), HARD(29) }

@Serializable
data class SudokuEdit(val cell: Int, val value: Int, val notes: Int)

@Serializable
data class SudokuState(
    val number: Int,
    val difficulty: Difficulty,
    val solution: List<Int>,
    val givens: List<Int>,
    /** What is on the board now, 0 for empty. */
    val cells: List<Int>,
    /** Pencil notes: bit n is set when the player noted the digit n. */
    val notes: List<Int> = List(81) { 0 },
    /** What each changed cell looked like before the change, oldest first. */
    val history: List<List<SudokuEdit>> = emptyList(),
    val hints: Int = FREE_HINTS,
    val solved: Boolean = false,
) {
    fun isGiven(cell: Int) = givens[cell] != 0
    fun isWrong(cell: Int) = cells[cell] != 0 && cells[cell] != solution[cell]

    companion object {
        const val FREE_HINTS = 3
    }
}

/** Rules for Sudoku. Every puzzle has exactly one answer; easy and medium never need guessing. */
object SudokuGame {
    private const val ALL = 0b1111111110

    fun row(cell: Int) = cell / 9
    fun col(cell: Int) = cell % 9
    fun box(cell: Int) = row(cell) / 3 * 3 + col(cell) / 3

    private val units: List<IntArray> =
        List(9) { r -> IntArray(9) { r * 9 + it } } +
            List(9) { c -> IntArray(9) { it * 9 + c } } +
            List(9) { b -> IntArray(9) { (b / 3 * 3 + it / 3) * 9 + b % 3 * 3 + it % 3 } }

    val peers: List<IntArray> = List(81) { cell ->
        units.filter { cell in it }.flatMap { it.toList() }.toSet().minus(cell).toIntArray()
    }

    fun newPuzzle(difficulty: Difficulty, number: Int): SudokuState {
        val random = Random(difficulty.ordinal * 1_000_003L + number * 31L + 7)
        val solution = IntArray(81)
        fill(solution, random)
        val puzzle = solution.copyOf()
        var left = 81
        // Remove opposite cells together: the puzzle looks balanced, like in a newspaper.
        for (cell in (0..40).shuffled(random)) {
            if (left <= difficulty.givens) break
            val other = 80 - cell
            val a = puzzle[cell]
            val b = puzzle[other]
            puzzle[cell] = 0
            puzzle[other] = 0
            val fair = if (difficulty == Difficulty.HARD) countSolutions(puzzle, 2) == 1 else solvableByLogic(puzzle)
            if (fair) {
                left -= if (cell == other) 1 else 2
            } else {
                puzzle[cell] = a
                puzzle[other] = b
            }
        }
        val givens = puzzle.toList()
        return SudokuState(number, difficulty, solution.toList(), givens, givens)
    }

    fun enter(state: SudokuState, cell: Int, digit: Int): SudokuState {
        if (state.solved || state.isGiven(cell)) return state
        // Tapping the same number again takes it away.
        val value = if (state.cells[cell] == digit) 0 else digit
        val changed = mutableListOf(SudokuEdit(cell, state.cells[cell], state.notes[cell]))
        val cells = state.cells.toMutableList().also { it[cell] = value }
        val notes = state.notes.toMutableList().also { it[cell] = 0 }
        if (value != 0 && value == state.solution[cell]) {
            // A right answer clears that digit from the notes it rules out.
            for (peer in peers[cell]) if (notes[peer] and (1 shl value) != 0) {
                changed += SudokuEdit(peer, cells[peer], notes[peer])
                notes[peer] = notes[peer] and (1 shl value).inv()
            }
        }
        return state.copy(
            cells = cells,
            notes = notes,
            history = state.history + listOf(changed),
            solved = cells == state.solution,
        )
    }

    fun toggleNote(state: SudokuState, cell: Int, digit: Int): SudokuState {
        if (state.solved || state.isGiven(cell) || state.cells[cell] != 0) return state
        val notes = state.notes.toMutableList().also { it[cell] = it[cell] xor (1 shl digit) }
        return state.copy(notes = notes, history = state.history + listOf(listOf(SudokuEdit(cell, 0, state.notes[cell]))))
    }

    fun erase(state: SudokuState, cell: Int): SudokuState {
        if (state.solved || state.isGiven(cell)) return state
        if (state.cells[cell] == 0 && state.notes[cell] == 0) return state
        val before = SudokuEdit(cell, state.cells[cell], state.notes[cell])
        return state.copy(
            cells = state.cells.toMutableList().also { it[cell] = 0 },
            notes = state.notes.toMutableList().also { it[cell] = 0 },
            history = state.history + listOf(listOf(before)),
        )
    }

    fun undo(state: SudokuState): SudokuState {
        val last = state.history.lastOrNull()
        if (last == null || state.solved) return state
        val cells = state.cells.toMutableList()
        val notes = state.notes.toMutableList()
        for (edit in last) {
            cells[edit.cell] = edit.value
            notes[edit.cell] = edit.notes
        }
        return state.copy(cells = cells, notes = notes, history = state.history.dropLast(1))
    }

    /** Fills [preferred] if it still needs an answer, otherwise the easiest open cell. Returns the cell too. */
    fun hint(state: SudokuState, preferred: Int?): Pair<SudokuState, Int>? {
        if (state.hints <= 0 || state.solved) return null
        val open = (0..80).filter { state.cells[it] != state.solution[it] }
        val cell = preferred?.takeIf { it in open }
            ?: open.minByOrNull { cell -> peers[cell].count { state.cells[it] == 0 } }
            ?: return null
        val filled = enter(state, cell, state.solution[cell])
        // A hint is final, so undo cannot take it back.
        return filled.copy(hints = state.hints - 1, history = emptyList()) to cell
    }

    /** How many of [digit] still have to be placed. */
    fun remaining(state: SudokuState, digit: Int) =
        9 - (0..80).count { state.cells[it] == digit && state.solution[it] == digit }

    private fun candidates(cells: IntArray, cell: Int): Int {
        var used = 0
        for (peer in peers[cell]) used = used or (1 shl cells[peer])
        return ALL and used.inv()
    }

    private fun fill(cells: IntArray, random: Random): Boolean {
        val cell = tightest(cells) ?: return true
        val options = candidates(cells, cell)
        for (digit in (1..9).shuffled(random)) if (options and (1 shl digit) != 0) {
            cells[cell] = digit
            if (fill(cells, random)) return true
        }
        cells[cell] = 0
        return false
    }

    private fun tightest(cells: IntArray): Int? {
        var best: Int? = null
        var fewest = 10
        for (cell in 0..80) if (cells[cell] == 0) {
            val count = Integer.bitCount(candidates(cells, cell))
            if (count < fewest) {
                fewest = count
                best = cell
                if (count <= 1) break
            }
        }
        return best
    }

    fun countSolutions(cells: IntArray, limit: Int): Int {
        val cell = tightest(cells) ?: return 1
        val options = candidates(cells, cell)
        var found = 0
        for (digit in 1..9) if (options and (1 shl digit) != 0) {
            cells[cell] = digit
            found += countSolutions(cells, limit - found)
            if (found >= limit) break
        }
        cells[cell] = 0
        return found
    }

    /** True when a person can finish it by only asking "what fits here?" and "where does this number go?". */
    fun solvableByLogic(puzzle: IntArray): Boolean {
        val cells = puzzle.copyOf()
        var progress = true
        while (progress) {
            progress = false
            for (cell in 0..80) if (cells[cell] == 0) {
                val options = candidates(cells, cell)
                if (options == 0) return false
                if (Integer.bitCount(options) == 1) {
                    cells[cell] = Integer.numberOfTrailingZeros(options)
                    progress = true
                }
            }
            for (unit in units) for (digit in 1..9) {
                if (unit.any { cells[it] == digit }) continue
                val places = unit.filter { cells[it] == 0 && candidates(cells, it) and (1 shl digit) != 0 }
                if (places.isEmpty()) return false
                if (places.size == 1) {
                    cells[places[0]] = digit
                    progress = true
                }
            }
        }
        return cells.none { it == 0 }
    }
}
