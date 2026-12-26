package com.easypuzzlebox.games.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.easypuzzlebox.games.R
import com.easypuzzlebox.games.blocks.blockColors
import com.easypuzzlebox.games.blocks.drawBlock
import com.easypuzzlebox.games.data.Game
import com.easypuzzlebox.games.tiles.drawTile
import com.easypuzzlebox.games.water.drawTube
import java.text.NumberFormat

@Composable
fun HomeScreen(onPlay: (Game) -> Unit, onSettings: () -> Unit) {
    val store = LocalStore.current
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val cardHeight = ((maxHeight - 150.dp) / 2).coerceIn(190.dp, 420.dp)
        Column(
            Modifier.widthIn(max = 720.dp).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.app_name), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge, color = Palette.brand)
                    Text(stringResource(R.string.home_greeting), style = MaterialTheme.typography.bodyLarge, color = Palette.softInk)
                }
                RoundIcon(R.drawable.ic_settings, stringResource(R.string.settings), onSettings)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                GameCard(Game.WATER, cardHeight, Modifier.weight(1f), onPlay)
                GameCard(Game.SUDOKU, cardHeight, Modifier.weight(1f), onPlay)
            }
            Row(Modifier.padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                GameCard(Game.TILES, cardHeight, Modifier.weight(1f), onPlay)
                GameCard(Game.BLOCKS, cardHeight, Modifier.weight(1f), onPlay)
            }
        }
    }
}

@Composable
private fun GameCard(game: Game, height: Dp, modifier: Modifier, onPlay: (Game) -> Unit) {
    val store = LocalStore.current
    val (title, color, tint) = when (game) {
        Game.WATER -> Triple(R.string.water_title, Palette.water, Color(0xFFDCEAF7))
        Game.SUDOKU -> Triple(R.string.sudoku_title, Palette.sudoku, Color(0xFFEBE2F5))
        Game.TILES -> Triple(R.string.tiles_title, Palette.tiles, Color(0xFFDDEEDD))
        Game.BLOCKS -> Triple(R.string.blocks_title, Palette.blocks, Color(0xFFFBE3CF))
    }
    val status = when (game) {
        Game.WATER, Game.TILES -> stringResource(R.string.level_n, store.level(game))
        Game.SUDOKU -> if (store.hasRound(game)) stringResource(R.string.continue_game) else stringResource(R.string.new_game)
        Game.BLOCKS -> when {
            store.bestBlocks > 0 -> stringResource(R.string.best_n, NumberFormat.getIntegerInstance().format(store.bestBlocks))
            store.hasRound(game) -> stringResource(R.string.continue_game)
            else -> stringResource(R.string.new_game)
        }
    }
    val shape = RoundedCornerShape(22.dp)
    val measurer = rememberTextMeasurer()
    Column(
        modifier
            .heightIn(min = height)
            .clip(shape)
            .background(Palette.card)
            .border(3.dp, color, shape)
            .clickable(role = Role.Button) { onPlay(game) },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(Modifier.fillMaxWidth().height(height - 84.dp).background(tint)) { drawCover(game, measurer) }
        Box(Modifier.fillMaxWidth().background(color).padding(vertical = 6.dp, horizontal = 6.dp), contentAlignment = Alignment.Center) {
            Text(
                stringResource(title), style = MaterialTheme.typography.titleLarge, color = Color.White, textAlign = TextAlign.Center,
                maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 22.sp),
            )
        }
        Text(status, Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.titleMedium, color = Palette.ink)
    }
}

/** Small scenes made with the same drawing code as the games themselves. */
private fun DrawScope.drawCover(game: Game, measurer: TextMeasurer) {
    val unit = minOf(size.width * 0.86f, size.height)
    when (game) {
        Game.WATER -> {
            val h = unit * 0.84f
            val w = h / 3.6f
            val tubes = listOf(listOf(1, 1, 2, 0), listOf(3, 5, 3), listOf(0, 2, 2, 1))
            val gap = w * 0.5f
            val left = (size.width - 3 * w - 2 * gap) / 2
            tubes.forEachIndexed { i, tube ->
                drawTube(Offset(left + i * (w + gap), (size.height - h) / 2), w, h, tube, emptyList(), 1f, symbols = false)
            }
        }
        Game.SUDOKU -> {
            val side = unit * 0.8f
            val cell = side / 3
            val at = Offset((size.width - side) / 2, (size.height - side) / 2)
            drawRoundRect(Palette.card, at, Size(side, side), CornerRadius(cell * 0.12f))
            drawRect(Color(0xFFFFDE85), at + Offset(cell, cell), Size(cell, cell))
            for ((i, digit) in listOf(0 to "5", 2 to "8", 4 to "3", 5 to "1", 6 to "7", 7 to "9")) {
                val text = measurer.measure(digit, TextStyle(fontFamily = Hyperlegible, fontWeight = FontWeight.Bold, fontSize = (cell * 0.66f).toSp()))
                drawText(
                    text, if (i == 4) Palette.water else Palette.ink,
                    at + Offset(i % 3 * cell + (cell - text.size.width) / 2, i / 3 * cell + (cell - text.size.height) / 2),
                )
            }
            for (i in 1..2) {
                drawLine(Color(0xFFA79BB5), at + Offset(i * cell, 0f), at + Offset(i * cell, side), cell * 0.04f)
                drawLine(Color(0xFFA79BB5), at + Offset(0f, i * cell), at + Offset(side, i * cell), cell * 0.04f)
            }
            drawRoundRect(Palette.sudoku, at, Size(side, side), CornerRadius(cell * 0.12f), style = Stroke(cell * 0.08f))
        }
        Game.TILES -> {
            val w = unit * 0.42f
            val center = Offset(size.width / 2, size.height / 2)
            fun tile(picture: Int, x: Float, y: Float) = withTransform({
                translate(center.x + x * w - w / 2, center.y + y * w - w * 0.56f)
            }) {
                drawContextTile(picture, w)
            }
            tile(6, -0.72f, -0.26f)
            tile(2, 0.72f, -0.26f)
            tile(0, 0f, 0.3f)
        }
        Game.BLOCKS -> {
            val cell = unit * 0.2f
            val at = Offset(size.width / 2 - 2 * cell, size.height / 2 - 2 * cell)
            val cover = listOf("1..2", "11.2", "3322", "3344")
            cover.forEachIndexed { r, line ->
                line.forEachIndexed { c, ch ->
                    val corner = at + Offset(c * cell, r * cell)
                    if (ch == '.') {
                        drawRoundRect(Color(0xFFF3D3B8), corner + Offset(cell * 0.04f, cell * 0.04f), Size(cell * 0.92f, cell * 0.92f), CornerRadius(cell * 0.12f))
                    } else {
                        drawBlock(corner, cell, blockColors[ch.digitToInt()])
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawContextTile(picture: Int, w: Float) {
    val full = drawContext.size
    drawContext.size = Size(w, w * 1.12f)
    drawTile(picture, free = true)
    drawContext.size = full
}
