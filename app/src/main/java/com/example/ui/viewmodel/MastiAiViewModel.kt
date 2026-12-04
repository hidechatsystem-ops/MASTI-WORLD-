package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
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
import org.json.JSONObject

private const val TAG = "MastiAiViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

sealed interface MastiAiTextState {
    data object Idle : MastiAiTextState
    data object Loading : MastiAiTextState
    data class Streaming(val text: String) : MastiAiTextState
    data class Success(val text: String, val structuredItems: List<String> = emptyList()) : MastiAiTextState
    data class Error(val message: String) : MastiAiTextState
}

sealed interface MastiAiImageState {
    data object Idle : MastiAiImageState
    data object Loading : MastiAiImageState
    data class Success(val bitmap: Bitmap, val caption: String) : MastiAiImageState
    data class Error(val message: String) : MastiAiImageState
}

class MastiAiViewModel : ViewModel() {

    private val systemPrompt = content {
        text(
            "You are Masti AI, a creative assistant inside MASTI WORLD (a fun, age-appropriate " +
                "social video, friends chat, and mini-games app). Keep all outputs upbeat, concise, " +
                "friendly, and free of profanity or unsafe content."
        )
    }

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val suggestionsSchema = Schema.obj(
        properties = mapOf(
            "items" to Schema.array(
                items = Schema.string(),
                description = "List of 3 to 6 short, ready-to-use creative suggestions"
            )
        )
    )

    private fun createStructuredModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = suggestionsSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTextModel by lazy {
        createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val primaryStructuredModel by lazy {
        createStructuredModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackStructuredModel by lazy {
        createStructuredModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val imageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private val _textState = MutableStateFlow<MastiAiTextState>(MastiAiTextState.Idle)
    val textState: StateFlow<MastiAiTextState> = _textState.asStateFlow()

    private val _imageState = MutableStateFlow<MastiAiImageState>(MastiAiImageState.Idle)
    val imageState: StateFlow<MastiAiImageState> = _imageState.asStateFlow()

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun generateStreamText(prompt: String, onUsageRecorded: () -> Unit = {}) {
        if (prompt.isBlank()) {
            _textState.value = MastiAiTextState.Error("Please describe what you want Masti AI to create.")
            return
        }
        viewModelScope.launch {
            _textState.value = MastiAiTextState.Loading
            try {
                val fullText = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _textState.value = MastiAiTextState.Streaming(buffer.toString())
                        }
                    }
                    buffer.toString()
                }
                if (fullText.isNotBlank()) {
                    _textState.value = MastiAiTextState.Success(fullText)
                    onUsageRecorded()
                } else {
                    _textState.value = MastiAiTextState.Error("Gemini returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Streaming generation timed out", e)
                _textState.value = MastiAiTextState.Error("Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI generation failed", e)
                _textState.value = MastiAiTextState.Error(e.localizedMessage ?: "AI generation failed.")
            }
        }
    }

    fun generateStructuredSuggestions(prompt: String, onUsageRecorded: () -> Unit = {}) {
        if (prompt.isBlank()) {
            _textState.value = MastiAiTextState.Error("Please provide context for suggestions.")
            return
        }
        viewModelScope.launch {
            _textState.value = MastiAiTextState.Loading
            try {
                val jsonString = runWithFallback(primaryStructuredModel, fallbackStructuredModel) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        buffer.append(chunk.text.orEmpty())
                    }
                    buffer.toString()
                }
                if (jsonString.isBlank()) {
                    _textState.value = MastiAiTextState.Error("Gemini returned empty suggestions.")
                    return@launch
                }
                val parsed = JSONObject(jsonString)
                val array = parsed.getJSONArray("items")
                val items = (0 until array.length()).mapNotNull { idx ->
                    array.optString(idx).takeIf { it.isNotBlank() }
                }
                if (items.isNotEmpty()) {
                    _textState.value = MastiAiTextState.Success(
                        text = items.joinToString("\n• ", prefix = "• "),
                        structuredItems = items
                    )
                    onUsageRecorded()
                } else {
                    _textState.value = MastiAiTextState.Error("No suggestions found in response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Structured generation timed out", e)
                _textState.value = MastiAiTextState.Error("Suggestions timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Structured generation failed", e)
                _textState.value = MastiAiTextState.Error(e.localizedMessage ?: "Failed to generate suggestions.")
            }
        }
    }

    fun generatePoster(prompt: String, onUsageRecorded: () -> Unit = {}) {
        if (prompt.isBlank()) {
            _imageState.value = MastiAiImageState.Error("Enter a poster concept first.")
            return
        }
        viewModelScope.launch {
            _imageState.value = MastiAiImageState.Loading
            try {
                val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
                    val response = imageModel.generateContent(
                        "Create a vibrant, clean, neon-purple and obsidian futuristic social event poster: $prompt"
                    )
                    response.candidates.firstOrNull()
                        ?.content?.parts?.filterIsInstance<ImagePart>()
                        ?.firstOrNull()?.image
                }
                if (bitmap != null) {
                    _imageState.value = MastiAiImageState.Success(bitmap, prompt)
                    onUsageRecorded()
                } else {
                    _imageState.value = MastiAiImageState.Error("No image was returned by Gemini.")
                }
            } catch (e: TimeoutCancellationException) {
                _imageState.value = MastiAiImageState.Error("Image generation timed out after 60 seconds.")
            } catch (e: QuotaExceededException) {
                _imageState.value = MastiAiImageState.Error(
                    "Quota exceeded or Firebase Blaze plan required for Gemini Nano Banana image generation."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Poster generation failed", e)
                _imageState.value = MastiAiImageState.Error(
                    e.localizedMessage ?: "Image generation failed (ensure Blaze billing is enabled for Nano Banana)."
                )
            }
        }
    }

    fun applyPhotoEffect(inputBitmap: Bitmap, effectInstruction: String, onUsageRecorded: () -> Unit = {}) {
        viewModelScope.launch {
            _imageState.value = MastiAiImageState.Loading
            try {
                val scaled = scaleBitmapSafely(inputBitmap, 1024)
                val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
                    val response = imageModel.generateContent(
                        content {
                            image(scaled)
                            text(
                                "Edit this photo cleanly with a vibrant creative effect: $effectInstruction. Keep faces recognizable and age-appropriate."
                            )
                        }
                    )
                    response.candidates.firstOrNull()
                        ?.content?.parts?.filterIsInstance<ImagePart>()
                        ?.firstOrNull()?.image
                }
                if (bitmap != null) {
                    _imageState.value = MastiAiImageState.Success(bitmap, effectInstruction)
                    onUsageRecorded()
                } else {
                    _imageState.value = MastiAiImageState.Error("No edited image was returned.")
                }
            } catch (e: TimeoutCancellationException) {
                _imageState.value = MastiAiImageState.Error("Photo effect timed out after 60 seconds.")
            } catch (e: QuotaExceededException) {
                _imageState.value = MastiAiImageState.Error(
                    "Quota exceeded or Firebase Blaze plan required for Gemini Nano Banana image editing."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Photo effect failed", e)
                _imageState.value = MastiAiImageState.Error(
                    e.localizedMessage ?: "Photo effect failed."
                )
            }
        }
    }

    fun clearTextState() {
        _textState.value = MastiAiTextState.Idle
    }

    fun clearImageState() {
        _imageState.value = MastiAiImageState.Idle
    }

    private fun scaleBitmapSafely(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= maxDim && h <= maxDim) return src
        val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
        return Bitmap.createScaledBitmap(src, (w * ratio).toInt().coerceAtLeast(1), (h * ratio).toInt().coerceAtLeast(1), true)
    }
}
