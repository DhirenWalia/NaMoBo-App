package com.example.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed class SpeechResult {
    data class Success(val alternatives: List<String>, val recognizerType: String) : SpeechResult()
    data class Error(val messageCode: String, val recognizerType: String) : SpeechResult()
}

interface SpeechInput {
    val listening: StateFlow<Boolean>
    val processing: StateFlow<Boolean>
    val partialText: StateFlow<String>
    fun startListening(langCode: String, maxSeconds: Int = 10, onResult: (SpeechResult) -> Unit)
    fun finishNow()
    fun stop()
    fun destroy()
}

/**
 * Low-latency, reusable SpeechRecognizer wrapper tuned for kids reading short and medium sentences.
 * - Reuses a single recognizer instance to avoid binder lag and ERROR_RECOGNIZER_BUSY.
 * - Uses standard system recognizer directly so missing offline packs never block Hindi/Indian English.
 * - Falls back to live partial transcript if the recognizer times out or returns NO_MATCH after speech.
 */
class AndroidSpeechInput(context: Context) : SpeechInput {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var recognizerType: String = "ONLINE"
    private var timeoutRunnable: Runnable? = null
    private var sessionToken: Int = 0
    private var activeDelivery: ((SpeechResult) -> Unit)? = null
    private var latestPartial: String = ""
    private var activeStartedAtMs: Long = 0L

    private val _listening = MutableStateFlow(false)
    override val listening: StateFlow<Boolean> = _listening.asStateFlow()

    private val _processing = MutableStateFlow(false)
    override val processing: StateFlow<Boolean> = _processing.asStateFlow()

    private val _partialText = MutableStateFlow("")
    override val partialText: StateFlow<String> = _partialText.asStateFlow()

    private fun ensureRecognizer(): SpeechRecognizer? {
        recognizer?.let { return it }
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) return null
        val created = runCatching {
            recognizerType = "ONLINE"
            SpeechRecognizer.createSpeechRecognizer(appContext)
        }.getOrNull()
        recognizer = created
        return created
    }

    override fun startListening(langCode: String, maxSeconds: Int, onResult: (SpeechResult) -> Unit) {
        mainHandler.post {
            cancelActiveSession(destroyInstance = false)
            val rec = ensureRecognizer()
            if (rec == null) {
                onResult(SpeechResult.Error("UNAVAILABLE", recognizerType))
                return@post
            }

            sessionToken++
            val activeToken = sessionToken
            var delivered = false
            latestPartial = ""
            _partialText.value = ""
            _processing.value = false
            activeStartedAtMs = System.currentTimeMillis()

            fun deliver(result: SpeechResult) {
                if (delivered || activeToken != sessionToken) return
                delivered = true
                activeDelivery = null
                cancelTimeout()
                _listening.value = false
                _processing.value = false
                onResult(result)
            }
            activeDelivery = ::deliver

            rec.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    if (activeToken != sessionToken) return
                    _listening.value = true
                    _processing.value = false
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    if (activeToken != sessionToken) return
                    _listening.value = false
                    _processing.value = true
                }

                override fun onError(error: Int) {
                    if (activeToken != sessionToken) return
                    val fallback = latestPartial.trim()
                    if (fallback.isNotEmpty() && (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)) {
                        deliver(SpeechResult.Success(listOf(fallback), recognizerType))
                        return
                    }
                    // If the recognizer got stuck in a bad state, recreate cleanly on the next tap
                    if (error == SpeechRecognizer.ERROR_CLIENT || error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) {
                        runCatching { rec.setRecognitionListener(null) }
                        runCatching { rec.cancel() }
                        runCatching { rec.destroy() }
                        if (recognizer === rec) recognizer = null
                    }
                    deliver(SpeechResult.Error("ERR_$error", recognizerType))
                }

                override fun onResults(results: Bundle?) {
                    if (activeToken != sessionToken) return
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        .orEmpty()
                        .filter { it.isNotBlank() }
                    val fallback = latestPartial.trim()
                    when {
                        matches.isNotEmpty() -> deliver(SpeechResult.Success(matches, recognizerType))
                        fallback.isNotEmpty() -> deliver(SpeechResult.Success(listOf(fallback), recognizerType))
                        else -> deliver(SpeechResult.Error("NO_SPEECH", recognizerType))
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    if (activeToken != sessionToken) return
                    val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull { it.isNotBlank() }
                        .orEmpty()
                    if (text.isNotBlank()) {
                        latestPartial = text
                        _partialText.value = text
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val localeTag = if (langCode.equals("hi", ignoreCase = true)) "hi-IN" else "en-IN"
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1000L)
            }

            runCatching {
                _listening.value = true
                rec.startListening(intent)
                val r = Runnable {
                    if (activeToken != sessionToken) return@Runnable
                    val fallback = latestPartial.trim()
                    if (fallback.isNotEmpty()) {
                        runCatching { rec.stopListening() }
                        deliver(SpeechResult.Success(listOf(fallback), recognizerType))
                    } else {
                        runCatching { rec.cancel() }
                        deliver(SpeechResult.Error("TIMEOUT", recognizerType))
                    }
                }
                timeoutRunnable = r
                mainHandler.postDelayed(r, maxSeconds.coerceIn(5, 15) * 1000L)
            }.onFailure {
                runCatching { rec.destroy() }
                if (recognizer === rec) recognizer = null
                deliver(SpeechResult.Error("START_FAILED", recognizerType))
            }
        }
    }

    /** Stops listening and grades whatever speech was already captured instead of discarding it. */
    override fun finishNow() {
        mainHandler.post {
            val delivery = activeDelivery ?: return@post
            val fallback = latestPartial.trim()
            if (fallback.isNotEmpty()) {
                runCatching { recognizer?.stopListening() }
                delivery(SpeechResult.Success(listOf(fallback), recognizerType))
            } else {
                _listening.value = false
                _processing.value = true
                runCatching { recognizer?.stopListening() }
                // Safety release in case onResults never arrives
                val tokenAtFinish = sessionToken
                mainHandler.postDelayed({
                    if (tokenAtFinish == sessionToken && activeDelivery != null) {
                        activeDelivery?.invoke(SpeechResult.Error("NO_SPEECH", recognizerType))
                    }
                }, 1800L)
            }
        }
    }

    override fun stop() {
        mainHandler.post { cancelActiveSession(destroyInstance = false) }
    }

    private fun cancelActiveSession(destroyInstance: Boolean) {
        sessionToken++
        activeDelivery = null
        cancelTimeout()
        _listening.value = false
        _processing.value = false
        latestPartial = ""
        _partialText.value = ""
        val current = recognizer
        if (current != null) {
            runCatching { current.setRecognitionListener(null) }
            runCatching { current.cancel() }
            if (destroyInstance) {
                recognizer = null
                runCatching { current.destroy() }
            }
        }
    }

    private fun cancelTimeout() {
        timeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        timeoutRunnable = null
    }

    override fun destroy() {
        mainHandler.post { cancelActiveSession(destroyInstance = true) }
    }
}
