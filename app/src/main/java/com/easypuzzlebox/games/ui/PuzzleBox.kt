package com.easypuzzlebox.games.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.easypuzzlebox.games.R
import com.easypuzzlebox.games.blocks.BlocksScreen
import com.easypuzzlebox.games.data.Game
import com.easypuzzlebox.games.sudoku.SudokuScreen
import com.easypuzzlebox.games.tiles.TilesScreen
import com.easypuzzlebox.games.water.WaterScreen

private enum class Screen { HOME, WATER, SUDOKU, TILES, BLOCKS, SETTINGS }

@Composable
fun PuzzleBox() {
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    val home = { screen = Screen.HOME }
    BackHandler(enabled = screen != Screen.HOME, onBack = home)
    Column(Modifier.fillMaxSize().background(Palette.paper).safeDrawingPadding()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (screen) {
                Screen.HOME -> HomeScreen(onPlay = { screen = Screen.valueOf(it.name) }, onSettings = { screen = Screen.SETTINGS })
                Screen.WATER -> WaterScreen(home)
                Screen.SUDOKU -> SudokuScreen(home)
                Screen.TILES -> TilesScreen(home)
                Screen.BLOCKS -> BlocksScreen(home)
                Screen.SETTINGS -> SettingsScreen(home)
            }
        }
        // One banner for the whole app, clearly apart from the buttons above it. The space is always
        // reserved: a banner that pushes the buttons away as it loads causes accidental taps.
        HorizontalDivider(thickness = 2.dp, color = Palette.line)
        val bannerHeight = if (LocalConfiguration.current.screenWidthDp >= 600) 92.dp else 66.dp
        Box(Modifier.fillMaxWidth().heightIn(min = bannerHeight).background(Palette.card), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.no_hurry), style = MaterialTheme.typography.bodyMedium, color = Palette.softInk)
            LocalAds.current.Banner(Modifier)
        }
    }
}
