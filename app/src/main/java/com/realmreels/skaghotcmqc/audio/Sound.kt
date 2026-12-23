package com.realmreels.skaghotcmqc.audio

import android.content.Context
import android.media.*
import android.os.VibrationEffect
import android.os.Vibrator
import com.realmreels.skaghotcmqc.R
import com.realmreels.skaghotcmqc.storage.Journal

@Suppress("DEPRECATION")
class Sound(context: Context, private val journal: Journal) {
    private val vibrator = context.getSystemService(Vibrator::class.java)
    private val pool = SoundPool.Builder().setMaxStreams(8).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build()).build()
    private val samples = listOf(R.raw.tap,R.raw.start,R.raw.stop,R.raw.match,R.raw.win,
        R.raw.badge,R.raw.unlock).associateWith { pool.load(context,it,1) }
    private val music = MediaPlayer.create(context,R.raw.ambient)?.apply {
        isLooping = true
        setVolume(.55f,.55f)
    }

    fun play(id: Int, pitch: Float = 1f) {
        if (journal.enabled("Sound effects")) pool.play(samples.getValue(id),.68f,.68f,1,0,pitch)
    }

    fun buzz(duration: Long) {
        if (journal.enabled("Vibration")) vibrator?.vibrate(
            VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    fun resume() {
        pool.autoResume()
        if (journal.enabled("Music")) music?.start() else music?.pause()
    }
    fun pause() { pool.autoPause(); music?.pause() }
    fun release() { music?.release(); pool.release() }
}
