package com.easypuzzlebox.games.sudoku

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.easypuzzlebox.games.R
import com.easypuzzlebox.games.data.Game
import com.easypuzzlebox.games.data.Sound
import com.easypuzzlebox.games.ui.BigButton
import com.easypuzzlebox.games.ui.GameFrame
import com.easypuzzlebox.games.ui.HelpCard
import com.easypuzzlebox.games.ui.HelperButton
import com.easypuzzlebox.games.ui.Hyperlegible
import com.easypuzzlebox.games.ui.LocalEffects
import com.easypuzzlebox.games.ui.LocalStore
import com.easypuzzlebox.games.ui.OverlayCard
import com.easypuzzlebox.games.ui.Palette
import com.easypuzzlebox.games.ui.RewardCard
import com.easypuzzlebox.games.ui.RewardOffer
import com.easypuzzlebox.games.ui.rememberRoundEnd
import com.easypuzzlebox.games.ui.rememberSavedRound
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@get:StringRes
private val Difficulty.label get() = when (this) {
    Difficulty.EASY -> R.string.easy
    Difficulty.MEDIUM -> R.string.medium
    Difficulty.HARD -> R.string.hard
}

@get:StringRes
private val Difficulty.about get() = when (this) {
    Difficulty.EASY -> R.string.easy_text
    Difficulty.MEDIUM -> R.string.medium_text
    Difficulty.HARD -> R.string.hard_text
}

@Composable
fun SudokuScreen(onHome: () -> Unit) {
    val store = LocalStore.current
    val effects = LocalEffects.current
    val view = LocalView.current

    val round = rememberSavedRound(Game.SUDOKU, SudokuState.serializer(), create = null)
    val state = round.state
    var chosen by remember { mutableStateOf<Difficulty?>(null) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var writingNotes by remember { mutableStateOf(false) }
    var help by remember { mutableStateOf(store.needsHelp(Game.SUDOKU)) }
    var askNew by remember { mutableStateOf(false) }
    val offer = remember { RewardOffer() }
    val showResult = rememberRoundEnd(state?.solved == true, pauseMs = 1500)

    LaunchedEffect(chosen) {
        val difficulty = chosen ?: return@LaunchedEffect
        val number = store.level(Game.SUDOKU, difficulty.name)
        round.update(withContext(Dispatchers.Default) { SudokuGame.newPuzzle(difficulty, number) })
        selected = null
        writingNotes = false
        chosen = null
    }

    val helpCard = @Composable {
        HelpCard(
            listOf(stringResource(R.string.sudoku_help_1), stringResource(R.string.sudoku_help_2), stringResource(R.string.sudoku_help_3)),
            Palette.sudoku,
        ) {
            help = false
            store.helpSeen(Game.SUDOKU)
        }
    }

    if (state == null) {
        GameFrame(
            title = stringResource(R.string.sudoku_title), subtitle = "", color = Palette.sudoku,
            onHome = onHome, onHelp = { help = true }, helpers = {},
            overlay = { if (help) helpCard() },
        ) {
            if (chosen != null) {
                Text(stringResource(R.string.one_moment), Modifier.align(Alignment.Center), style = MaterialTheme.typography.bodyLarge)
            } else {
                ChooseDifficulty(Modifier.align(Alignment.Center)) { chosen = it }
            }
        }
        return
    }

    fun change(next: SudokuState) {
        if (next.solved) {
            store.setLevel(Game.SUDOKU, next.number + 1, next.difficulty.name)
            round.finish(next)
            selected = null
            effects.play(Sound.WIN, view)
        } else {
            round.update(next)
        }
    }

    fun digit(digit: Int) {
        val now = round.state ?: return
        val cell = selected ?: return effects.play(Sound.NO, view)
        if (writingNotes && now.cells[cell] == 0) {
            effects.play(Sound.TAP, view)
            return change(SudokuGame.toggleNote(now, cell, digit))
        }
        val next = SudokuGame.enter(now, cell, digit)
        if (next === now) return effects.play(Sound.NO, view)
        effects.play(if (next.isWrong(cell)) Sound.NO else Sound.TAP, view)
        change(next)
    }

    fun hint() {
        val now = round.state ?: return
        if (now.solved) return
        if (now.hints <= 0) {
            offer.ask(view.context.getString(R.string.reward_hint)) { round.state?.let { round.update(it.copy(hints = it.hints + 3)) } }
            return
        }
        val (next, cell) = SudokuGame.hint(now, selected) ?: return
        selected = cell
        effects.play(Sound.MATCH, view)
        change(next)
    }

    GameFrame(
        title = stringResource(R.string.sudoku_title),
        subtitle = stringResource(state.difficulty.label) + " · " + stringResource(R.string.puzzle_n, state.number),
        color = Palette.sudoku,
        onHome = onHome,
        onHelp = { help = true },
        helpers = {
            HelperButton(R.drawable.ic_undo, stringResource(R.string.undo), Palette.sudoku, { change(SudokuGame.undo(state)) }, enabled = state.history.isNotEmpty())
            HelperButton(R.drawable.ic_pencil, stringResource(R.string.notes), Palette.sudoku, { writingNotes = !writingNotes }, active = writingNotes)
            HelperButton(R.drawable.ic_hint, stringResource(R.string.hint), Palette.sudoku, ::hint, state.hints)
            HelperButton(R.drawable.ic_refresh, stringResource(R.string.new_short), Palette.sudoku, { askNew = true })
        },
        overlay = {
            when {
                help -> helpCard()
                showResult -> OverlayCard(stringResource(R.string.well_done), stringResource(R.string.sudoku_done, state.number), onBack = onHome) {
                    BigButton(stringResource(R.string.next_puzzle), { chosen = state.difficulty; round.clear() }, color = Palette.sudoku)
                    BigButton(stringResource(R.string.choose_difficulty), round::clear, color = Palette.sudoku, filled = false)
                    BigButton(stringResource(R.string.home), onHome, color = Palette.sudoku, filled = false)
                }
                offer.text != null -> RewardCard(offer)
                askNew -> OverlayCard(stringResource(R.string.new_puzzle_title), stringResource(R.string.new_puzzle_text), onBack = { askNew = false }) {
                    BigButton(stringResource(R.string.new_puzzle), {
                        askNew = false
                        // Skip this one, so the next puzzle is really a new one.
                        store.setLevel(Game.SUDOKU, state.number + 1, state.difficulty.name)
                        round.clear()
                    }, color = Palette.sudoku)
                    BigButton(stringResource(R.string.keep_playing), { askNew = false }, color = Palette.sudoku, filled = false)
                }
            }
        },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val keyHeight = if (maxHeight < 480.dp) 48.dp else 58.dp
            val pad = keyHeight * 2 + 8.dp + 12.dp
            val side = minOf(maxWidth, maxHeight - pad)
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
                Grid(state, selected, side) { cell ->
                    selected = cell
                    effects.play(Sound.TAP)
                }
                NumberPad(state, keyHeight, ::digit) {
                    selected?.let {
                        effects.play(Sound.TAP, view)
                        change(SudokuGame.erase(state, it))
                    }
                }
            }
        }
    }
}

@Composable
private fun ChooseDifficulty(modifier: Modifier, onChoose: (Difficulty) -> Unit) {
    val store = LocalStore.current
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.choose_difficulty), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        for (difficulty in Difficulty.entries) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Palette.card)
                    .border(2.dp, Palette.sudoku, RoundedCornerShape(20.dp))
                    .clickable(role = Role.Button) { onChoose(difficulty) }
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                Text(stringResource(difficulty.label), style = MaterialTheme.typography.titleLarge, color = Palette.sudoku)
                Text(
                    stringResource(difficulty.about) + " · " + stringResource(R.string.puzzle_n, store.level(Game.SUDOKU, difficulty.name)),
                    style = MaterialTheme.typography.bodyMedium, color = Palette.softInk,
                )
            }
        }
    }
}

@Composable
private fun sizedText(height: Dp, weight: FontWeight = FontWeight.Normal): TextStyle {
    val size = with(LocalDensity.current) { height.toSp() }
    return TextStyle(
        fontFamily = Hyperlegible, fontSize = size, fontWeight = weight, lineHeight = size, textAlign = TextAlign.Center,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    )
}

@Composable
private fun Grid(state: SudokuState, selected: Int?, side: Dp, onSelect: (Int) -> Unit) {
    val cell = side / 9
    val printed = sizedText(cell * 0.68f, FontWeight.Bold)
    val written = sizedText(cell * 0.68f)
    val noted = sizedText(cell * 0.3f, FontWeight.Bold)
    val chosenDigit = selected?.let { state.cells[it] } ?: 0
    Box(Modifier.size(side).background(Palette.card)) {
        for (i in 0..80) {
            val value = state.cells[i]
            val row = SudokuGame.row(i)
            val col = SudokuGame.col(i)
            val related = selected != null && selected != i &&
                (row == SudokuGame.row(selected) || col == SudokuGame.col(selected) || SudokuGame.box(i) == SudokuGame.box(selected))
            val background = when {
                i == selected -> Color(0xFFFFDE85)
                chosenDigit != 0 && value == chosenDigit -> Color(0xFFD3C1EA)
                related -> Color(0xFFF1EAF8)
                else -> Palette.card
            }
            val label = when {
                value == 0 -> stringResource(R.string.cell_empty, row + 1, col + 1)
                state.isWrong(i) -> stringResource(R.string.cell_wrong, row + 1, col + 1, value)
                else -> stringResource(R.string.cell_value, row + 1, col + 1, value)
            }
            Box(
                Modifier
                    .absoluteOffset(cell * col, cell * row)
                    .size(cell)
                    .background(background)
                    .testTag("cell$i")
                    .clickable { onSelect(i) }
                    .clearAndSetSemantics {
                        contentDescription = label
                        this.selected = i == selected
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (value != 0) {
                    Text(
                        "$value", style = if (state.isGiven(i)) printed else written,
                        color = if (state.isWrong(i)) Palette.wrong else if (state.isGiven(i)) Palette.ink else Palette.water,
                    )
                } else if (state.notes[i] != 0) {
                    for (digit in 1..9) if (state.notes[i] and (1 shl digit) != 0) {
                        Text(
                            "$digit",
                            Modifier.align(Alignment.TopStart).absoluteOffset(cell / 3 * ((digit - 1) % 3), cell / 3 * ((digit - 1) / 3)).size(cell / 3),
                            style = noted, color = Palette.softInk,
                        )
                    }
                }
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            for (i in listOf(1, 2, 4, 5, 7, 8, 0, 3, 6, 9)) {
                val strong = i % 3 == 0
                val width = if (strong) 2.5.dp.toPx() else 1.dp.toPx()
                val at = (size.width * i / 9).coerceIn(width / 2, size.width - width / 2)
                val color = if (strong) Palette.ink else Color(0xFFB5A994)
                drawLine(color, Offset(at, 0f), Offset(at, size.height), width)
                drawLine(color, Offset(0f, at), Offset(size.width, at), width)
            }
        }
    }
}

@Composable
private fun NumberPad(state: SudokuState, keyHeight: Dp, onDigit: (Int) -> Unit, onErase: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val text = sizedText(keyHeight * 0.6f, FontWeight.Bold)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (line in listOf(1..5, 6..10)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (digit in line) {
                val left = if (digit <= 9) SudokuGame.remaining(state, digit) else 1
                val label = if (digit <= 9) stringResource(R.string.digit_left, digit, left) else stringResource(R.string.erase)
                Box(
                    Modifier
                        .weight(1f)
                        .height(keyHeight)
                        .clip(shape)
                        .background(if (left > 0) Palette.card else Palette.paper)
                        .border(2.dp, if (left > 0) Palette.sudoku else Palette.line, shape)
                        .testTag("key$digit")
                        .clickable(role = Role.Button) { if (digit <= 9) onDigit(digit) else onErase() }
                        .semantics { contentDescription = label },
                    contentAlignment = Alignment.Center,
                ) {
                    if (digit <= 9) {
                        Text("$digit", Modifier.clearAndSetSemantics {}, style = text, color = if (left > 0) Palette.sudoku else Palette.line)
                    } else {
                        Icon(painterResource(R.drawable.ic_erase), null, Modifier.size(32.dp), tint = Palette.sudoku)
                    }
                }
            }
        }
    }
}
