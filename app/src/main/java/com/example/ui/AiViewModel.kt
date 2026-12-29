package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

class AiViewModel : ViewModel() {
    private val TAG = "SMR_AiViewModel"
    private val PRIMARY_TIMEOUT_MS = 25_000L
    private val FALLBACK_TIMEOUT_MS = 35_000L

    private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
    private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
    private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
        "unavailable", "overloaded", "high demand", "resource exhausted", "quota", "rate limit", "too many requests"
    )

    sealed interface AiState {
        data object Idle : AiState
        data object Loading : AiState
        data class Streaming(val text: String) : AiState
        data class Success(val text: String) : AiState
        data class Error(val message: String) : AiState
    }

    private val _aiState = MutableStateFlow<AiState>(AiState.Idle)
    val aiState: StateFlow<AiState> = _aiState.asStateFlow()

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out, falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error, falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun analyzeOrdersAndForecast(orderSummaryText: String) {
        viewModelScope.launch {
            _aiState.value = AiState.Loading
            try {
                val prompt = """
                    You are an expert wholesale business AI advisor for SMR Dry Coconut Wholesale & Retail Shop in Pattikonda Mandal.
                    Here is the current order summary from various villages in Pattikonda mandal (e.g. Pattikonda town, Chinna Hulthi, Pedda Hulthi, Jonnagiri, Pernallur, Virupapuram, Devanagudi, Buradagunta, etc.):
                    $orderSummaryText

                    Please provide:
                    1. Total coconut bag demand forecast for the upcoming week.
                    2. Optimized delivery route suggestions across Pattikonda mandal villages to save transport time and fuel.
                    3. Wholesale stocking recommendations for SMR shop.
                    Keep the response professional, clear, and actionable in structured bullet points.
                """.trimIndent()

                val result = runWithFallback { model ->
                    val sb = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            sb.append(delta)
                            _aiState.value = AiState.Streaming(sb.toString())
                        }
                    }
                    sb.toString()
                }
                if (result.isNotBlank()) {
                    _aiState.value = AiState.Success(result)
                } else {
                    _aiState.value = AiState.Error("Empty AI response received.")
                }
            } catch (e: TimeoutCancellationException) {
                _aiState.value = AiState.Error("AI request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI analysis failed", e)
                _aiState.value = AiState.Error(e.localizedMessage ?: "AI analysis failed.")
            }
        }
    }
}
