package com.batterybuddy.notification

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import java.io.IOException

/**
 * Rings and vibrates until stopped. It uses the alarm volume, so it is heard when the ringer is
 * silent, like an alarm clock.
 */
class AlarmPlayer(private val context: Context) {

    private var player: MediaPlayer? = null
    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    @Suppress("DEPRECATION") // The replacements need API 31 and 33
    fun start() {
        stop()
        // The alarm sound can be unset or unreadable, so fall back to the ringtone
        player = createPlayer(RingtoneManager.TYPE_ALARM)
            ?: createPlayer(RingtoneManager.TYPE_RINGTONE)
        context.getSystemService(Vibrator::class.java)
            .vibrate(VibrationEffect.createWaveform(VIBRATION_PATTERN_MS, 0), audioAttributes)
    }

    fun stop() {
        player?.release()
        player = null
        context.getSystemService(Vibrator::class.java).cancel()
    }

    private fun createPlayer(ringtoneType: Int): MediaPlayer? {
        val uri = RingtoneManager.getDefaultUri(ringtoneType) ?: return null
        val candidate = MediaPlayer()
        try {
            candidate.setAudioAttributes(audioAttributes)
            candidate.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)
            candidate.setDataSource(context, uri)
            candidate.isLooping = true
            candidate.prepare()
            candidate.start()
            return candidate
        } catch (e: IOException) {
            Log.w(TAG, "Could not play $uri", e)
        } catch (e: RuntimeException) {
            // MediaPlayer reports bad sources with several unchecked exceptions
            Log.w(TAG, "Could not play $uri", e)
        }
        candidate.release()
        return null
    }

    private companion object {
        const val TAG = "AlarmPlayer"
        val VIBRATION_PATTERN_MS = longArrayOf(0, 800, 800)
    }
}
