package com.easypuzzlebox.games.tiles

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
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
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun TilesScreen(onHome: () -> Unit) {
    val store = LocalStore.current
    val effects = LocalEffects.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val round = rememberSavedRound(Game.TILES, TilesState.serializer()) { TilesGame.newLevel(store.level(Game.TILES)) }
    val state = round.state
    var suggestion by remember { mutableStateOf<Int?>(null) }
    var help by remember { mutableStateOf(store.needsHelp(Game.TILES)) }
    var askRestart by remember { mutableStateOf(false) }
    /** Finished sets on their way out, with the tray slot they leave from. */
    val leaving = remember { mutableStateMapOf<Int, Int>() }
    val offer = remember { RewardOffer() }
    val showResult = rememberRoundEnd(state?.solved == true)
    var showLost by remember { mutableStateOf(false) }
    LaunchedEffect(state?.lost) {
        showLost = false
        if (state?.lost == true) {
            delay(600)
            showLost = true
        }
    }

    fun change(next: TilesState) {
        suggestion = null
        round.update(next)
    }

    fun tap(tile: Int) {
        val now = round.state ?: return
        val next = TilesGame.pick(now, tile)
        if (next == null) {
            if (!now.lost && !now.solved) effects.play(Sound.NO, view)
            return
        }
        change(next)
        if (next.tray.size < now.tray.size) {
            val picture = now.pictures[tile]
            val first = now.tray.indexOfFirst { now.pictures[it] == picture }
            val set = now.tray.filter { now.pictures[it] == picture } + tile
            set.forEachIndexed { i, id -> leaving[id] = first + i }
            scope.launch {
                delay(480)
                set.forEach { leaving.remove(it) }
            }
        }
        if (next.solved) {
            store.setLevel(Game.TILES, next.level + 1)
            round.finish(next)
        }
        effects.play(
            when {
                next.solved -> Sound.WIN
                next.lost -> Sound.NO
                next.tray.size < now.tray.size -> Sound.MATCH
                else -> Sound.TAP
            },
            view,
        )
    }

    fun undo() {
        val now = round.state ?: return
        if (now.history.isEmpty() || now.lost) return
        val back = TilesGame.undo(now)
        if (back != null) {
            leaving.clear()
            change(back)
        } else {
            offer.ask(view.context.getString(R.string.reward_undo)) { round.state?.let { change(it.copy(undos = it.undos + 5)) } }
        }
    }

    fun hint() {
        val now = round.state ?: return
        if (now.solved || now.lost) return
        if (now.hints > 0) {
            change(now.copy(hints = now.hints - 1))
            suggestion = TilesGame.suggest(now)
        } else {
            offer.ask(view.context.getString(R.string.reward_hint)) { round.state?.let { change(it.copy(hints = it.hints + 3)) } }
        }
    }

    fun shuffle() {
        val now = round.state ?: return
        if (now.solved || now.lost) return
        val mixed = TilesGame.shuffle(now)
        if (mixed != null) {
            change(mixed)
            effects.play(Sound.POUR, view)
        } else {
            offer.ask(view.context.getString(R.string.reward_shuffle)) {
                round.state?.let { have -> TilesGame.shuffle(have.copy(shuffles = have.shuffles + 1))?.let(::change) }
            }
        }
    }

    fun restart() {
        val now = round.state ?: return
        askRestart = false
        leaving.clear()
        change(TilesGame.newLevel(now.level).copy(undos = now.undos, hints = now.hints, shuffles = now.shuffles))
    }

    GameFrame(
        title = stringResource(R.string.tiles_title),
        subtitle = stringResource(R.string.level_n, state?.level ?: store.level(Game.TILES)),
        color = Palette.tiles,
        onHome = onHome,
        onHelp = { help = true },
        helpers = {
            HelperButton(R.drawable.ic_undo, stringResource(R.string.undo), Palette.tiles, ::undo, state?.undos ?: 0, enabled = state?.history?.isNotEmpty() == true)
            HelperButton(R.drawable.ic_hint, stringResource(R.string.hint), Palette.tiles, ::hint, state?.hints ?: 0)
            HelperButton(R.drawable.ic_shuffle, stringResource(R.string.shuffle), Palette.tiles, ::shuffle, state?.shuffles ?: 0)
            HelperButton(R.drawable.ic_refresh, stringResource(R.string.restart), Palette.tiles, { askRestart = true })
        },
        overlay = {
            when {
                help -> HelpCard(
                    listOf(stringResource(R.string.tiles_help_1), stringResource(R.string.tiles_help_2), stringResource(R.string.tiles_help_3)),
                    Palette.tiles,
                ) {
                    help = false
                    store.helpSeen(Game.TILES)
                }
                state == null -> Unit
                showResult -> OverlayCard(stringResource(R.string.well_done), stringResource(R.string.tiles_done, state.level), onBack = onHome) {
                    BigButton(stringResource(R.string.next_level), round::clear, color = Palette.tiles)
                    BigButton(stringResource(R.string.home), onHome, color = Palette.tiles, filled = false)
                }
                offer.text != null -> RewardCard(offer)
                state.lost && showLost -> OverlayCard(
                    stringResource(R.string.tiles_lost_title),
                    stringResource(if (LocalAds.current.rewardReady) R.string.tiles_lost_text else R.string.restart_level_text),
                    onBack = onHome,
                ) {
                    if (LocalAds.current.rewardReady) {
                        WatchButton(
                            stringResource(R.string.watch_to_continue),
                            onEarned = { round.state?.let { change(TilesGame.rescue(it)) } },
                            onSkipped = {},
                            onUnavailable = {},
                        )
                    }
                    BigButton(stringResource(R.string.try_again), ::restart, color = Palette.tiles, filled = !LocalAds.current.rewardReady)
                }
                askRestart -> OverlayCard(stringResource(R.string.restart_title), stringResource(R.string.restart_level_text), onBack = { askRestart = false }) {
                    BigButton(stringResource(R.string.restart), ::restart, color = Palette.tiles)
                    BigButton(stringResource(R.string.keep_playing), { askRestart = false }, color = Palette.tiles, filled = false)
                }
            }
        },
    ) {
        if (state == null) {
            Text(stringResource(R.string.one_moment), Modifier.align(Alignment.Center), style = MaterialTheme.typography.bodyLarge)
        } else {
            Board(state, suggestion, leaving, ::tap)
        }
    }
}

@Composable
private fun Board(state: TilesState, suggestion: Int?, leaving: Map<Int, Int>, onTap: (Int) -> Unit) {
    val names = stringArrayResource(R.array.tile_pictures)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val slot = minOf(w / (TilesGame.TRAY + 0.4f), with(density) { 64.dp.toPx() })
        val trayH = slot * 1.3f

        // Zoom in on the part of the board this level uses: fewer tiles means bigger tiles.
        val left = state.spots.minOf { it.x }
        val right = state.spots.maxOf { it.x } + 2
        val top = state.spots.minOf { it.y }
        val bottom = state.spots.maxOf { it.y } + 2
        val columns = (right - left) / 2f
        val rows = (bottom - top) / 2f
        val space = h - trayH - with(density) { 12.dp.toPx() }
        // Tiles are a little taller than wide, like real ones.
        val tile = minOf(w / columns, space / rows / 1.12f, with(density) { 88.dp.toPx() })
        val tileH = tile * 1.12f
        val originX = (w - tile * columns) / 2
        val originY = (space - tileH * rows) / 2
        val trayX = (w - slot * TilesGame.TRAY) / 2
        val trayY = h - trayH

        with(density) {
            Box(
                Modifier
                    .absoluteOffset((trayX - slot * 0.12f).toDp(), trayY.toDp())
                    .size((slot * (TilesGame.TRAY + 0.24f)).toDp(), trayH.toDp())
                    .background(Color(0xFFE7DAC0), RoundedCornerShape(14.dp))
                    .border(3.dp, if (state.tray.size >= TilesGame.TRAY - 1) Palette.wrong else Color(0xFFA98F66), RoundedCornerShape(14.dp)),
            )
        }

        val visible = state.board + state.tray + leaving.keys
        for (id in state.spots.indices) if (id in visible) key(state.level, id) {
            val spot = state.spots[id]
            val inTray = leaving[id] ?: state.tray.indexOf(id).takeIf { it >= 0 }
            val target = if (inTray == null) {
                Offset(originX + (spot.x - left) / 2f * tile, originY + (spot.y - top) / 2f * tileH)
            } else {
                Offset(trayX + inTray * slot + (slot - slot * 0.92f) / 2, trayY + (trayH - slot * 0.92f * 1.12f) / 2)
            }
            val at by animateIntOffsetAsState(IntOffset(target.x.roundToInt(), target.y.roundToInt()), tween(220), label = "move")
            val scale by animateFloatAsState(if (inTray == null) 1f else slot * 0.92f / tile, tween(220), label = "size")
            val gone by animateFloatAsState(if (id in leaving) 0f else 1f, tween(200, delayMillis = if (id in leaving) 260 else 0), label = "gone")
            val free = inTray != null || TilesGame.isFree(state.spots, state.board, id)
            val picture = state.pictures[id]
            val name = names[picture]
            val label = when {
                inTray != null -> stringResource(R.string.tray_tile, name)
                free -> name
                else -> stringResource(R.string.tile_covered, name)
            }
            with(density) {
                Canvas(
                    Modifier
                        .zIndex(if (inTray != null) 50f + (if (id in leaving) 1 else 0) else spot.layer.toFloat())
                        .absoluteOffset { at }
                        .size(tile.toDp(), tileH.toDp())
                        .graphicsLayer {
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                            scaleX = scale
                            scaleY = scale
                            alpha = gone
                        }
                        .testTag("tile$id")
                        .semantics { contentDescription = label }
                        .clickable(remember { MutableInteractionSource() }, indication = null, enabled = inTray == null) { onTap(id) },
                ) { drawTile(picture, free, suggested = suggestion == id) }
            }
        }
    }
}

fun DrawScope.drawTile(picture: Int, free: Boolean, suggested: Boolean = false) {
    val w = size.width
    val h = size.height
    val pad = w * 0.025f
    val corner = CornerRadius(w * 0.13f)
    val thick = h * 0.085f
    // Side of the tile, then its face a little higher: looks like a solid piece you can pick up.
    drawRoundRect(if (free) Color(0xFFB9975F) else Color(0xFF7C6A4E), Offset(pad, pad + thick), Size(w - 2 * pad, h - 2 * pad - thick), corner)
    val face = Size(w - 2 * pad, h - 2 * pad - thick)
    drawRoundRect(if (suggested) Color(0xFFFFE9A8) else Color(0xFFFFFCF3), Offset(pad, pad), face, corner)
    val art = minOf(face.width, face.height) * 0.76f
    drawPicture(picture, Offset(pad + (face.width - art) / 2, pad + (face.height - art) / 2), art)
    if (!free) drawRoundRect(Color(0x8A4A4034), Offset(pad, pad), face, corner)
    drawRoundRect(
        if (suggested) Palette.brand else Color(0xFF9B8157), Offset(pad, pad), face, corner,
        style = Stroke(if (suggested) w * 0.07f else w * 0.025f),
    )
}
