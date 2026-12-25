package com.example.speech

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

data class TtsVoiceStatus(
    val ready: Boolean = false,
    val englishAvailable: Boolean = false,
    val hindiAvailable: Boolean = false
)

class TtsManager(context: Context) {

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private val _status = MutableStateFlow(TtsVoiceStatus())
    val status: StateFlow<TtsVoiceStatus> = _status.asStateFlow()

    private val _speaking = MutableStateFlow(false)
    val speaking: StateFlow<Boolean> = _speaking.asStateFlow()

    /** Tara's recordings come first. The phone's own voice is the backup. */
    private val clips = VoiceClips(appContext)

    private var onCompleteCallback: (() -> Unit)? = null

    init {
        tts = runCatching {
            TextToSpeech(appContext) { initStatus ->
                if (initStatus == TextToSpeech.SUCCESS) {
                    val eng = isLocaleAvailable(Locale("en", "IN")) || isLocaleAvailable(Locale.US)
                    val hin = isLocaleAvailable(Locale("hi", "IN"))
                    _status.value = TtsVoiceStatus(
                        ready = true,
                        englishAvailable = eng,
                        hindiAvailable = hin
                    )
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _speaking.value = true
                        }
                        override fun onDone(utteranceId: String?) {
                            _speaking.value = false
                            val cb = onCompleteCallback
                            onCompleteCallback = null
                            cb?.invoke()
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _speaking.value = false
                            val cb = onCompleteCallback
                            onCompleteCallback = null
                            cb?.invoke()
                        }
                    })
                } else {
                    _status.value = TtsVoiceStatus(ready = false)
                }
            }
        }.getOrNull()
    }

    fun checkVoices() {
        val t = tts ?: return
        if (!_status.value.ready) return
        val eng = isLocaleAvailable(Locale("en", "IN")) || isLocaleAvailable(Locale.US)
        val hin = isLocaleAvailable(Locale("hi", "IN"))
        _status.value = TtsVoiceStatus(ready = true, englishAvailable = eng, hindiAvailable = hin)
    }

    private fun isLocaleAvailable(locale: Locale): Boolean {
        val res = tts?.isLanguageAvailable(locale) ?: TextToSpeech.LANG_NOT_SUPPORTED
        return res >= TextToSpeech.LANG_AVAILABLE
    }

    fun speak(
        text: String,
        langCode: String,
        slowWordTip: Boolean = false,
        onDone: (() -> Unit)? = null
    ) {
        stop()
        val recorded = !slowWordTip && clips.play(text) {
            _speaking.value = false
            onDone?.invoke()
        }
        if (recorded) {
            _speaking.value = true
            return
        }
        val t = tts
        if (t == null || !_status.value.ready || text.isBlank()) {
            onDone?.invoke()
            return
        }
        val locale = if (langCode.equals("hi", ignoreCase = true)) {
            if (isLocaleAvailable(Locale("hi", "IN"))) Locale("hi", "IN") else Locale("en", "IN")
        } else {
            if (isLocaleAvailable(Locale("en", "IN"))) Locale("en", "IN") else Locale.US
        }
        runCatching {
            t.language = locale
            t.setSpeechRate(if (slowWordTip) 0.70f else 0.85f)
            t.setPitch(1.05f)
            onCompleteCallback = onDone
            val params = Bundle()
            t.speak(text, TextToSpeech.QUEUE_FLUSH, params, UUID.randomUUID().toString())
        }.onFailure {
            _speaking.value = false
            onDone?.invoke()
        }
    }

    fun stop() {
        onCompleteCallback = null
        _speaking.value = false
        clips.stop()
        runCatching { tts?.stop() }
    }

    fun shutdown() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
    }
}
