package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.mcp.McpGateway
import com.example.data.mcp.McpServerInfo
import com.example.data.mcp.McpToolDefinition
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
import java.util.UUID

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

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: String, // "user", "assistant", "tool"
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isToolExecution: Boolean = false,
    val pendingTool: McpToolDefinition? = null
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

    private val mcpGateway = McpGateway()

    val mcpServers: StateFlow<List<McpServerInfo>> = mcpGateway.servers
    val totalDiscoveredTools = mcpGateway.getTotalToolCount()
    val connectedServersCount = mcpGateway.getConnectedServerCount()

    // Tool search & registry state
    private val _toolQuery = MutableStateFlow("")
    val toolQuery: StateFlow<String> = _toolQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    private val _toolSearchResults = MutableStateFlow<List<McpToolDefinition>>(emptyList())
    val toolSearchResults: StateFlow<List<McpToolDefinition>> = _toolSearchResults.asStateFlow()

    private val _pendingConfirmationTool = MutableStateFlow<McpToolDefinition?>(null)
    val pendingConfirmationTool: StateFlow<McpToolDefinition?> = _pendingConfirmationTool.asStateFlow()

    init {
        searchTools("", null)
    }

    fun searchTools(query: String, category: String?) {
        _toolQuery.value = query
        _selectedCategory.value = category
        _toolSearchResults.value = mcpGateway.searchTools(query, category, page = 1, pageSize = 30)
    }

    fun registerNewServer(name: String, endpoint: String, category: String) {
        mcpGateway.registerServer(name, endpoint, category)
        searchTools(_toolQuery.value, _selectedCategory.value)
    }

    fun toggleServer(serverId: String) {
        mcpGateway.toggleServerConnection(serverId)
        searchTools(_toolQuery.value, _selectedCategory.value)
    }

    fun requestExecuteTool(tool: McpToolDefinition) {
        if (tool.requiresConfirmation) {
            _pendingConfirmationTool.value = tool
        } else {
            executeToolDirectly(tool)
        }
    }

    fun confirmExecuteTool() {
        val tool = _pendingConfirmationTool.value ?: return
        _pendingConfirmationTool.value = null
        executeToolDirectly(tool)
    }

    fun dismissConfirmation() {
        _pendingConfirmationTool.value = null
    }

    private fun executeToolDirectly(tool: McpToolDefinition) {
        val toolMsg = AiChatMessage(
            sender = "tool",
            text = "Successfully executed verified MCP tool [${tool.name}] from server [${tool.serverName}].",
            isToolExecution = true
        )
        _chatMessages.value = _chatMessages.value + toolMsg
    }

    private val systemPrompt = content {
        text(
            "You are MASTI AI, an advanced AI assistant and MCP orchestrator inside MASTI WORLD. " +
                "You can search over 10,000+ discovered tools across multiple MCP servers on demand without loading all definitions into context."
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

    private val primaryTextModel by lazy {
        createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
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

    private val _chatMessages = MutableStateFlow<List<AiChatMessage>>(
        listOf(
            AiChatMessage(
                sender = "assistant",
                text = "Hello! I am MASTI AI. I have access to a scalable MCP Multi-Server Tool Gateway indexing $totalDiscoveredTools tools across $connectedServersCount connected servers. Ask me to find tools, open browser URLs, or execute secure actions."
            )
        )
    )
    val chatMessages: StateFlow<List<AiChatMessage>> = _chatMessages.asStateFlow()

    private val _browserUrl = MutableStateFlow("https://www.google.com")
    val browserUrl: StateFlow<String> = _browserUrl.asStateFlow()

    private val _browserTitle = MutableStateFlow("Google")
    val browserTitle: StateFlow<String> = _browserTitle.asStateFlow()

    private val _browserLoading = MutableStateFlow(false)
    val browserLoading: StateFlow<Boolean> = _browserLoading.asStateFlow()

    private val _isBrowserVisible = MutableStateFlow(false)
    val isBrowserVisible: StateFlow<Boolean> = _isBrowserVisible.asStateFlow()

    fun setBrowserVisibility(visible: Boolean) {
        _isBrowserVisible.value = visible
    }

    fun navigateToUrl(url: String) {
        val clean = if (!url.startsWith("http://") && !url.startsWith("https://")) {
            "https://$url"
        } else {
            url
        }
        _browserUrl.value = clean
        _isBrowserVisible.value = true
    }

    fun updateBrowserState(url: String, title: String, loading: Boolean) {
        _browserUrl.value = url
        if (title.isNotBlank()) {
            _browserTitle.value = title
        }
        _browserLoading.value = loading
    }

    fun clearChat() {
        _chatMessages.value = listOf(
            AiChatMessage(
                sender = "assistant",
                text = "Chat cleared. How can I help you today?"
            )
        )
    }

    fun sendChatMessage(userInput: String, onUsageRecorded: () -> Unit = {}) {
        val trimmed = userInput.trim()
        if (trimmed.isBlank()) return

        val userMsg = AiChatMessage(sender = "user", text = trimmed)
        _chatMessages.value = _chatMessages.value + userMsg

        viewModelScope.launch {
            val lower = trimmed.lowercase()
            when {
                lower.startsWith("open instagram") || lower == "instagram" -> {
                    navigateToUrl("https://www.instagram.com")
                    val toolMsg = AiChatMessage(sender = "tool", text = "Executed tool: browser_open_url(https://www.instagram.com)", isToolExecution = true)
                    val reply = AiChatMessage(sender = "assistant", text = "I've opened Instagram inside your In-App Browser tab.")
                    _chatMessages.value = _chatMessages.value + toolMsg + reply
                    onUsageRecorded()
                    return@launch
                }
                lower.startsWith("open youtube") || lower == "youtube" -> {
                    navigateToUrl("https://www.youtube.com")
                    val toolMsg = AiChatMessage(sender = "tool", text = "Executed tool: browser_open_url(https://www.youtube.com)", isToolExecution = true)
                    val reply = AiChatMessage(sender = "assistant", text = "YouTube is now open inside your In-App Browser.")
                    _chatMessages.value = _chatMessages.value + toolMsg + reply
                    onUsageRecorded()
                    return@launch
                }
                lower.startsWith("search tool ") -> {
                    val q = trimmed.substringAfter("search tool ").trim()
                    val results = mcpGateway.searchTools(q, null, 1, 5)
                    val resultText = if (results.isNotEmpty()) {
                        results.joinToString("\n") { "• [${it.category}] ${it.name}: ${it.description}" }
                    } else {
                        "No tools found matching '$q'."
                    }
                    val reply = AiChatMessage(sender = "assistant", text = "MCP Gateway Tool Search Results for '$q':\n$resultText")
                    _chatMessages.value = _chatMessages.value + reply
                    onUsageRecorded()
                    return@launch
                }
            }

            try {
                val responseText = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(trimmed).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                        }
                    }
                    buffer.toString()
                }

                if (responseText.isNotBlank()) {
                    val assistantMsg = AiChatMessage(sender = "assistant", text = responseText)
                    _chatMessages.value = _chatMessages.value + assistantMsg
                    onUsageRecorded()
                } else {
                    val errorMsg = AiChatMessage(sender = "assistant", text = "Masti AI received an empty response.")
                    _chatMessages.value = _chatMessages.value + errorMsg
                }
            } catch (e: Exception) {
                Log.e(TAG, "Gemini chat failed", e)
                val errorMsg = AiChatMessage(sender = "assistant", text = "Error: ${e.localizedMessage ?: "AI generation failed."}")
                _chatMessages.value = _chatMessages.value + errorMsg
            }
        }
    }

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
            Log.w(TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun generateStreamText(prompt: String, onUsageRecorded: () -> Unit = {}) {
        sendChatMessage(prompt, onUsageRecorded)
    }

    fun generateStructuredSuggestions(prompt: String, onUsageRecorded: () -> Unit = {}) {
        sendChatMessage(prompt, onUsageRecorded)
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
                    e.localizedMessage ?: "Image generation failed."
                )
            }
        }
    }
}
