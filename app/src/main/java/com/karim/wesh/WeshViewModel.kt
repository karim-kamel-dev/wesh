package com.karim.wesh

import android.app.Application
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

class WeshViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = Prefs(app)
    private val main = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(WeshState(needsKey = !prefs.hasKey))
    val state: StateFlow<WeshState> = _state.asStateFlow()

    private val history = mutableListOf<ChatLine>()

    private val edgePlayer by lazy { EdgeTtsPlayer(getApplication()) }
    private var speakJob: kotlinx.coroutines.Job? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingSpeech: String? = null

    val geminiKey: String get() = prefs.geminiKey
    val groqKey: String get() = prefs.groqKey
    val voiceId: String get() = prefs.voiceId
    val ratePercent: Int get() = prefs.ratePercent
    val edgeEnabled: Boolean get() = prefs.edgeEnabled

    init {
        startTts()
    }

    private fun startTts() {
        tts = TextToSpeech(getApplication()) { status ->
            if (status != TextToSpeech.SUCCESS) {
                _state.update { it.copy(error = "صوت الجهاز مش شغال") }
                return@TextToSpeech
            }
            val engine = tts ?: return@TextToSpeech
            val eg = engine.setLanguage(Locale("ar", "EG"))
            ttsReady = eg != TextToSpeech.LANG_MISSING_DATA && eg != TextToSpeech.LANG_NOT_SUPPORTED
            if (!ttsReady) {
                val arabic = engine.setLanguage(Locale("ar"))
                ttsReady = arabic != TextToSpeech.LANG_MISSING_DATA && arabic != TextToSpeech.LANG_NOT_SUPPORTED
            }
            engine.setSpeechRate(0.98f)
            engine.setPitch(1.05f)
            if (!ttsReady) {
                _state.update { it.copy(error = "صوت عربي مش متسطب على الجهاز") }
            }
            pendingSpeech?.let {
                pendingSpeech = null
                speak(it)
            }
        }
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                main.post { _state.update { s -> s.copy(status = Status.SPEAKING) } }
            }

            override fun onDone(utteranceId: String?) {
                main.post { _state.update { s -> s.copy(status = Status.IDLE) } }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                main.post { _state.update { s -> s.copy(status = Status.IDLE) } }
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                main.post { _state.update { s -> s.copy(status = Status.IDLE) } }
            }
        })
    }

    fun saveKeys(gemini: String, groq: String, voice: String, rate: Int, edge: Boolean) {
        prefs.geminiKey = gemini.trim()
        prefs.groqKey = groq.trim()
        prefs.voiceId = voice
        prefs.ratePercent = rate
        prefs.edgeEnabled = edge
        _state.update { it.copy(needsKey = !prefs.hasKey, error = null) }
    }

    fun onListeningStarted() {
        _state.update { it.copy(status = Status.LISTENING, error = null) }
    }

    fun onSpeechFinished() {
        _state.update { s -> if (s.status == Status.LISTENING) s.copy(status = Status.IDLE) else s }
    }

    fun onMicDenied() {
        _state.update { it.copy(status = Status.IDLE, error = "محتاج إذن المايك عشان أسمعك") }
    }

    fun onSpeechError(message: String) {
        _state.update { it.copy(status = Status.IDLE, error = message) }
    }

    fun onUserText(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return

        if (!prefs.hasKey) {
            _state.update {
                it.copy(
                    needsKey = true,
                    status = Status.IDLE,
                    error = "محتاج مفتاح من الإعدادات"
                )
            }
            return
        }

        history += ChatLine(Speaker.USER, clean)
        _state.update {
            it.copy(
                lines = history.takeLast(4),
                status = Status.THINKING,
                error = null
            )
        }

        viewModelScope.launch {
            val result = Brain(prefs.geminiKey, prefs.groqKey).ask(history.dropLast(1), clean)
            when (result) {
                is BrainResult.Ok -> {
                    history += ChatLine(Speaker.WESH, result.text)
                    _state.update {
                        it.copy(
                            lines = history.takeLast(4),
                            expression = result.expression,
                            status = Status.SPEAKING,
                            engine = result.engine,
                            error = null
                        )
                    }
                    speak(result.text)
                }
                is BrainResult.NeedKey -> _state.update {
                    it.copy(status = Status.IDLE, needsKey = true, error = "محتاج مفتاح من الإعدادات")
                }
                is BrainResult.Error -> _state.update {
                    it.copy(status = Status.IDLE, error = result.message)
                }
            }
        }
    }

    /** صوت إيدج الأول، ولو فشل أو النت قطع يرجع لصوت أندرويد. */
    private fun speak(text: String) {
        speakJob?.cancel()
        if (!prefs.edgeEnabled) {
            androidSpeak(text)
            return
        }
        speakJob = viewModelScope.launch {
            try {
                val bytes = EdgeTts().synthesize(text, EdgeVoice.byId(prefs.voiceId), prefs.ratePercent)
                edgePlayer.play(
                    bytes = bytes,
                    onStart = { _state.update { s -> s.copy(status = Status.SPEAKING, error = null) } },
                    onDone = { _state.update { s -> s.copy(status = Status.IDLE) } },
                    onError = { message ->
                        _state.update { s -> s.copy(error = message) }
                        androidSpeak(text)
                    }
                )
            } catch (e: Exception) {
                _state.update { s -> s.copy(error = "إيدج مش راضي، بستخدم صوت الجهاز") }
                androidSpeak(text)
            }
        }
    }

    private fun androidSpeak(text: String) {
        val engine = tts
        if (engine == null || !ttsReady) {
            pendingSpeech = text
            _state.update { it.copy(status = Status.IDLE) }
            return
        }
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "wesh-${System.currentTimeMillis()}")
    }

    fun stopSpeaking() {
        speakJob?.cancel()
        edgePlayer.stop()
        tts?.stop()
        _state.update { it.copy(status = Status.IDLE) }
    }

    override fun onCleared() {
        edgePlayer.stop()
        tts?.stop()
        tts?.shutdown()
        tts = null
        super.onCleared()
    }
}
