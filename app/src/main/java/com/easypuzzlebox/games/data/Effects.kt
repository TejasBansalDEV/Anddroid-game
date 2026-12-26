package com.easypuzzlebox.games.data

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.view.HapticFeedbackConstants
import android.view.View
import com.easypuzzlebox.games.R

enum class Sound(val file: Int) {
    TAP(R.raw.tap), POUR(R.raw.pour), MATCH(R.raw.match), CLEAR(R.raw.clear), WIN(R.raw.win), NO(R.raw.soft_no)
}

/** Short sounds and small vibrations, both can be turned off in the settings. */
class Effects(context: Context, private val store: Store) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(3)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        ).build()
    private val ids = Sound.entries.associateWith { pool.load(context, it.file, 1) }

    fun play(sound: Sound, view: View? = null) {
        if (store.sound) ids[sound]?.let { pool.play(it, 0.7f, 0.7f, 1, 0, 1f) }
        if (store.vibration) view?.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }
}
