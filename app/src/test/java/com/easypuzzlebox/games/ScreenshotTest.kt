package com.easypuzzlebox.games

import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.geometry.Offset
import com.easypuzzlebox.games.blocks.BlocksGame
import com.easypuzzlebox.games.blocks.BlocksState
import com.easypuzzlebox.games.data.Game
import com.easypuzzlebox.games.sudoku.Difficulty
import com.easypuzzlebox.games.sudoku.SudokuGame
import com.easypuzzlebox.games.sudoku.SudokuState
import com.easypuzzlebox.games.tiles.TilesGame
import com.easypuzzlebox.games.tiles.TilesState
import com.easypuzzlebox.games.water.WaterGame
import com.easypuzzlebox.games.water.WaterState
import org.junit.Test
import org.robolectric.annotation.Config

/** Writes pictures of every screen to app/build/screenshots, to look at after a change. */
abstract class ScreenshotTests(private val size: String) : ScreenTestBase() {
    private fun play() {
        var water = WaterGame.newLevel(24)
        for (p in WaterGame.solve(water.tubes)!!.take(9)) water = WaterGame.pour(water, p.from, p.to)!!
        store.setLevel(Game.WATER, 24)
        store.saveRound(Game.WATER, WaterState.serializer(), water)

        val dealt = TilesGame.deal(12)
        var tiles = dealt.state
        for (t in dealt.winningOrder.take(8)) tiles = TilesGame.pick(tiles, t)!!
        store.setLevel(Game.TILES, 12)
        store.saveRound(Game.TILES, TilesState.serializer(), tiles)

        var sudoku = SudokuGame.newPuzzle(Difficulty.EASY, 5)
        val open = (0..80).filter { sudoku.givens[it] == 0 }
        for (c in open.take(9)) sudoku = SudokuGame.enter(sudoku, c, sudoku.solution[c])
        sudoku = SudokuGame.enter(sudoku, open[12], sudoku.solution[open[12]] % 9 + 1)
        for (d in listOf(1, 4, 7, 9)) sudoku = SudokuGame.toggleNote(sudoku, open[14], d)
        store.saveRound(Game.SUDOKU, SudokuState.serializer(), sudoku)

        var blocks = BlocksGame.newGame(4)
        repeat(17) {
            val i = blocks.pieces.indexOfFirst { p -> p != null && BlocksGame.fitsAnywhere(blocks.grid, BlocksGame.shapes[p.shape]) }
            if (i < 0) return@repeat
            blocks = (7 downTo 0).firstNotNullOf { r -> (0..7).firstNotNullOfOrNull { c -> BlocksGame.place(blocks, i, r, c)?.first } }
        }
        store.bestBlocks = 3980
        store.saveRound(Game.BLOCKS, BlocksState.serializer(), blocks)
    }

    @Test fun home() {
        play()
        start()
        shoot("$size/1-home")
        tapText("Block Puzzle")
        waitForTag("score")
        shoot("$size/5-blocks")
    }

    @Test fun water() {
        play()
        start()
        tapText("Water Sort")
        waitForTag("tube0")
        shoot("$size/2-water")
        tapText("Hint")
        rule.waitForIdle()
        shoot("$size/2-water-hint")
    }

    @Test fun sudoku() {
        play()
        start()
        tapText("Sudoku")
        waitForTag("cell40")
        tapTag("cell40")
        shoot("$size/3-sudoku")
    }

    @Test fun tiles() {
        play()
        start()
        tapText("Tile Match")
        waitForText("Hint")
        shoot("$size/4-tiles")
    }

    @Test fun small() {
        ads.rewardReady = false
        start(helpSeen = false)
        tapText("Sudoku")
        shoot("$size/6-help")
        tapText("Got it")
        shoot("$size/7-choose")
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onNodeWithTagOrDescription("Settings")
        shoot("$size/8-settings")
    }

    @Test fun dragging() {
        play()
        start()
        tapText("Block Puzzle")
        waitForTag("score")
        val index = store.loadRound(Game.BLOCKS, BlocksState.serializer())!!.pieces.indexOfFirst { it != null }
        rule.onNodeWithTag("piece$index").performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(if (index == 0) 12f else -12f, -height * 0.14f)) }
        }
        shoot("$size/5-blocks-drag")
    }
}

private fun androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, *>.onNodeWithTagOrDescription(text: String) {
    onNode(androidx.compose.ui.test.hasContentDescription(text)).performTouchInput { down(center); up() }
    waitForIdle()
}

class PhoneScreenshotTest : ScreenshotTests("phone")

@Config(qualifiers = "w360dp-h640dp-xhdpi", fontScale = 1.3f)
class SmallPhoneBigTextScreenshotTest : ScreenshotTests("small-phone-big-text")

@Config(qualifiers = "w800dp-h1280dp-hdpi")
class TabletScreenshotTest : ScreenshotTests("tablet")

/** Pictures for the Google Play page, in the shapes Google accepts and without an ad in view. */
@Config(qualifiers = "w411dp-h731dp-xxhdpi")
class StorePhoneScreenshotTest : ScreenshotTests("store-phone") {
    init {
        ads.rewardReady = false
    }
}

@Config(qualifiers = "w800dp-h1280dp-xhdpi")
class StoreTabletScreenshotTest : ScreenshotTests("store-tablet") {
    init {
        ads.rewardReady = false
    }
}
