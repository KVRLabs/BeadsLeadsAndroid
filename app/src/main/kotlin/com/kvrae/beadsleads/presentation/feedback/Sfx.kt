package com.kvrae.beadsleads.presentation.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.kvrae.beadsleads.R

/** The game's own sound effects */
class Sfx(context: Context) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val click = pool.load(context, R.raw.click, 1)
    private val drop = pool.load(context, R.raw.drop, 1)
    private val fail = pool.load(context, R.raw.fail, 1)
    private val gameOver = pool.load(context, R.raw.game_over, 1)

    fun play(cue: Cue) {
        val sound = when (cue) {
            Cue.Click, Cue.Tick -> click
            Cue.Drop -> drop
            Cue.Fail -> fail
            Cue.GameOver -> gameOver
        }
        pool.play(sound, VOLUME, VOLUME, 1, 0, 1f)
    }

    fun release() = pool.release()

    private companion object {
        const val VOLUME = 0.6f
    }
}
