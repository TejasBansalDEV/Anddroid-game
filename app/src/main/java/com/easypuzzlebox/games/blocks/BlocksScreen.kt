package com.easypuzzlebox.games.blocks

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.easypuzzlebox.games.R
import com.easypuzzlebox.games.data.Game
import com.easypuzzlebox.games.data.Sound
import com.easypuzzlebox.games.ui.BigButton
import com.easypuzzlebox.games.ui.GameFrame
import com.easypuzzlebox.games.ui.HelpCard
import com.easypuzzlebox.games.ui.HelperButton
import com.easypuzzlebox.games.ui.LocalAds
import com.easypuzzlebox.games.ui.LocalEffects
import com.easypuzzlebox.games.ui.LocalStore
import com.easypuzzlebox.games.ui.OverlayCard
import com.easypuzzlebox.games.ui.Palette
import com.easypuzzlebox.games.ui.RewardCard
import com.easypuzzlebox.games.ui.RewardOffer
import com.easypuzzlebox.games.ui.WatchButton
import com.easypuzzlebox.games.ui.rememberRoundEnd
import com.easypuzzlebox.games.ui.rememberSavedRound
import kotlinx.coroutines.delay
import java.text.NumberFormat
import kotlin.math.roundToInt

val blockColors = listOf(
    Color.Transparent, Color(0xFFC4572A), Color(0xFF2F6DB3), Color(0xFF3E8A4E),
    Color(0xFFE0A526), Color(0xFF7D4FA8), Color(0xFF1F8A8A),
)

private class Cleared(val cells: Set<Int>, val colors: List<Int>)
private data class Drag(val index: Int, val finger: Offset)

@Composable
fun BlocksScreen(onHome: () -> Unit) {
    val store = LocalStore.current
    val ads = LocalAds.current
    val effects = LocalEffects.current
    val view = LocalView.current
    val number = remember { NumberFormat.getIntegerInstance() }

    val round = rememberSavedRound(Game.BLOCKS, BlocksState.serializer()) { BlocksGame.newGame(System.nanoTime()) }
    val state = round.state
    var picked by remember { mutableStateOf<Int?>(null) }
    var cleared by remember { mutableStateOf<Cleared?>(null) }
    var help by remember { mutableStateOf(store.needsHelp(Game.BLOCKS)) }
    var askRestart by remember { mutableStateOf(false) }
    var oldBest by remember { mutableStateOf(store.bestBlocks) }
    var ended by remember { mutableStateOf(false) }
    var showOver by remember { mutableStateOf(false) }
    val offer = remember { RewardOffer() }
    val showResult = rememberRoundEnd(ended, pauseMs = 200)

    fun end() {
        val now = round.state ?: return
        oldBest = store.bestBlocks
        if (now.score > oldBest) {
            store.bestBlocks = now.score
            effects.play(Sound.WIN)
        }
        round.finish(now)
        ended = true
    }

    LaunchedEffect(state?.over) {
        showOver = false
        val now = state?.takeIf { it.over && !ended } ?: return@LaunchedEffect
        delay(900)
        // Nothing left to offer: go straight to the result.
        if (canUndo(now) || now.rescues > 0 && ads.rewardReady) showOver = true else end()
    }

    fun place(index: Int, row: Int, col: Int): Boolean {
        val now = round.state ?: return false
        val (next, cells) = BlocksGame.place(now, index, row, col) ?: return false
        picked = null
        if (cells.isNotEmpty()) {
            val piece = now.pieces[index]!!
            val colors = now.grid.toMutableList()
            BlocksGame.shapes[piece.shape].cells.forEach { (r, c) -> colors[(row + r) * BlocksGame.SIZE + col + c] = piece.color }
            cleared = Cleared(cells, colors)
        }
        effects.play(if (cells.isNotEmpty()) Sound.CLEAR else Sound.TAP, view)
        round.update(next)
        return true
    }

    fun undo() {
        val now = round.state ?: return
        if (now.before == null) return
        picked = null
        val back = BlocksGame.undo(now)
        if (back != null) round.update(back) else offer.ask(view.context.getString(R.string.reward_undo)) {
            round.state?.let { round.update(it.copy(undos = it.undos + 5)) }
        }
    }

    fun swap() {
        val now = round.state ?: return
        if (now.over) return
        picked = null
        val fresh = BlocksGame.swap(now)
        if (fresh != null) round.update(fresh) else offer.ask(view.context.getString(R.string.reward_pieces)) {
            round.state?.let { have -> BlocksGame.swap(have.copy(swaps = have.swaps + 1))?.let(round::update) }
        }
    }

    fun newGame() {
        askRestart = false
        ended = false
        picked = null
        round.clear()
    }

    GameFrame(
        title = stringResource(R.string.blocks_title),
        subtitle = stringResource(R.string.best_n, number.format(maxOf(store.bestBlocks, state?.score ?: 0))),
        color = Palette.blocks,
        onHome = onHome,
        onHelp = { help = true },
        helpers = {
            HelperButton(R.drawable.ic_undo, stringResource(R.string.undo), Palette.blocks, ::undo, state?.undos ?: 0, enabled = state?.before != null)
            HelperButton(R.drawable.ic_shuffle, stringResource(R.string.swap_short), Palette.blocks, ::swap, state?.swaps ?: 0)
            HelperButton(R.drawable.ic_refresh, stringResource(R.string.restart), Palette.blocks, { askRestart = true })
        },
        overlay = {
            when {
                help -> HelpCard(
                    listOf(stringResource(R.string.blocks_help_1), stringResource(R.string.blocks_help_2), stringResource(R.string.blocks_help_3)),
                    Palette.blocks,
                ) {
                    help = false
                    store.helpSeen(Game.BLOCKS)
                }
                state == null -> Unit
                showResult -> OverlayCard(
                    stringResource(R.string.blocks_done, number.format(state.score)),
                    if (state.score > oldBest) stringResource(R.string.blocks_new_best) else stringResource(R.string.blocks_best, number.format(oldBest)),
                    onBack = onHome,
                ) {
                    BigButton(stringResource(R.string.play_again), ::newGame, color = Palette.blocks)
                    BigButton(stringResource(R.string.home), onHome, color = Palette.blocks, filled = false)
                }
                ended -> Unit
                offer.text != null -> RewardCard(offer)
                state.over && showOver -> {
                    val canRescue = state.rescues > 0 && ads.rewardReady
                    OverlayCard(
                        stringResource(R.string.blocks_over_title),
                        if (canRescue) stringResource(R.string.blocks_over_text) else null,
                        onBack = ::end,
                    ) {
                        if (canRescue) {
                            WatchButton(
                                stringResource(R.string.watch_to_continue),
                                onEarned = { round.state?.let { round.update(BlocksGame.rescue(it)) } },
                                onSkipped = {},
                                onUnavailable = {},
                            )
                        }
                        if (canUndo(state)) BigButton(stringResource(R.string.undo), ::undo, color = Palette.blocks, icon = R.drawable.ic_undo, filled = !canRescue)
                        BigButton(stringResource(R.string.finish), ::end, color = Palette.blocks, filled = false)
                    }
                }
                askRestart -> OverlayCard(stringResource(R.string.restart_title), stringResource(R.string.restart_blocks_text), onBack = { askRestart = false }) {
                    BigButton(stringResource(R.string.new_game), {
                        store.bestBlocks = maxOf(store.bestBlocks, state.score)
                        newGame()
                    }, color = Palette.blocks)
                    BigButton(stringResource(R.string.keep_playing), { askRestart = false }, color = Palette.blocks, filled = false)
                }
            }
        },
    ) {
        if (state == null) {
            Text(stringResource(R.string.one_moment), Modifier.align(Alignment.Center), style = MaterialTheme.typography.bodyLarge)
        } else {
            Board(
                state, number.format(state.score), picked, cleared,
                onPick = {
                    picked = if (picked == it) null else it
                    effects.play(Sound.TAP, view)
                },
                onPlace = ::place,
                onTapCell = { row, col ->
                    val index = picked
                    val piece = index?.let { state.pieces[it] }
                    val spot = piece?.let { BlocksGame.nearestFit(state.grid, BlocksGame.shapes[it.shape], row, col) }
                    if (index == null || spot == null || !place(index, spot.first, spot.second)) effects.play(Sound.NO, view)
                },
                onMissed = { effects.play(Sound.NO) },
            )
        }
    }
}

private fun canUndo(state: BlocksState) = state.undos > 0 && state.before != null

@Composable
private fun Board(
    state: BlocksState,
    score: String,
    picked: Int?,
    cleared: Cleared?,
    onPick: (Int) -> Unit,
    onPlace: (Int, Int, Int) -> Boolean,
    onTapCell: (Int, Int) -> Unit,
    onMissed: () -> Unit,
) {
    var drag by remember { mutableStateOf<Drag?>(null) }
    val fade = remember { Animatable(0f) }
    LaunchedEffect(cleared) {
        if (cleared == null) return@LaunchedEffect
        fade.snapTo(1f)
        fade.animateTo(0f, tween(420))
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val scoreH = with(density) { 46.dp.toPx() }
        val gap = with(density) { 12.dp.toPx() }
        val trayWanted = minOf(w * 0.33f, h * 0.27f)
        val side = minOf(w, h - scoreH - gap - trayWanted)
        val cell = side / BlocksGame.SIZE
        val slotW = w / 3
        val trayH = minOf(slotW * 1.05f, h - scoreH - side - gap)
        val spare = (h - scoreH - side - gap - trayH) / 2
        val boardAt = Offset((w - side) / 2, scoreH + spare)
        val trayY = boardAt.y + side + gap + spare / 2
        // Every slot uses the same small scale, so a big piece also looks big in the tray.
        val small = minOf(slotW, trayH) / 5.4f
        val above = with(density) { 64.dp.toPx() }

        /** Top left corner of a dragged piece. It floats above the finger so the hand does not hide it. */
        fun floating(drag: Drag, shape: Shape) =
            Offset(drag.finger.x - shape.cols * cell / 2, drag.finger.y - above - shape.rows * cell)

        fun aim(drag: Drag, shape: Shape): Pair<Int, Int>? {
            val at = floating(drag, shape)
            val row = ((at.y - boardAt.y) / cell).roundToInt()
            val col = ((at.x - boardAt.x) / cell).roundToInt()
            return (row to col).takeIf { BlocksGame.fits(state.grid, shape, row, col) }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.score) + "  ", style = MaterialTheme.typography.titleMedium, color = Palette.softInk)
            Text(score, Modifier.testTag("score"), style = MaterialTheme.typography.headlineLarge, color = Palette.blocks)
        }

        Canvas(Modifier.fillMaxSize()) {
            drawBoard(boardAt, cell, state.grid)
            if (cleared != null && fade.value > 0f) {
                for (i in cleared.cells) {
                    val at = boardAt + Offset(i % BlocksGame.SIZE * cell, i / BlocksGame.SIZE * cell)
                    val shrink = cell * (1 - fade.value) / 2
                    if (state.grid[i] == 0) drawBlock(at + Offset(shrink, shrink), cell - 2 * shrink, blockColors[cleared.colors[i]], fade.value)
                }
            }
            val now = drag
            val held = now?.let { state.pieces[it.index] }
            if (now != null && held != null) {
                val shape = BlocksGame.shapes[held.shape]
                aim(now, shape)?.let { (row, col) ->
                    for ((r, c) in shape.cells) drawBlock(boardAt + Offset((col + c) * cell, (row + r) * cell), cell, blockColors[held.color], 0.42f)
                }
            }
        }

        with(density) {
            if (picked != null) {
                // After tapping a piece, every square of the board becomes a button.
                for (i in 0 until BlocksGame.SIZE * BlocksGame.SIZE) {
                    val row = i / BlocksGame.SIZE
                    val col = i % BlocksGame.SIZE
                    val label = stringResource(R.string.board_square, row + 1, col + 1)
                    Box(
                        Modifier
                            .absoluteOffset((boardAt.x + col * cell).toDp(), (boardAt.y + row * cell).toDp())
                            .size(cell.toDp())
                            .testTag("square$i")
                            .semantics { contentDescription = label }
                            .clickable(remember { MutableInteractionSource() }, indication = null) { onTapCell(row, col) },
                    )
                }
            }
            state.pieces.forEachIndexed { index, piece ->
                val slotAt = Offset(index * slotW, trayY)
                if (piece != null) {
                    val shape = BlocksGame.shapes[piece.shape]
                    val usable = remember(state.grid, piece) { BlocksGame.fitsAnywhere(state.grid, shape) }
                    val drop by rememberUpdatedState { d: Drag ->
                        val spot = aim(d, shape)
                        if (spot == null || !onPlace(d.index, spot.first, spot.second)) onMissed()
                    }
                    val origin by rememberUpdatedState(slotAt)
                    val label = if (picked == index) stringResource(R.string.piece_picked, index + 1) else stringResource(R.string.piece_n, index + 1, shape.cells.size)
                    Canvas(
                        Modifier
                            .absoluteOffset(slotAt.x.toDp(), slotAt.y.toDp())
                            .size(slotW.toDp(), trayH.toDp())
                            .then(
                                if (picked == index) {
                                    Modifier.background(Color(0xFFFFE9A8), RoundedCornerShape(16.dp)).border(3.dp, Palette.blocks, RoundedCornerShape(16.dp))
                                } else {
                                    Modifier
                                },
                            )
                            .testTag("piece$index")
                            .semantics { contentDescription = label }
                            .pointerInput(index) {
                                detectDragGestures(
                                    onDragStart = { drag = Drag(index, origin + it) },
                                    onDragCancel = { drag = null },
                                    onDragEnd = {
                                        drag?.let { drop(it) }
                                        drag = null
                                    },
                                ) { change, _ ->
                                    change.consume()
                                    drag = Drag(index, origin + change.position)
                                }
                            }
                            .clickable(remember { MutableInteractionSource() }, indication = null) { onPick(index) },
                    ) {
                        if (drag?.index != index) {
                            val at = Offset((size.width - shape.cols * small) / 2, (size.height - shape.rows * small) / 2)
                            for ((r, c) in shape.cells) drawBlock(at + Offset(c * small, r * small), small, blockColors[piece.color], if (usable) 1f else 0.35f)
                        }
                    }
                }
            }
        }

        // Last, so the piece in hand is above everything.
        Canvas(Modifier.fillMaxSize()) {
            val now = drag ?: return@Canvas
            val held = state.pieces[now.index] ?: return@Canvas
            val shape = BlocksGame.shapes[held.shape]
            val at = floating(now, shape)
            for ((r, c) in shape.cells) drawBlock(at + Offset(c * cell, r * cell), cell, blockColors[held.color])
        }
    }
}

fun DrawScope.drawBoard(at: Offset, cell: Float, grid: List<Int>) {
    val n = BlocksGame.SIZE
    val rim = cell * 0.09f
    drawRoundRect(Color(0xFFB08C5B), at - Offset(rim, rim), Size(n * cell + 2 * rim, n * cell + 2 * rim), CornerRadius(cell * 0.24f))
    for (i in 0 until n * n) {
        val corner = at + Offset(i % n * cell, i / n * cell)
        if (grid[i] == 0) {
            drawRoundRect(Color(0xFFF3E6CC), corner + Offset(cell * 0.03f, cell * 0.03f), Size(cell * 0.94f, cell * 0.94f), CornerRadius(cell * 0.12f))
        } else {
            drawBlock(corner, cell, blockColors[grid[i]])
        }
    }
}

fun DrawScope.drawBlock(at: Offset, cell: Float, color: Color, alpha: Float = 1f) {
    val pad = cell * 0.03f
    val side = Size(cell - 2 * pad, cell - 2 * pad)
    val corner = CornerRadius(cell * 0.14f)
    drawRoundRect(color.copy(alpha = alpha), at + Offset(pad, pad), side, corner)
    drawRoundRect(Color.White.copy(alpha = 0.28f * alpha), at + Offset(cell * 0.16f, cell * 0.13f), Size(cell * 0.68f, cell * 0.16f), CornerRadius(cell * 0.08f))
    drawRoundRect(Color.Black.copy(alpha = 0.25f * alpha), at + Offset(pad, pad), side, corner, style = Stroke(cell * 0.05f))
}
