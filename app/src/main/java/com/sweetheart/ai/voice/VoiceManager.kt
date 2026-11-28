package com.sweetheart.ai.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/**
 * Speech-to-text (Android SpeechRecognizer) and text-to-speech (Android TextToSpeech).
 * All methods must be called from the main thread.
 */
class VoiceManager(context: Context) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = TextToSpeech(appContext, this)
    private var ttsReady = false
    private var recognizer: SpeechRecognizer? = null

    var onSpeechStart: (() -> Unit)? = null
    var onSpeechDone: (() -> Unit)? = null

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        val engine = tts ?: return

        val indian = Locale("en", "IN")
        engine.language = if (engine.isLanguageAvailable(indian) >= TextToSpeech.LANG_AVAILABLE) {
            indian
        } else {
            Locale.US
        }
        engine.setPitch(1.1f)
        engine.setSpeechRate(0.95f)
        pickFemaleVoice(engine)

        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                main.post { onSpeechStart?.invoke() }
            }

            override fun onDone(utteranceId: String?) {
                main.post { onSpeechDone?.invoke() }
            }

            override fun onError(utteranceId: String?) {
                main.post { onSpeechDone?.invoke() }
            }
        })
        ttsReady = true
    }

    /**
     * Best-effort female voice. Voice names differ between TTS engines, so this
     * picks a likely female voice when one exists. Otherwise the default is kept.
     */
    private fun pickFemaleVoice(engine: TextToSpeech) {
        val voices = engine.voices ?: return
        val candidate = voices.firstOrNull { v ->
            val n = v.name.lowercase()
            v.locale.language in listOf("en", "hi") &&
                !v.isNetworkConnectionRequired &&
                (n.contains("female") || n.contains("-ene") || n.contains("standard-c") || n.contains("standard-a"))
        }
        candidate?.let { engine.voice = it }
    }

    /** Returns false if TTS is not ready, so the caller can reset its UI state. */
    fun speak(text: String): Boolean {
        val engine = tts ?: return false
        if (!ttsReady) return false
        val result = engine.speak(
            text.take(3000),
            TextToSpeech.QUEUE_FLUSH,
            null,
            "sweet-${System.currentTimeMillis()}"
        )
        return result == TextToSpeech.SUCCESS
    }

    fun stopSpeaking() {
        tts?.stop()
    }

    fun startListening(onText: (String) -> Unit, onFail: (String) -> Unit) {
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            onFail("Speech recognition is not available on this device.")
            return
        }
        recognizer?.destroy()
        val sr = SpeechRecognizer.createSpeechRecognizer(appContext)
        recognizer = sr

        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}

            override fun onError(error: Int) {
                onFail(errorMessage(error))
            }

            override fun onResults(results: Bundle?) {
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                if (text.isNullOrBlank()) onFail("Mujhe samajh nahi aaya, phir se bolo.") else onText(text)
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        sr.startListening(intent)
    }

    private fun errorMessage(code: Int): String = when (code) {
        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
            "Mujhe kuch sunai nahi diya, phir se bolo."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "Voice ke liye internet chahiye."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
            "Mic permission nahi hai."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
            "Recognizer busy hai, thodi der baad try karo."
        else -> "Voice error code $code"
    }

    fun shutdown() {
        recognizer?.destroy()
        recognizer = null
        tts?.stop()
        tts?.shutdown()
        tts = null
        ttsReady = false
    }
}
