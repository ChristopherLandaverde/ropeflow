package com.ropeflow.app.audio

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.KeyEvent
import java.util.Locale
import java.util.UUID

/**
 * Handles:
 * 1. Direct media controls for Spotify (play/pause, next track) via Android AudioManager.
 * 2. Voice cues via Android TTS with AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK so Spotify lowers
 *    volume smoothly while cues play and returns to full volume right after.
 * 3. Crisp haptic feedback tuned for modern Android linear motors (e.g. OnePlus 15).
 */
class WorkoutAudioController(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var activeFocusRequest: AudioFocusRequest? = null

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                tts?.setSpeechRate(1.08f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit
                    override fun onDone(utteranceId: String?) {
                        abandonDuckFocus()
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        abandonDuckFocus()
                    }
                })
                ttsReady = true
            }
        }
    }

    fun speakWithDucking(message: String) {
        if (!ttsReady) return
        requestDuckFocus()
        val id = UUID.randomUUID().toString()
        tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, id)
    }

    fun toggleSpotifyPlayPause() {
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        hapticTick()
    }

    fun nextSpotifyTrack() {
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
        hapticTick()
    }

    fun openSpotifyApp() {
        val launchIntent = context.packageManager.getLaunchIntentForPackage("com.spotify.music")
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
        }
    }

    fun isMusicActive(): Boolean = audioManager.isMusicActive

    fun hapticTick() {
        vibrator?.vibrate(VibrationEffect.createOneShot(18, 90))
    }

    fun hapticPhaseChange() {
        vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 35, 50, 55), intArrayOf(0, 140, 0, 220), -1))
    }

    private fun dispatchMediaKey(keyCode: Int) {
        val now = SystemClock.uptimeMillis()
        audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
        audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
    }

    private fun requestDuckFocus() {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attrs)
            .setAcceptsDelayedFocusGain(false)
            .build()

        activeFocusRequest = request
        audioManager.requestAudioFocus(request)
    }

    private fun abandonDuckFocus() {
        activeFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        activeFocusRequest = null
    }

    fun release() {
        abandonDuckFocus()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
