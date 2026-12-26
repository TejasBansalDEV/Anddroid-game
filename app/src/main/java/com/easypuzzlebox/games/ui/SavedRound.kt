package com.easypuzzlebox.games.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.easypuzzlebox.games.data.Game
import com.easypuzzlebox.games.data.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer

/** The round on screen. Every change is saved at once, so a phone call never costs anyone their game. */
@Stable
class SavedRound<T : Any>(private val store: Store, private val game: Game, private val serializer: KSerializer<T>) {
    var state by mutableStateOf(store.loadRound(game, serializer))
        private set

    fun update(next: T) {
        state = next
        store.saveRound(game, serializer, next)
    }

    /** The round is over: keep showing it, but do not bring it back next time. */
    fun finish(last: T) {
        state = last
        store.clearRound(game)
    }

    fun clear() {
        state = null
        store.clearRound(game)
    }
}

@Composable
fun <T : Any> rememberSavedRound(game: Game, serializer: KSerializer<T>, create: (() -> T)?): SavedRound<T> {
    val store = LocalStore.current
    val round = remember { SavedRound(store, game, serializer) }
    // Dealing a level can take a moment on an old phone, so it never blocks the screen.
    if (round.state == null && create != null) {
        LaunchedEffect(Unit) { round.update(withContext(Dispatchers.Default) { create() }) }
    }
    return round
}

/**
 * Shows the end of a round in the right order: the player sees what they did, then perhaps an ad, then the
 * result. Returns true once the result may be shown.
 */
@Composable
fun rememberRoundEnd(over: Boolean, pauseMs: Long = 1200): Boolean {
    val ads = LocalAds.current
    val activity = LocalActivity.current
    var show by remember(over) { mutableStateOf(false) }
    LaunchedEffect(over) {
        if (!over) return@LaunchedEffect
        delay(pauseMs)
        if (activity == null) show = true else ads.roundFinished(activity) { show = true }
    }
    return show
}
