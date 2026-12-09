package io.github.pierorivera1.dinogym.timer

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Tells the user a rest is over while the app is on screen, where [RestTimer] posts no
 * "rest over" notification (decision 125). Behind an interface so the timer's tests can
 * check that it fires without a vibrator or a speaker.
 */
fun interface RestAlert {
    fun restOver()
}

/**
 * What the in-app alert does, from the phone's ringer mode and the "rest over" channel's
 * settings. The channel is the user's one control: muting or blocking it in the system's
 * notification settings also quiets the in-app alert, so the app needs no toggle of its own.
 */
internal data class RestAlertPlan(val sound: Boolean, val vibrate: Boolean) {
    companion object {
        fun of(ringerMode: Int, channelOn: Boolean, channelHasSound: Boolean, channelVibrates: Boolean): RestAlertPlan = when {
            !channelOn -> RestAlertPlan(sound = false, vibrate = false)
            ringerMode == AudioManager.RINGER_MODE_NORMAL -> RestAlertPlan(channelHasSound, channelVibrates)
            ringerMode == AudioManager.RINGER_MODE_VIBRATE -> RestAlertPlan(sound = false, vibrate = channelVibrates)
            else -> RestAlertPlan(sound = false, vibrate = false) // silent: like a notification would be
        }
    }
}

/**
 * Plays the "rest over" channel's sound and a short three-pulse vibration, both as a
 * notification (`USAGE_NOTIFICATION`), so the system's notification volume and vibration
 * settings apply. Not `USAGE_ALARM`, which would sound through silent mode.
 */
@Singleton
class DeviceRestAlert @Inject constructor(
    @ApplicationContext private val context: Context,
) : RestAlert {

    /** Kept so the sound is not garbage-collected mid-play, and stopped if a new one starts. */
    private var ringtone: Ringtone? = null

    override fun restOver() {
        // A missing sound file or vibrator must not crash the app mid-workout: the rest screen
        // still shows the end, so the alert is best effort.
        try {
            val channel = context.getSystemService(NotificationManager::class.java)
                ?.getNotificationChannel(RestNotifier.CHANNEL_OVER)
            // Before the channel exists (it is made at app start), use the channel's defaults.
            val sound: Uri? = if (channel == null) Settings.System.DEFAULT_NOTIFICATION_URI else channel.sound
            val plan = RestAlertPlan.of(
                ringerMode = context.getSystemService(AudioManager::class.java)?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL,
                channelOn = channel == null || channel.importance != NotificationManager.IMPORTANCE_NONE,
                channelHasSound = sound != null,
                channelVibrates = channel == null || channel.shouldVibrate(),
            )
            if (plan.vibrate) vibrate()
            if (plan.sound && sound != null) play(sound)
        } catch (e: RuntimeException) {
            Log.w(TAG, "Rest over alert failed", e)
        }
    }

    private fun vibrate() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            context.getSystemService(Vibrator::class.java)
        }
        if (vibrator == null || !vibrator.hasVibrator()) return
        val effect = VibrationEffect.createWaveform(PATTERN_MILLIS, -1)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_NOTIFICATION))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(effect, NOTIFICATION_AUDIO)
        }
    }

    private fun play(sound: Uri) {
        ringtone?.stop()
        ringtone = RingtoneManager.getRingtone(context, sound)?.apply {
            audioAttributes = NOTIFICATION_AUDIO
            play()
        }
    }

    private companion object {
        const val TAG = "RestAlert"

        /** Off/on in milliseconds: three pulses, the last one longer. About 0.9 s in all. */
        val PATTERN_MILLIS = longArrayOf(0, 150, 100, 150, 100, 400)

        val NOTIFICATION_AUDIO: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    }
}
