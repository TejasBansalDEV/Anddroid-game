package com.easypuzzlebox.games

import com.easypuzzlebox.games.water.WaterGame
import com.easypuzzlebox.games.water.WaterState
import org.junit.Assert.*
import org.junit.Test

class WaterGameTest {
    @Test fun `every level is fair and can be finished without help`() {
        for (level in (1..250) + listOf(999, 5000, 123_456)) {
            var state = WaterGame.newLevel(level)
            val colors = WaterGame.colorsFor(level)
            assertEquals(colors + 2, state.tubes.size)
            assertTrue(state.tubes.flatten().groupingBy { it }.eachCount().values.all { it == WaterGame.CAPACITY })
            assertFalse(state.solved)
            for (pour in WaterGame.solve(state.tubes)!!) state = WaterGame.pour(state, pour.from, pour.to)!!
            assertTrue("level $level", state.solved)
        }
    }

    @Test fun `same level number gives the same level`() {
        assertEquals(WaterGame.newLevel(17), WaterGame.newLevel(17))
        assertNotEquals(WaterGame.newLevel(17).tubes, WaterGame.newLevel(18).tubes)
    }

    @Test fun `pours only onto the same colour or into an empty tube, and never overfills`() {
        val state = WaterState(1, listOf(listOf(0, 1, 1), listOf(1, 1, 1), listOf(2, 0), emptyList()))
        assertNull(WaterGame.pour(state, 0, 2))
        assertNull(WaterGame.pour(state, 3, 0))
        assertNull(WaterGame.pour(state, 1, 1))
        val poured = WaterGame.pour(state, 0, 1)!!
        assertEquals(listOf(0, 1), poured.tubes[0])
        assertEquals(listOf(1, 1, 1, 1), poured.tubes[1])
        assertEquals(listOf(1, 1), WaterGame.pour(state, 0, 3)!!.tubes[3])
    }

    @Test fun `undo gives back exactly the last position until undos run out`() {
        var state = WaterGame.newLevel(8)
        val first = state
        val pour = WaterGame.solve(state.tubes)!!.first()
        repeat(WaterState.FREE_UNDOS) {
            state = WaterGame.undo(WaterGame.pour(state, pour.from, pour.to)!!)!!
            assertEquals(first.tubes, state.tubes)
        }
        assertNull(WaterGame.undo(WaterGame.pour(state, pour.from, pour.to)!!))
    }

    @Test fun `extra tube still allows undoing earlier pours`() {
        val start = WaterGame.newLevel(8)
        val pour = WaterGame.solve(start.tubes)!!.first()
        val state = WaterGame.addTube(WaterGame.pour(start, pour.from, pour.to)!!)!!
        assertEquals(start.tubes + listOf(emptyList()), WaterGame.undo(state)!!.tubes)
        assertNull(WaterGame.addTube(state))
    }

    @Test fun `notices when no pour helps any more`() {
        assertTrue(WaterGame.isStuck(listOf(listOf(0, 1, 0, 1), listOf(1, 0, 1, 0))))
        assertFalse(WaterGame.isStuck(listOf(listOf(0, 1, 0, 1), listOf(1, 0, 1, 0), emptyList())))
        assertFalse(WaterGame.isStuck(listOf(listOf(0, 0, 0, 0), emptyList())))
    }
}
