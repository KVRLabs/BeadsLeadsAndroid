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
    private val tick = pool.load(context, R.raw.tick, 1)
    private val tickLast = pool.load(context, R.raw.tick_last, 1)
    private val timeUp = pool.load(context, R.raw.time_up, 1)
    private val gameOver = pool.load(context, R.raw.game_over, 1)
    private val jump = pool.load(context, R.raw.jump, 1)
    private val freeze = pool.load(context, R.raw.freeze, 1)
    private val swap = pool.load(context, R.raw.swap, 1)

    fun play(cue: Cue) {
        val sound = when (cue) {
            Cue.Click -> click
            Cue.Tick -> tick
            Cue.TickLast -> tickLast
            Cue.TimeUp -> timeUp
            Cue.Drop -> drop
            Cue.Fail -> fail
            Cue.GameOver -> gameOver
            Cue.Jump -> jump
            Cue.Freeze -> freeze
            Cue.Swap -> swap
        }
        pool.play(sound, VOLUME, VOLUME, 1, 0, 1f)
    }

    fun release() = pool.release()

    private companion object {
        const val VOLUME = 0.6f
    }
}
