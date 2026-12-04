package com.gaoqi.clicklight

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

/** Plays the rocker-switch snap sounds with low latency. */
class ClickSound(context: Context) {
    private val pool = SoundPool.Builder().setMaxStreams(4)
        .setAudioAttributes(AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        .build()
    private val onId = pool.load(context, R.raw.click_on, 1)
    private val offId = pool.load(context, R.raw.click_off, 1)

    fun play(on: Boolean) { pool.play(if (on) onId else offId, 1f, 1f, 1, 0, 1f) }
    fun release() = pool.release()
}
