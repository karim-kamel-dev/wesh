package com.karim.wesh

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/** التعرف على الكلام بالعربي المصري عن طريق محرك الجهاز. */
class SpeechInput(
    private val context: Context,
    private val onResult: (String) -> Unit,
    private val onError: (String) -> Unit,
    private val onFinished: () -> Unit
) {
    private var recognizer: SpeechRecognizer? = null

    val isAvailable: Boolean get() = SpeechRecognizer.isRecognitionAvailable(context)

    fun start() {
        if (!isAvailable) {
            onError("التعرف على الكلام مش متاح على الجهاز")
            onFinished()
            return
        }
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(context).also {
                it.setRecognitionListener(listener)
            }
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-EG")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-EG")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }
        try {
            recognizer?.startListening(intent)
        } catch (e: Exception) {
            onError("مش قادر أفتح المايك")
            onFinished()
        }
    }

    fun stop() {
        try {
            recognizer?.stopListening()
        } catch (_: Exception) {
        }
    }

    fun destroy() {
        try {
            recognizer?.destroy()
        } catch (_: Exception) {
        }
        recognizer = null
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onPartialResults(partialResults: Bundle?) {}
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onError(error: Int) {
            onError(errorText(error))
            onFinished()
        }

        override fun onResults(results: Bundle?) {
            val text = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                .orEmpty()
            if (text.isBlank()) onError("مسمعتش حاجة، جرب تاني") else onResult(text)
            onFinished()
        }
    }

    private fun errorText(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_AUDIO -> "مشكلة في الصوت"
        SpeechRecognizer.ERROR_CLIENT -> "حصل خطأ في المايك"
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "محتاج إذن المايك"
        SpeechRecognizer.ERROR_NETWORK -> "الشبكة مش متاحة للتعرف على الكلام"
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "الشبكة اتأخرت"
        SpeechRecognizer.ERROR_NO_MATCH -> "مسمعتش حاجة، جرب تاني"
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "المحرك مشغول، جرب بعد لحظة"
        SpeechRecognizer.ERROR_SERVER -> "سيرفر التعرف على الكلام مش راضي"
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "مفيش كلام، جرب تاني"
        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED -> "العربي مش مدعوم في محرك الجهاز"
        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> "محرك العربي مش متاح"
        else -> "حصل خطأ في التعرف على الكلام"
    }
}
