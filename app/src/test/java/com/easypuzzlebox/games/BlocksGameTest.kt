package com.easypuzzlebox.games

import com.easypuzzlebox.games.blocks.BlocksGame
import com.easypuzzlebox.games.blocks.BlocksState
import com.easypuzzlebox.games.blocks.Piece
import org.junit.Assert.*
import org.junit.Test

class BlocksGameTest {
    private val single = Piece(0, 1)
    private fun state(grid: List<Int>, vararg pieces: Piece?) =
        BlocksState(grid = grid, pieces = pieces.toList(), seed = 5)

    @Test fun `a full row and column disappear together and score`() {
        val grid = MutableList(64) { 0 }
        for (i in 0..7) if (i != 3) { grid[3 * 8 + i] = 2; grid[i * 8 + 3] = 2 }
        grid[63] = 4
        val (next, cleared) = BlocksGame.place(state(grid, single, single, null), 0, 3, 3)!!
        assertEquals(15, cleared.size)
        assertEquals(1, next.grid.count { it != 0 })
        assertEquals(1 + 30, next.score)
        assertEquals(1, next.streak)
    }

    @Test fun `pieces cannot overlap or hang over the edge`() {
        val grid = List(64) { if (it == 0) 1 else 0 }
        val bar = BlocksGame.shapes.indexOfFirst { it.cols == 5 && it.rows == 1 }
        val s = state(grid, single, Piece(bar, 1), null)
        assertNull(BlocksGame.place(s, 0, 0, 0))
        assertNull(BlocksGame.place(s, 1, 1, 4))
        assertNotNull(BlocksGame.place(s, 1, 1, 3))
        assertNull(BlocksGame.place(s, 2, 1, 1))
    }

    @Test fun `game is over only when nothing fits, and rescue makes room`() {
        // Checkerboard: only the single square fits.
        val grid = List(64) { if ((it / 8 + it % 8) % 2 == 0) 1 else 0 }
        val square = Piece(BlocksGame.shapes.indexOfFirst { it.rows == 2 && it.cells.size == 4 && it.cols == 2 }, 1)
        val over = BlocksGame.place(state(grid, single, square, square), 0, 0, 1)!!.first
        assertTrue(over.over)
        val rescued = BlocksGame.rescue(over)
        assertFalse(rescued.over)
        assertTrue(BlocksGame.hasMove(rescued))
        assertEquals(BlocksState.MAX_RESCUES - 1, rescued.rescues)
        assertEquals(over.score, rescued.score)
    }

    @Test fun `undo restores the board, score and pieces`() {
        val start = BlocksGame.newGame(1)
        val placed = BlocksGame.place(start, 0, 0, 0)!!.first
        val back = BlocksGame.undo(placed)!!
        assertEquals(start.grid, back.grid)
        assertEquals(start.pieces, back.pieces)
        assertEquals(0, back.score)
        assertNull("only one step back", BlocksGame.undo(back))
    }

    @Test fun `long games keep dealing playable pieces and always end cleanly`() {
        val lengths = (1L..25L).map { seed ->
            var s = BlocksGame.newGame(seed)
            var moves = 0
            while (!s.over && moves < 600) {
                // Plays like a careful beginner: the spot that leaves the board emptiest and tidiest.
                val best = s.pieces.indices.flatMap { i ->
                    val piece = s.pieces[i] ?: return@flatMap emptyList()
                    (0..7).flatMap { r -> (0..7).mapNotNull { c -> BlocksGame.place(s, i, r, c)?.first } }
                        .also { require(it.isEmpty() || piece.shape in BlocksGame.shapes.indices) }
                }.minBy { n -> n.grid.count { it != 0 } * 3 + holes(n.grid) }
                s = best
                moves++
            }
            assertTrue(s.over || BlocksGame.hasMove(s))
            moves
        }
        println("block puzzle: moves per game with a careful beginner = ${lengths.sorted()}")
        assertTrue("games should last a while: $lengths", lengths.sorted()[12] > 40)
    }

    private fun holes(g: List<Int>) = (0..63).count { i ->
        g[i] == 0 && listOf(i - 8, i + 8, if (i % 8 > 0) i - 1 else -1, if (i % 8 < 7) i + 1 else -1)
            .all { it !in 0..63 || g[it] != 0 }
    }

    @Test fun `tapping near a gap finds the spot that was meant`() {
        val empty = List(64) { 0 }
        val square = BlocksGame.shapes.first { it.rows == 3 && it.cells.size == 9 }
        assertEquals(2 to 2, BlocksGame.nearestFit(empty, square, 3, 3))
        assertEquals(0 to 0, BlocksGame.nearestFit(empty, square, 0, 0))
    }
}
