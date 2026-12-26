package com.easypuzzlebox.games.water

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringArrayResource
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
import com.easypuzzlebox.games.ui.LocalEffects
import com.easypuzzlebox.games.ui.LocalStore
import com.easypuzzlebox.games.ui.OverlayCard
import com.easypuzzlebox.games.ui.Palette
import com.easypuzzlebox.games.ui.RewardCard
import com.easypuzzlebox.games.ui.RewardOffer
import com.easypuzzlebox.games.ui.rememberRoundEnd
import com.easypuzzlebox.games.ui.rememberSavedRound
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin

/** Told apart by lightness as well as hue, because blues and greens grow alike with age. */
val waterColors = listOf(
    Color(0xFFCF3B3B), Color(0xFF2559C7), Color(0xFFF5CB36), Color(0xFF2F8F46), Color(0xFF7E3FB5),
    Color(0xFFF08A30), Color(0xFF6CCBE6), Color(0xFFF49AC1), Color(0xFF7A4B2E),
)

private class PourAnimation(val pour: Pour, val color: Int)

@Composable
fun WaterScreen(onHome: () -> Unit) {
    val store = LocalStore.current
    val effects = LocalEffects.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val round = rememberSavedRound(Game.WATER, WaterState.serializer()) { WaterGame.newLevel(store.level(Game.WATER)) }
    val state = round.state
    var picked by remember { mutableStateOf<Int?>(null) }
    var suggestion by remember { mutableStateOf<Pour?>(null) }
    var pouring by remember { mutableStateOf<PourAnimation?>(null) }
    var help by remember { mutableStateOf(store.needsHelp(Game.WATER)) }
    var askRestart by remember { mutableStateOf(false) }
    var stuckSeen by remember { mutableStateOf(false) }
    var noWay by remember { mutableStateOf(false) }
    val offer = remember { RewardOffer() }
    val showResult = rememberRoundEnd(state?.solved == true)

    fun change(next: WaterState) {
        suggestion = null
        picked = null
        stuckSeen = false
        round.update(next)
    }

    fun tap(tube: Int) {
        val now = round.state ?: return
        if (now.solved) return
        val from = picked
        when {
            from == null -> if (now.tubes[tube].isNotEmpty() && !WaterGame.isComplete(now.tubes[tube])) {
                picked = tube
                effects.play(Sound.TAP, view)
            }
            from == tube -> picked = null
            else -> {
                val next = WaterGame.pour(now, from, tube)
                if (next == null) {
                    // Probably meant to pick up this tube instead.
                    picked = tube.takeIf { now.tubes[it].isNotEmpty() && !WaterGame.isComplete(now.tubes[it]) }
                    effects.play(if (picked == null) Sound.NO else Sound.TAP, view)
                } else {
                    pouring = PourAnimation(next.history.last(), now.tubes[from].last())
                    change(next)
                    if (next.solved) {
                        store.setLevel(Game.WATER, next.level + 1)
                        round.finish(next)
                    }
                    effects.play(
                        when {
                            next.solved -> Sound.WIN
                            WaterGame.isComplete(next.tubes[tube]) -> Sound.MATCH
                            else -> Sound.POUR
                        },
                        view,
                    )
                }
            }
        }
    }

    fun undo() {
        val now = round.state ?: return
        if (now.history.isEmpty()) return
        val back = WaterGame.undo(now)
        if (back != null) change(back) else offer.ask(view.context.getString(R.string.reward_undo)) {
            round.state?.let { change(it.copy(undos = it.undos + 5)) }
        }
    }

    fun hint() {
        val now = round.state ?: return
        if (now.solved) return
        if (now.hints <= 0) {
            offer.ask(view.context.getString(R.string.reward_hint)) {
                round.state?.let { round.update(it.copy(hints = it.hints + 3)) }
            }
            return
        }
        scope.launch {
            val way = withContext(Dispatchers.Default) { WaterGame.solve(now.tubes) }
            if (round.state !== now) return@launch
            if (way.isNullOrEmpty()) {
                noWay = true
            } else {
                round.update(now.copy(hints = now.hints - 1))
                picked = null
                suggestion = way.first()
            }
        }
    }

    fun addTube() {
        val now = round.state ?: return
        if (now.solved || now.tubes.size >= WaterGame.MAX_COLORS + 4) return
        val more = WaterGame.addTube(now)
        if (more != null) change(more) else offer.ask(view.context.getString(R.string.reward_tube)) {
            round.state?.let { have -> WaterGame.addTube(have.copy(extraTubes = have.extraTubes + 1))?.let(::change) }
        }
    }

    fun restart() {
        val now = round.state ?: return
        // Same level, but help that was used stays used.
        change(WaterGame.newLevel(now.level).copy(undos = now.undos, hints = now.hints, extraTubes = now.extraTubes))
        askRestart = false
    }

    GameFrame(
        title = stringResource(R.string.water_title),
        subtitle = stringResource(R.string.level_n, state?.level ?: store.level(Game.WATER)),
        color = Palette.water,
        onHome = onHome,
        onHelp = { help = true },
        helpers = {
            HelperButton(R.drawable.ic_undo, stringResource(R.string.undo), Palette.water, ::undo, state?.undos ?: 0, enabled = state?.history?.isNotEmpty() == true)
            HelperButton(R.drawable.ic_hint, stringResource(R.string.hint), Palette.water, ::hint, state?.hints ?: 0)
            HelperButton(R.drawable.ic_add, stringResource(R.string.tube_short), Palette.water, ::addTube, state?.extraTubes ?: 0)
            HelperButton(R.drawable.ic_refresh, stringResource(R.string.restart), Palette.water, { askRestart = true }, enabled = state?.history?.isNotEmpty() == true)
        },
        overlay = {
            when {
                help -> HelpCard(
                    listOf(stringResource(R.string.water_help_1), stringResource(R.string.water_help_2), stringResource(R.string.water_help_3)),
                    Palette.water,
                ) {
                    help = false
                    store.helpSeen(Game.WATER)
                }
                state == null -> Unit
                showResult -> OverlayCard(stringResource(R.string.well_done), stringResource(R.string.water_done, state.level), onBack = onHome) {
                    BigButton(stringResource(R.string.next_level), round::clear, color = Palette.water)
                    BigButton(stringResource(R.string.home), onHome, color = Palette.water, filled = false)
                }
                offer.text != null -> RewardCard(offer)
                askRestart -> OverlayCard(stringResource(R.string.restart_title), stringResource(R.string.restart_level_text), onBack = { askRestart = false }) {
                    BigButton(stringResource(R.string.restart), ::restart, color = Palette.water)
                    BigButton(stringResource(R.string.keep_playing), { askRestart = false }, color = Palette.water, filled = false)
                }
                noWay || (!stuckSeen && pouring == null && remember(state.tubes) { WaterGame.isStuck(state.tubes) }) -> {
                    val close = { noWay = false; stuckSeen = true }
                    OverlayCard(
                        stringResource(R.string.water_stuck_title),
                        stringResource(if (noWay) R.string.water_no_way else R.string.water_stuck_text),
                        onBack = close,
                    ) {
                        BigButton(stringResource(R.string.undo), { close(); undo() }, color = Palette.water, icon = R.drawable.ic_undo)
                        BigButton(stringResource(R.string.add_tube), { close(); addTube() }, color = Palette.water, icon = R.drawable.ic_add)
                        BigButton(stringResource(R.string.restart), { close(); restart() }, color = Palette.water, filled = false)
                    }
                }
            }
        },
    ) {
        if (state == null) {
            Text(stringResource(R.string.one_moment), Modifier.align(Alignment.Center), style = MaterialTheme.typography.bodyLarge)
        } else {
            Tubes(state, picked, suggestion, pouring, onPourDone = { if (pouring === it) pouring = null }, onTap = ::tap)
        }
    }
}

@Composable
private fun Tubes(
    state: WaterState,
    picked: Int?,
    suggestion: Pour?,
    pouring: PourAnimation?,
    onPourDone: (PourAnimation) -> Unit,
    onTap: (Int) -> Unit,
) {
    val symbols = LocalStore.current.symbols
    val names = stringArrayResource(R.array.water_colors)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val count = state.tubes.size
        val rows = if (count <= 5) 1 else 2
        val perRow = (count + rows - 1) / rows
        val density = LocalDensity.current
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val lift = with(density) { 24.dp.toPx() }
        val gap = with(density) { 12.dp.toPx() }
        val tubeW = minOf((w - gap * (perRow + 1)) / perRow, with(density) { 76.dp.toPx() })
        val tubeH = minOf(tubeW * 3.7f, h / rows - lift - gap)
        val spare = (h - rows * (tubeH + lift + gap)) / 2
        val homes = List(count) { i ->
            val row = i / perRow
            val inRow = if (row == rows - 1) count - perRow * (rows - 1) else perRow
            val space = minOf((w - inRow * tubeW) / (inRow + 1), tubeW * 0.6f)
            val left = (w - inRow * tubeW - (inRow - 1) * space) / 2
            Offset(left + (i % perRow) * (tubeW + space), spare + lift + row * (tubeH + lift + gap))
        }

        val progress = remember { Animatable(1f) }
        LaunchedEffect(pouring) {
            if (pouring == null) return@LaunchedEffect
            progress.snapTo(0f)
            progress.animateTo(1f, tween(680, easing = LinearEasing))
            onPourDone(pouring)
        }
        val lifts = List(count) { i ->
            animateFloatAsState(if (picked == i) 1f else 0f, tween(140), label = "lift").value
        }

        Canvas(Modifier.fillMaxSize()) {
            val p = if (pouring == null) 1f else progress.value
            val poured = ((p - 0.28f) / 0.44f).coerceIn(0f, 1f)
            for (i in 0 until count) {
                if (pouring?.pour?.from == i) continue
                val arriving = pouring?.pour?.takeIf { it.to == i }?.count ?: 0
                val tube = state.tubes[i]
                drawTube(homes[i] - Offset(0f, lifts[i] * lift * 0.85f), tubeW, tubeH, tube.dropLast(arriving), if (arriving > 0) tube.takeLast(arriving) else emptyList(), poured, symbols)
                if (suggestion?.from == i || suggestion?.to == i) {
                    drawPointer(homes[i] + Offset(tubeW / 2, -lift * 0.15f), tubeW * 0.24f, down = suggestion.to == i)
                }
            }
            if (pouring != null) {
                val (from, to, moved) = pouring.pour
                val travel = if (p < 0.28f) p / 0.28f else if (p > 0.72f) (1 - p) / 0.28f else 1f
                val toRight = homes[to].x >= homes[from].x
                val side = if (toRight) 1f else -1f
                // The lip of the tilted tube hangs over the middle of the tube it pours into.
                val lipTarget = homes[to] + Offset(tubeW / 2, -lift * 0.5f)
                val pivot = Offset(if (toRight) tubeW else 0f, 0f)
                val start = homes[from] + pivot - Offset(0f, lift * 0.85f)
                val lip = start + (lipTarget - start) * travel
                if (p in 0.28f..0.72f) {
                    val surface = homes[to].y + tubeH - (state.tubes[to].size - moved + moved * poured) * unitHeight(tubeW, tubeH) - tubeW * 0.06f
                    drawLine(waterColors[pouring.color], lipTarget, Offset(lipTarget.x, surface), strokeWidth = tubeW * 0.13f)
                }
                withTransform({ rotate(side * 62f * travel, lip) }) {
                    drawTube(lip - pivot, tubeW, tubeH, state.tubes[from], List(moved) { pouring.color }, 1 - poured, symbols)
                }
            }
        }

        // Invisible buttons over the drawing: big touch areas, and TalkBack can read every tube.
        for (i in 0 until count) {
            val colors = state.tubes[i].asReversed().joinToString { names[it] }
            var label = if (colors.isEmpty()) stringResource(R.string.tube_n_empty, i + 1) else stringResource(R.string.tube_n, i + 1, colors)
            if (picked == i) label = stringResource(R.string.tube_picked, label)
            with(density) {
                Box(
                    Modifier
                        .absoluteOffset((homes[i].x - gap / 3).toDp(), (homes[i].y - lift * 0.8f).toDp())
                        .size((tubeW + gap * 2 / 3).toDp(), (tubeH + lift).toDp())
                        .testTag("tube$i")
                        .semantics { contentDescription = label }
                        .clickable(remember { MutableInteractionSource() }, indication = null) { onTap(i) },
                )
            }
        }
    }
}

private fun unitHeight(w: Float, h: Float) = (h - w * 0.42f) / WaterGame.CAPACITY

fun DrawScope.drawTube(at: Offset, w: Float, h: Float, still: Tube, moving: Tube, amount: Float, symbols: Boolean) {
    val round = CornerRadius(w * 0.46f)
    val small = CornerRadius(w * 0.08f)
    fun glass(inset: Float) = Path().apply {
        addRoundRect(RoundRect(Rect(at.x + inset, at.y + inset, at.x + w - inset, at.y + h - inset), small, small, round, round))
    }
    drawPath(glass(0f), Color(0xFFFFFDF8))
    val unit = unitHeight(w, h)
    clipPath(glass(w * 0.06f)) {
        // The rounded bottom hides part of the lowest colour, so that one starts a little lower.
        val floor = at.y + h - w * 0.06f
        var top = floor
        fun layer(color: Int, height: Float, index: Int) {
            val extra = if (index == 0) w * 0.06f else 0f
            top -= height
            drawRect(waterColors[color], Offset(at.x, top), Size(w, height + extra + 1f))
            if (symbols && height > unit * 0.7f) {
                drawSymbol(color, Offset(at.x + w / 2, top + height / 2 - if (index == 0) w * 0.05f else 0f), minOf(w * 0.2f, unit * 0.3f))
            }
        }
        still.forEachIndexed { i, color -> layer(color, unit, i) }
        moving.forEachIndexed { i, color -> layer(color, unit * amount, still.size + i) }
        drawRect(Color.White.copy(alpha = 0.22f), Offset(at.x + w * 0.13f, at.y), Size(w * 0.1f, h * 0.88f))
    }
    val edge = Color(0xFF7D7466)
    drawPath(glass(0f), edge, style = Stroke(w * 0.055f))
    drawRoundRect(edge, Offset(at.x - w * 0.07f, at.y - w * 0.05f), Size(w * 1.14f, w * 0.13f), CornerRadius(w * 0.06f))
}

private fun DrawScope.drawPointer(tip: Offset, size: Float, down: Boolean) {
    val base = if (down) tip.y - size else tip.y - size * 0.1f
    val point = if (down) tip.y else tip.y - size * 1.1f
    val arrow = Path().apply {
        moveTo(tip.x, point)
        lineTo(tip.x - size, base)
        lineTo(tip.x + size, base)
        close()
    }
    drawPath(arrow, Palette.water)
}

/** One shape per colour, for people who find colours hard to tell apart. Off until switched on in Settings. */
fun DrawScope.drawSymbol(color: Int, c: Offset, r: Float) {
    val dark = color in setOf(2, 5, 6, 7)
    val ink = if (dark) Color(0xB3322A20) else Color(0xD9FFFFFF)
    fun polygon(n: Int, inner: Float = 1f, turn: Double = -Math.PI / 2) = Path().apply {
        val steps = if (inner == 1f) n else n * 2
        for (i in 0 until steps) {
            val radius = if (inner != 1f && i % 2 == 1) r * inner else r
            val a = turn + i * 2 * Math.PI / steps
            val x = c.x + radius * cos(a).toFloat()
            val y = c.y + radius * sin(a).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    when (color) {
        0 -> drawCircle(ink, r * 0.85f, c)
        1 -> drawRect(ink, c - Offset(r * 0.78f, r * 0.78f), Size(r * 1.56f, r * 1.56f))
        2 -> drawPath(polygon(3), ink)
        3 -> drawPath(polygon(5, 0.42f), ink)
        4 -> drawPath(polygon(4), ink)
        5 -> {
            drawRect(ink, c - Offset(r * 0.28f, r * 0.9f), Size(r * 0.56f, r * 1.8f))
            drawRect(ink, c - Offset(r * 0.9f, r * 0.28f), Size(r * 0.62f, r * 0.56f))
            drawRect(ink, c + Offset(r * 0.28f, -r * 0.28f), Size(r * 0.62f, r * 0.56f))
        }
        6 -> drawCircle(ink, r * 0.7f, c, style = Stroke(r * 0.36f))
        7 -> drawPath(
            Path().apply {
                moveTo(c.x, c.y + r * 0.9f)
                cubicTo(c.x - r * 1.7f, c.y - r * 0.2f, c.x - r * 0.7f, c.y - r * 1.3f, c.x, c.y - r * 0.35f)
                cubicTo(c.x + r * 0.7f, c.y - r * 1.3f, c.x + r * 1.7f, c.y - r * 0.2f, c.x, c.y + r * 0.9f)
            },
            ink,
        )
        else -> repeat(2) { i ->
            drawRect(ink, c + Offset(-r * 0.9f, if (i == 0) -r * 0.65f else r * 0.15f), Size(r * 1.8f, r * 0.5f))
        }
    }
}
