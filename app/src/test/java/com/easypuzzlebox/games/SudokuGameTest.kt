package com.easypuzzlebox.games

import com.easypuzzlebox.games.sudoku.Difficulty
import com.easypuzzlebox.games.sudoku.SudokuGame
import com.easypuzzlebox.games.sudoku.SudokuState
import org.junit.Assert.*
import org.junit.Test

class SudokuGameTest {
    @Test fun `every puzzle has one answer and the right difficulty`() {
        for (difficulty in Difficulty.entries) for (number in 1..60) {
            val state = SudokuGame.newPuzzle(difficulty, number)
            val name = "$difficulty $number"
            for (unit in 0..8) {
                val digits = (1..9).toSet()
                assertEquals(name, digits, (0..80).filter { SudokuGame.row(it) == unit }.map { state.solution[it] }.toSet())
                assertEquals(name, digits, (0..80).filter { SudokuGame.col(it) == unit }.map { state.solution[it] }.toSet())
                assertEquals(name, digits, (0..80).filter { SudokuGame.box(it) == unit }.map { state.solution[it] }.toSet())
            }
            assertTrue(name, (0..80).all { state.givens[it] == 0 || state.givens[it] == state.solution[it] })
            assertEquals(name, 1, SudokuGame.countSolutions(state.givens.toIntArray(), 2))
            val givens = state.givens.count { it != 0 }
            assertTrue("$name has $givens", givens >= difficulty.givens - 1 && givens <= difficulty.givens + 6)
            if (difficulty != Difficulty.HARD) assertTrue(name, SudokuGame.solvableByLogic(state.givens.toIntArray()))
        }
    }

    private val puzzle = SudokuGame.newPuzzle(Difficulty.EASY, 1)
    private val open = (0..80).first { puzzle.givens[it] == 0 }

    @Test fun `filling in every answer solves it`() {
        var state = puzzle
        for (cell in 0..80) if (!state.isGiven(cell)) {
            assertFalse(state.solved)
            state = SudokuGame.enter(state, cell, state.solution[cell])
        }
        assertTrue(state.solved)
        assertTrue((1..9).all { SudokuGame.remaining(state, it) == 0 })
    }

    @Test fun `wrong numbers are marked, can be undone, and printed numbers never change`() {
        val wrong = (1..9).first { it != puzzle.solution[open] }
        val state = SudokuGame.enter(puzzle, open, wrong)
        assertTrue(state.isWrong(open))
        assertEquals(puzzle.cells, SudokuGame.undo(state).cells)
        assertEquals(0, SudokuGame.enter(state, open, wrong).cells[open])
        val given = (0..80).first { puzzle.isGiven(it) }
        assertSame(puzzle, SudokuGame.enter(puzzle, given, 5))
        assertSame(puzzle, SudokuGame.erase(puzzle, given))
    }

    @Test fun `a right answer tidies up notes and undo brings them back`() {
        val digit = puzzle.solution[open]
        val peer = SudokuGame.peers[open].first { puzzle.cells[it] == 0 }
        val noted = SudokuGame.toggleNote(puzzle, peer, digit)
        assertNotEquals(0, noted.notes[peer])
        val answered = SudokuGame.enter(noted, open, digit)
        assertEquals(0, answered.notes[peer])
        assertEquals(noted.notes, SudokuGame.undo(answered).notes)
    }

    @Test fun `hints fill the chosen cell and run out`() {
        var state = puzzle
        repeat(SudokuState.FREE_HINTS) { i ->
            val (next, cell) = SudokuGame.hint(state, if (i == 0) open else null)!!
            if (i == 0) assertEquals(open, cell)
            assertEquals(next.solution[cell], next.cells[cell])
            state = next
        }
        assertNull(SudokuGame.hint(state, null))
    }
}
