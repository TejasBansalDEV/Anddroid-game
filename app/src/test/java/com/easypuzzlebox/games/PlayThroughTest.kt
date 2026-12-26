package com.easypuzzlebox.games

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.easypuzzlebox.games.blocks.BlocksGame
import com.easypuzzlebox.games.blocks.BlocksState
import com.easypuzzlebox.games.blocks.Piece
import com.easypuzzlebox.games.data.Game
import com.easypuzzlebox.games.data.Store
import com.easypuzzlebox.games.sudoku.Difficulty
import com.easypuzzlebox.games.sudoku.SudokuGame
import com.easypuzzlebox.games.sudoku.SudokuState
import com.easypuzzlebox.games.tiles.TilesGame
import com.easypuzzlebox.games.tiles.TilesState
import com.easypuzzlebox.games.water.WaterGame
import com.easypuzzlebox.games.water.WaterState
import org.junit.Assert.*
import org.junit.Test

/** Plays the real screens by touch, the way a person would. */
class PlayThroughTest : ScreenTestBase() {
    @Test fun `water sort from the first tap to level 2`() {
        start()
        tapText("Water Sort")
        waitForTag("tube0")
        for (pour in WaterGame.solve(WaterGame.newLevel(1).tubes)!!) {
            tapTag("tube${pour.from}")
            tapTag("tube${pour.to}")
        }
        waitForText("Well done!")
        assertEquals(1, ads.rounds)
        shoot("water-done")
        tapText("Next level")
        waitForTag("tube0")
        assertTrue(has("Level 2"))
        assertEquals(2, store.level(Game.WATER))
        assertEquals("an ad chance only once per round", 1, ads.rounds)
    }

    @Test fun `water shapes are off until switched on in settings`() {
        assertFalse(store.symbols)
        store.setLevel(Game.WATER, 500) // a level with every colour
        start()
        tapText("Water Sort")
        waitForTag("tube0")
        shoot("water-all-colours")
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Settings").performClick()
        tapText("Shapes on the water colours")
        assertTrue(store.symbols)
        assertTrue("remembered next time", Store(rule.activity).symbols)
    }

    @Test fun `tile match from the first tap to level 2`() {
        start()
        tapText("Tile Match")
        waitForTag("tile0")
        for (tile in TilesGame.deal(1).winningOrder) tapTag("tile$tile")
        waitForText("Well done!")
        assertEquals(1, ads.rounds)
        tapText("Next level")
        waitForText("Level 2")
    }

    @Test fun `easy sudoku from start to finish`() {
        start()
        tapText("Sudoku")
        tapText("Easy")
        waitForTag("cell0")
        val puzzle = SudokuGame.newPuzzle(Difficulty.EASY, 1)
        for (cell in 0..80) if (puzzle.givens[cell] == 0) {
            tapTag("cell$cell")
            tapTag("key${puzzle.solution[cell]}")
        }
        waitForText("Well done!")
        assertEquals(1, ads.rounds)
        assertEquals(2, store.level(Game.SUDOKU, "EASY"))
        tapText("Next puzzle")
        waitForText("Easy · Puzzle 2")
    }

    private fun blocks(state: BlocksState) = store.saveRound(Game.BLOCKS, BlocksState.serializer(), state)
    private fun savedBlocks() = store.loadRound(Game.BLOCKS, BlocksState.serializer())!!

    @Test fun `block puzzle by dragging and by tapping`() {
        val square = Piece(BlocksGame.shapes.indexOfFirst { it.cells.size == 9 }, 2)
        blocks(BlocksState(List(64) { 0 }, listOf(square, square, square), seed = 3))
        start()
        tapText("Block Puzzle")
        waitForTag("piece0")
        rule.onNodeWithTag("piece0").performTouchInput {
            down(center)
            repeat(12) { moveBy(Offset(0f, -40f)) }
            up()
        }
        rule.waitForIdle()
        assertEquals("dragged piece landed", 9, savedBlocks().grid.count { it != 0 })
        assertNull(savedBlocks().pieces[0])
        tapTag("piece2")
        tapTag("square63")
        assertEquals("tapped piece landed", 18, savedBlocks().grid.count { it != 0 })
        assertNotEquals(0, savedBlocks().grid[63])
        rule.onNodeWithTag("score").assertTextEquals("18")
    }

    private fun crowded() = List(64) { if ((it / 8 + it % 8) % 2 == 0) 1 else 0 }

    private fun almostOver(): BlocksState {
        val square = Piece(BlocksGame.shapes.indexOfFirst { it.rows == 2 && it.cols == 2 && it.cells.size == 4 }, 3)
        return BlocksState(crowded(), listOf(Piece(0, 1), square, square), score = 240, seed = 3)
    }

    @Test fun `block puzzle second chance with a video, then the result`() {
        blocks(almostOver())
        start()
        tapText("Block Puzzle")
        waitForTag("piece0")
        tapTag("piece0"); tapTag("square1")
        waitForText("No more room")
        shoot("blocks-over")
        tapText("Watch video and continue")
        rule.waitForIdle()
        assertEquals(1, ads.videos)
        assertFalse(savedBlocks().over)
        assertEquals(0, ads.rounds)
    }

    @Test fun `block puzzle offline still ends properly`() {
        ads.rewardReady = false
        blocks(almostOver())
        start()
        tapText("Block Puzzle")
        waitForTag("piece0")
        tapTag("piece0"); tapTag("square1")
        waitForText("No more room")
        assertFalse(has("Watch video and continue"))
        tapText("Finish")
        waitForText("You scored 241")
        assertTrue(has("That is your new best score!"))
        assertEquals(241, store.bestBlocks)
        assertEquals(1, ads.rounds)
        shoot("blocks-done")
        tapText("Play again")
        waitForTag("piece0")
        rule.onNodeWithTag("score").assertTextEquals("0")
    }

    @Test fun `help runs out, then a video gives more`() {
        store.saveRound(Game.WATER, WaterState.serializer(), WaterGame.newLevel(3).copy(hints = 0))
        start()
        tapText("Water Sort")
        waitForTag("tube0")
        tapText("Hint")
        assertEquals("never starts a video without asking", 0, ads.videos)
        shoot("reward-ask")
        tapText("Watch video")
        rule.waitForIdle()
        assertEquals(3, store.loadRound(Game.WATER, WaterState.serializer())!!.hints)
    }

    @Test fun `help offline explains itself`() {
        ads.rewardReady = false
        store.saveRound(Game.TILES, TilesState.serializer(), TilesGame.newLevel(3).copy(hints = 0))
        start()
        tapText("Tile Match")
        waitForTag("tile0")
        tapText("Hint")
        rule.onNodeWithText("No video right now").assertIsDisplayed()
        tapText("OK")
        assertEquals(0, ads.videos)
    }

    @Test fun `a full tray offers a way on`() {
        // Six different tiles in the tray and a seventh to come.
        val base = TilesGame.newLevel(14)
        val kinds = base.pictures.distinct()
        val free = base.board.filter { TilesGame.isFree(base.spots, base.board, it) }
        val last = free.first()
        val tray = kinds.filter { it != base.pictures[last] }.take(6).map { kind -> base.board.first { base.pictures[it] == kind && it != last } }
        store.saveRound(Game.TILES, TilesState.serializer(), base.copy(board = base.board - tray.toSet(), tray = tray))
        start()
        tapText("Tile Match")
        waitForTag("tile$last")
        tapTag("tile$last")
        waitForText("The tray is full")
        shoot("tiles-lost")
        tapText("Watch video and continue")
        rule.waitForIdle()
        val saved = store.loadRound(Game.TILES, TilesState.serializer())!!
        assertFalse(saved.lost)
        assertEquals(4, saved.tray.size)
    }

    @Test fun `leaving in the middle keeps the game`() {
        start()
        tapText("Sudoku")
        tapText("Medium")
        waitForTag("cell0")
        val open = (0..80).first { SudokuGame.newPuzzle(Difficulty.MEDIUM, 1).givens[it] == 0 }
        val answer = SudokuGame.newPuzzle(Difficulty.MEDIUM, 1).solution[open]
        tapTag("cell$open"); tapTag("key$answer")
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        waitForText("What shall we play?")
        assertTrue(has("Continue"))
        val fresh = Store(rule.activity).loadRound(Game.SUDOKU, SudokuState.serializer())!!
        assertEquals("saved on the phone, not just in memory", answer, fresh.cells[open])
        tapText("Sudoku")
        waitForText("Medium · Puzzle 1")
    }
}
