package app.pokeplan.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import app.pokeplan.app.gear.ShelvedAlarm
import app.pokeplan.app.gear.WakeAlarms
import app.pokeplan.app.gear.WakeSound
import app.pokeplan.app.gear.WakeTune

internal class WakeRinger(private val context: Context, private val shelved: ShelvedAlarm, private val vibrate: Boolean) {
    private val handler = Handler(Looper.getMainLooper())
    private val audio = context.getSystemService(AudioManager::class.java)
    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT).setAudioAttributes(attributes).build()
    private val vibrator: Vibrator? = phoneVibrator(context)
    private val storage = context.createDeviceProtectedStorageContext()
    private var player: MediaPlayer? = null
    private var startedAt = 0L
    private var stopped = false

    private val sources: List<MediaPlayer.() -> Unit> = buildList {
        val phone: MediaPlayer.() -> Unit = {
            setDataSource(context, RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM) ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
        }
        val tune: MediaPlayer.() -> Unit = { playTune(shelved.alarm.tune) }
        val cry: (MediaPlayer.() -> Unit)? = shelved.waker?.let { w -> { playAsset(storage, "cries/${w.speciesId}.ogg", "cry-${w.speciesId}.ogg") } }
        when (shelved.alarm.sound) {
            WakeSound.CRY -> { cry?.let(::add); add(phone); add(tune) }
            WakeSound.TUNE -> { add(tune); add(phone) }
            WakeSound.PHONE -> { add(phone); add(tune) }
        }
        add { playTune(WakeTune.MISSION) }
    }

    private fun MediaPlayer.playTune(tune: WakeTune) = playAsset(storage, "sfx/${tune.file}.ogg", "sfx-${tune.file}.ogg")

    private val louder = object : Runnable {
        override fun run() {
            applyVolume()
            handler.postDelayed(this, VOLUME_STEP_MILLIS)
        }
    }

    private fun applyVolume() {
        val inCall = audio?.mode == AudioManager.MODE_IN_CALL || audio?.mode == AudioManager.MODE_IN_COMMUNICATION
        val volume = WakeAlarms.loudness(SystemClock.elapsedRealtime() - startedAt, shelved.alarm.growSeconds).let { if (inCall) minOf(it, CALL_VOLUME) else it }
        runCatching { player?.setVolume(volume, volume) }
    }

    fun start() {
        startedAt = SystemClock.elapsedRealtime()
        audio?.requestAudioFocus(focus)
        play(0)
        louder.run()
        if (vibrate) startVibrating()
    }

    private fun play(source: Int) {
        if (stopped || source >= sources.size) return
        val next = MediaPlayer()
        player?.let { runCatching { it.release() } }
        player = next
        var failed = false
        fun fail() {
            if (failed || player !== next) return
            failed = true
            handler.post { play(source + 1) }
        }
        try {
            next.setAudioAttributes(attributes)
            sources[source](next)
            next.setOnPreparedListener { applyVolume(); it.start() }
            next.setOnCompletionListener { handler.postDelayed({ if (!stopped && player === next) runCatching { next.start() }.onFailure { fail() } }, GAP_MILLIS) }
            next.setOnErrorListener { _, _, _ -> fail(); true }
            next.prepareAsync()
        } catch (e: Exception) {
            fail()
        }
    }

    private fun startVibrating() {
        val v = vibrator?.takeIf { it.hasVibrator() } ?: return
        val effect = VibrationEffect.createWaveform(longArrayOf(0, 500, 700), 0)
        runCatching {
            if (Build.VERSION.SDK_INT >= 33) v.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
            else @Suppress("DEPRECATION") v.vibrate(effect, attributes)
        }
    }

    fun stop() {
        stopped = true
        handler.removeCallbacksAndMessages(null)
        player?.let { runCatching { it.release() } }
        player = null
        if (vibrate) runCatching { vibrator?.cancel() }
        audio?.abandonAudioFocusRequest(focus)
    }

    private companion object {
        const val VOLUME_STEP_MILLIS = 500L
        const val GAP_MILLIS = 700L
        const val CALL_VOLUME = 0.12f
    }
}
