package com.easypuzzlebox.games.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

enum class Game { WATER, SUDOKU, TILES, BLOCKS }

/** Everything the app remembers. It all stays on the phone. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("puzzle_box", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    var sound by setting("sound", true)
    var vibration by setting("vibration", true)
    var symbols by setting("symbols", false)

    private fun setting(key: String, default: Boolean) = object {
        private var state by mutableStateOf(prefs.getBoolean(key, default))
        operator fun getValue(owner: Any?, property: Any?) = state
        operator fun setValue(owner: Any?, property: Any?, value: Boolean) {
            state = value
            prefs.edit { putBoolean(key, value) }
        }
    }

    /** All rounds ever finished, over all four games. Decides which ad mode applies. */
    var roundsFinished: Int
        get() = prefs.getInt("rounds", 0)
        set(value) = prefs.edit { putInt("rounds", value) }

    /** The next level to play. [kind] keeps separate counts, such as per sudoku difficulty. */
    fun level(game: Game, kind: String = "") = prefs.getInt("level_$game$kind", 1)
    fun setLevel(game: Game, level: Int, kind: String = "") = prefs.edit { putInt("level_$game$kind", level) }

    var bestBlocks: Int
        get() = prefs.getInt("best_blocks", 0)
        set(value) = prefs.edit { putInt("best_blocks", value) }

    fun needsHelp(game: Game) = !prefs.getBoolean("help_$game", false)
    fun helpSeen(game: Game) = prefs.edit { putBoolean("help_$game", true) }

    fun hasRound(game: Game) = prefs.contains("round_$game")
    fun clearRound(game: Game) = prefs.edit { remove("round_$game") }

    fun <T> saveRound(game: Game, serializer: KSerializer<T>, round: T) =
        prefs.edit { putString("round_$game", json.encodeToString(serializer, round)) }

    /** Null when nothing is saved, or when an app update changed the format: then a new round starts. */
    fun <T> loadRound(game: Game, serializer: KSerializer<T>): T? = try {
        prefs.getString("round_$game", null)?.let { json.decodeFromString(serializer, it) }
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
}
