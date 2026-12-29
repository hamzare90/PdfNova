package com.example.core.ai

import android.util.Log
import com.example.core.i18n.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "AiAssistantRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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

enum class AiQuickAction(val labelKey: String) {
    SUMMARIZE("summarize"),
    EXPLAIN("explain"),
    KEY_INFO("key_info"),
    CHAPTER_SUMMARIES("chapters"),
    STUDY_NOTES("study_notes")
}

sealed interface AiStreamEvent {
    data class Delta(val accumulated: String) : AiStreamEvent
    data class Done(val finalText: String) : AiStreamEvent
    data class Error(val message: String) : AiStreamEvent
}

/**
 * Gemini-powered multilingual AI PDF Assistant using Firebase AI Logic.
 * Uses gemini-4-hydrogen (ThinkingLevel.LOW) by default with automatic failover to
 * gemini-3.5-flash-lite (ThinkingLevel.MINIMAL) on transient failures or timeouts.
 */
class AiAssistantRepository {

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are Nova AI, a precise and helpful PDF reading assistant inside PDF Nova. " +
                        "Base your answers strictly on the supplied PDF document text whenever possible. " +
                        "If information is missing from the provided excerpt, state that honestly. " +
                        "Format responses clearly with crisp headings and bullet points. " +
                        "Always respond in the exact requested output language (Arabic, English, or French)."
                )
            }
        )

    private val primaryModel by lazy {
        buildModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        buildModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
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

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun buildQuickPrompt(action: AiQuickAction, docTitle: String, language: AppLanguage): String {
        val langName = when (language) {
            AppLanguage.ARABIC -> "Arabic (العربية)"
            AppLanguage.FRENCH -> "French (Français)"
            AppLanguage.ENGLISH -> "English"
        }
        return when (action) {
            AiQuickAction.SUMMARIZE ->
                "Provide a concise, well-structured executive summary of \"$docTitle\" in $langName."
            AiQuickAction.EXPLAIN ->
                "Explain the core concepts and any complex paragraphs of \"$docTitle\" in clear, accessible language in $langName."
            AiQuickAction.KEY_INFO ->
                "Extract the key facts, takeaways, numbers, and important terms from \"$docTitle\" as a clean bullet list in $langName."
            AiQuickAction.CHAPTER_SUMMARIES ->
                "Generate structured chapter or section-by-section summaries for \"$docTitle\" in $langName."
            AiQuickAction.STUDY_NOTES ->
                "Create organized study notes with definitions, bullet takeaways, and 3 quick review questions for \"$docTitle\" in $langName."
        }
    }

    fun streamDocumentReply(
        docTitle: String,
        extractedText: String,
        userQuestion: String,
        language: AppLanguage,
        history: List<Pair<String, String>> = emptyList()
    ): Flow<AiStreamEvent> = flow {
        val boundedContext = extractedText.take(22_000)
        val langName = when (language) {
            AppLanguage.ARABIC -> "Arabic"
            AppLanguage.FRENCH -> "French"
            AppLanguage.ENGLISH -> "English"
        }

        val chatHistory = mutableListOf<Content>()
        if (boundedContext.isNotBlank()) {
            chatHistory.add(
                content("user") {
                    text("Document Title: $docTitle\n\nDocument Excerpt:\n$boundedContext")
                }
            )
            chatHistory.add(
                content("model") {
                    text("Understood. I have read the excerpt from \"$docTitle\" and am ready to assist in $langName.")
                }
            )
        }
        history.takeLast(8).forEach { (role, text) ->
            chatHistory.add(content(if (role == "user") "user" else "model") { text(text) })
        }

        val finalUserTurn = "$userQuestion\n\n(Respond in $langName.)"

        try {
            val result = runWithFallback { model ->
                val chat = model.startChat(history = chatHistory)
                val accumulated = StringBuilder()
                chat.sendMessageStream(finalUserTurn).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(AiStreamEvent.Delta(accumulated.toString()))
                    }
                }
                accumulated.toString()
            }
            if (result.isNotBlank()) {
                emit(AiStreamEvent.Done(result))
            } else {
                emit(AiStreamEvent.Error("Gemini returned an empty response."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI request timed out", e)
            emit(AiStreamEvent.Error("Request timed out. Check your connection and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI request failed", e)
            emit(AiStreamEvent.Error(e.localizedMessage ?: "AI request failed. Please verify internet connectivity."))
        }
    }
}
