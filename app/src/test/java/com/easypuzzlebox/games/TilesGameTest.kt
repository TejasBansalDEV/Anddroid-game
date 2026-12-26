package com.easypuzzlebox.games

import com.easypuzzlebox.games.tiles.TilesGame
import com.easypuzzlebox.games.tiles.TilesState
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class TilesGameTest {
    @Test fun `every level can be won without help`() {
        for (level in (1..300) + listOf(1000, 99_999)) {
            val dealt = TilesGame.deal(level)
            var state = dealt.state
            assertEquals("level $level", TilesGame.tileCountFor(level), state.spots.size)
            assertEquals("no two tiles in one spot", state.spots.size, state.spots.toSet().size)
            assertTrue(state.pictures.groupingBy { it }.eachCount().values.all { it % 3 == 0 })
            assertTrue(state.spots.all { it.x in 0..(TilesGame.COLUMNS - 1) * 2 && it.y in 0..(TilesGame.ROWS - 1) * 2 })
            for (tile in dealt.winningOrder) {
                state = TilesGame.pick(state, tile) ?: error("level $level: tile $tile is covered")
                assertFalse("level $level lost", state.lost)
            }
            assertTrue("level $level", state.solved)
        }
    }

    @Test fun `covered tiles cannot be taken`() {
        val state = TilesGame.newLevel(10)
        val covered = state.board.first { !TilesGame.isFree(state.spots, state.board, it) }
        assertNull(TilesGame.pick(state, covered))
    }

    /** Takes free tiles with pictures not in the tray yet, to lose on purpose. */
    private fun loseOnPurpose(level: Int): TilesState? {
        var state = TilesGame.newLevel(level)
        while (!state.lost && !state.solved) {
            val held = state.tray.groupingBy { state.pictures[it] }.eachCount()
            val tile = state.board.filter { TilesGame.isFree(state.spots, state.board, it) }
                .minBy { held[state.pictures[it]] ?: 0 }
            state = TilesGame.pick(state, tile)!!
        }
        return state.takeIf { it.lost }
    }

    @Test fun `a full tray loses, and the rescue always leaves a way to win`() {
        val lostGames = (1..80).mapNotNull(::loseOnPurpose)
        assertTrue("expected plenty of lost games, got ${lostGames.size}", lostGames.size > 30)
        for (lost in lostGames) {
            assertEquals(TilesGame.TRAY, lost.tray.size)
            assertNull(TilesGame.pick(lost, lost.board.first()))
            val saved = TilesGame.rescue(lost, Random(lost.level))
            assertFalse(saved.lost)
            assertEquals(4, saved.tray.size)
            val all = saved.board + saved.tray
            assertTrue(all.groupingBy { saved.pictures[it] }.eachCount().values.all { it % 3 == 0 })
            assertTrue("level ${lost.level} winnable", canWin(saved))
        }
    }

    /** Plays randomly many times; the way to win that the deal guarantees is easy to stumble on this way. */
    private fun canWin(start: TilesState): Boolean {
        val random = Random(1)
        repeat(4000) {
            var state = start
            while (!state.lost && !state.solved) {
                val best = TilesGame.suggest(state)!!
                val free = state.board.filter { TilesGame.isFree(state.spots, state.board, it) }
                state = TilesGame.pick(state, if (random.nextInt(4) > 0) best else free.random(random))!!
            }
            if (state.solved) return true
        }
        return false
    }

    @Test fun `undo works even across a completed set`() {
        val dealt = TilesGame.deal(1)
        var state = dealt.state
        val seen = mutableListOf(state)
        for (tile in dealt.winningOrder.take(3)) {
            state = TilesGame.pick(state, tile)!!
            seen += state
        }
        val back = TilesGame.undo(state)!!
        assertEquals(seen[2].board, back.board)
        assertEquals(seen[2].tray, back.tray)
    }

    @Test fun `shuffle keeps the same pictures and uses one up`() {
        val state = TilesGame.pick(TilesGame.newLevel(12), TilesGame.deal(12).winningOrder[0])!!
        val shuffled = TilesGame.shuffle(state, Random(3))!!
        fun TilesState.count() = (board + tray).map { pictures[it] }.sorted()
        assertEquals(state.count(), shuffled.count())
        assertEquals(state.tray, shuffled.tray)
        assertNull(TilesGame.shuffle(shuffled))
    }
}
