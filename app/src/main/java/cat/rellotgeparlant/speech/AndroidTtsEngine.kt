package cat.rellotgeparlant.speech

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.UUID

/** TextToSpeech in Catalan on the alarm stream, preferring Google's engine (Samsung's has no Catalan). */
class AndroidTtsEngine(context: Context) : TtsEngine {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(AudioManager::class.java)
    private var tts: TextToSpeech? = null
    /** Slider value 0.1–1.0, or below 0 when the caregiver never set it (leave the phone's volume alone). */
    private var volume = -1f

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    // Ask other sounds (music, radio) to dip while speaking. Android 8+ has a request object; 6–7 use a listener.
    private val focusListener = AudioManager.OnAudioFocusChangeListener { }
    private val focusRequest: AudioFocusRequest? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attributes)
                .build()
        } else null

    private fun requestFocus(): Boolean {
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioManager.requestAudioFocus(focusRequest!!)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(focusListener, AudioManager.STREAM_ALARM, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        }
        return result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioManager.abandonAudioFocusRequest(focusRequest!!)
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(focusListener)
        }
    }

    override fun init(onReady: (Boolean) -> Unit) {
        val listener = TextToSpeech.OnInitListener { status ->
            val ok = status == TextToSpeech.SUCCESS
            if (ok) configure()
            onReady(ok)
        }
        tts = if (isGoogleEngineInstalled(appContext)) {
            TextToSpeech(appContext, listener, GOOGLE_TTS)
        } else {
            TextToSpeech(appContext, listener)
        }
    }

    private fun configure() {
        val t = tts ?: return
        t.setAudioAttributes(attributes)
        t.language = CATALAN
        t.setSpeechRate(DEFAULT_RATE)
        t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) = abandonFocus()
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) = abandonFocus()
        })
    }

    override fun isCatalanAvailable(): Boolean {
        val t = tts ?: return false
        return t.isLanguageAvailable(CATALAN) >= TextToSpeech.LANG_AVAILABLE
    }

    override fun speak(text: String, flush: Boolean) {
        val t = tts ?: return
        // Focus is refused during a call or while ringing: a second guard against talking over a call.
        if (!requestFocus()) return
        val mode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        // The voice plays on the alarm stream: its loudness is that stream's volume, so set it from the slider.
        if (volume >= 0f) applyAlarmVolume()
        val params = android.os.Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1f) }
        t.speak(text, mode, params, UUID.randomUUID().toString())
    }

    override fun setRate(rate: Float) {
        tts?.setSpeechRate(rate)
    }

    override fun setVolume(volume: Float) {
        this.volume = if (volume < 0f) -1f else volume.coerceIn(0.1f, 1f)
    }

    private fun applyAlarmVolume() {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        val index = VoiceVolume.indexFor((volume * 100).toInt(), max)
        // Can be refused (e.g. some Do Not Disturb modes): then the current volume is kept.
        runCatching { audioManager.setStreamVolume(AudioManager.STREAM_ALARM, index, 0) }
    }

    override fun shutdown() {
        tts?.shutdown()
        tts = null
    }

    companion object {
        fun isGoogleEngineInstalled(context: Context): Boolean =
            context.packageManager
                .queryIntentServices(Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE), 0)
                .any { it.serviceInfo.packageName == GOOGLE_TTS }

        const val GOOGLE_TTS = "com.google.android.tts"
        const val DEFAULT_RATE = 0.85f
        val CATALAN: Locale = Locale.forLanguageTag("ca-ES")
    }
}
