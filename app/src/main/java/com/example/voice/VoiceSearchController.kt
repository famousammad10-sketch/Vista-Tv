package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

sealed interface VoiceSearchState {
    data object Idle : VoiceSearchState
    data class Listening(val rmsLevel: Float = 0f, val partialText: String = "") : VoiceSearchState
    data class Recognized(val query: String) : VoiceSearchState
    data class Failed(val message: String) : VoiceSearchState
}

/**
 * Wraps Android's on-device SpeechRecognizer for living-room voice search.
 */
class VoiceSearchController(context: Context) {
    private val appContext = context.applicationContext
    private var recognizer: SpeechRecognizer? = null

    private val _state = MutableStateFlow<VoiceSearchState>(VoiceSearchState.Idle)
    val state: StateFlow<VoiceSearchState> = _state.asStateFlow()

    val isAvailable: Boolean
        get() = try {
            SpeechRecognizer.isRecognitionAvailable(appContext)
        } catch (_: Exception) {
            false
        }

    fun startListening() {
        if (!isAvailable) {
            _state.value = VoiceSearchState.Failed(
                "On-device speech service is unavailable. Type to search below."
            )
            return
        }
        stopAndDestroy()
        _state.value = VoiceSearchState.Listening(rmsLevel = 0.1f)
        try {
            val sr = SpeechRecognizer.createSpeechRecognizer(appContext)
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = VoiceSearchState.Listening(rmsLevel = 0.15f)
                }

                override fun onBeginningOfSpeech() {
                    _state.value = VoiceSearchState.Listening(rmsLevel = 0.35f)
                }

                override fun onRmsChanged(rmsdB: Float) {
                    val current = _state.value
                    val partial = (current as? VoiceSearchState.Listening)?.partialText.orEmpty()
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.08f, 1f)
                    _state.value = VoiceSearchState.Listening(
                        rmsLevel = normalized,
                        partialText = partial
                    )
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    val partial = (_state.value as? VoiceSearchState.Listening)?.partialText.orEmpty()
                    if (partial.isNotBlank()) {
                        _state.value = VoiceSearchState.Listening(rmsLevel = 0.1f, partialText = partial)
                    }
                }

                override fun onError(error: Int) {
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording issue. Check your microphone."
                        SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Try again or type below."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech network unavailable. Type to search."
                        else -> "Voice search interrupted. Try typing instead."
                    }
                    _state.value = VoiceSearchState.Failed(msg)
                }

                override fun onResults(results: Bundle?) {
                    val spoken = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    _state.value = if (spoken.isNotBlank()) {
                        VoiceSearchState.Recognized(spoken)
                    } else {
                        VoiceSearchState.Failed("Didn't catch that. Try again.")
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val text = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (text.isNotBlank()) {
                        val rms = (_state.value as? VoiceSearchState.Listening)?.rmsLevel ?: 0.35f
                        _state.value = VoiceSearchState.Listening(rmsLevel = rms, partialText = text)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            recognizer = sr
            sr.startListening(intent)
        } catch (e: Exception) {
            _state.value = VoiceSearchState.Failed(
                e.localizedMessage ?: "Unable to start voice search."
            )
        }
    }

    fun stopListening() {
        try {
            recognizer?.stopListening()
        } catch (_: Exception) {
            // Safe cleanup
        }
    }

    fun reset() {
        stopAndDestroy()
        _state.value = VoiceSearchState.Idle
    }

    fun stopAndDestroy() {
        try {
            recognizer?.cancel()
            recognizer?.destroy()
        } catch (_: Exception) {
            // Ignore teardown errors
        } finally {
            recognizer = null
        }
    }
}
