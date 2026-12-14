package com.rejowan.pdfreaderpro.presentation.screens.reader.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiStudyViewModel"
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

enum class AiStudyTab {
    SUMMARY,
    EXPLAIN_BN,
    MCQ_QUIZ
}

data class AiMcqItem(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

sealed interface AiTextUiState {
    data object Idle : AiTextUiState
    data object Loading : AiTextUiState
    data class Streaming(val text: String) : AiTextUiState
    data class Success(val text: String) : AiTextUiState
    data class Error(val message: String) : AiTextUiState
}

sealed interface AiQuizUiState {
    data object Idle : AiQuizUiState
    data object Loading : AiQuizUiState
    data class Success(val questions: List<AiMcqItem>) : AiQuizUiState
    data class Error(val message: String) : AiQuizUiState
}

data class AiStudyState(
    val activeTab: AiStudyTab = AiStudyTab.SUMMARY,
    val summaryState: AiTextUiState = AiTextUiState.Idle,
    val explainState: AiTextUiState = AiTextUiState.Idle,
    val quizState: AiQuizUiState = AiQuizUiState.Idle,
    val selectedAnswers: Map<Int, Int> = emptyMap(),
    val pageLabel: String = "",
    val sourceText: String = ""
)

class AiStudyViewModel : ViewModel() {

    private val _state = MutableStateFlow(AiStudyState())
    val state: StateFlow<AiStudyState> = _state.asStateFlow()

    private var activeJob: Job? = null

    private val studySystemInstruction = content {
        text(
            "You are an expert, helpful academic tutor for students and teachers. " +
                "Base your answers strictly on the provided PDF excerpt. Use clear structure, " +
                "concise bullet points, and accurate academic terminology."
        )
    }

    private val mcqSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Clear multiple-choice question"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 answer options"
                        ),
                        "correctIndex" to Schema.integer(description = "Zero-based index (0 to 3) of the correct option"),
                        "explanation" to Schema.string(description = "Short explanation why this answer is correct")
                    )
                ),
                description = "List of 4 to 5 high-quality MCQs from the PDF text"
            )
        )
    )

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = studySystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createQuizModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = studySystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = mcqSchema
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

    private val primaryQuizModel by lazy {
        createQuizModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackQuizModel by lazy {
        createQuizModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    fun prepareContext(pageLabel: String, extractedText: String) {
        val trimmed = extractedText.trim()
        val isNewContext = _state.value.sourceText != trimmed || _state.value.pageLabel != pageLabel
        if (isNewContext) {
            activeJob?.cancel()
            _state.value = AiStudyState(
                activeTab = _state.value.activeTab,
                pageLabel = pageLabel,
                sourceText = trimmed
            )
            runActiveTabGeneration()
        }
    }

    fun selectTab(tab: AiStudyTab) {
        _state.update { it.copy(activeTab = tab) }
        val s = _state.value
        val needsGeneration = when (tab) {
            AiStudyTab.SUMMARY -> s.summaryState is AiTextUiState.Idle
            AiStudyTab.EXPLAIN_BN -> s.explainState is AiTextUiState.Idle
            AiStudyTab.MCQ_QUIZ -> s.quizState is AiQuizUiState.Idle
        }
        if (needsGeneration && s.sourceText.isNotEmpty()) {
            runActiveTabGeneration()
        }
    }

    fun regenerateCurrentTab() {
        runActiveTabGeneration()
    }

    fun askFollowUp(question: String) {
        val q = question.trim()
        val source = _state.value.sourceText
        if (q.isEmpty() || source.isEmpty()) return

        val tab = if (_state.value.activeTab == AiStudyTab.MCQ_QUIZ) {
            AiStudyTab.EXPLAIN_BN
        } else {
            _state.value.activeTab
        }
        _state.update { it.copy(activeTab = tab) }

        val langNote = if (tab == AiStudyTab.EXPLAIN_BN) {
            "Answer in simple, natural Bengali with clear bullet points."
        } else {
            "Answer clearly and concisely in the same language as the question (Bengali or English)."
        }
        val prompt = """
            Student/Teacher Question: $q
            $langNote

            PDF Excerpt:
            $source
        """.trimIndent()

        streamToTextTab(tab, prompt)
    }

    fun selectQuizOption(questionIndex: Int, optionIndex: Int) {
        _state.update { current ->
            if (current.selectedAnswers.containsKey(questionIndex)) return@update current
            current.copy(selectedAnswers = current.selectedAnswers + (questionIndex to optionIndex))
        }
    }

    fun resetQuizAnswers() {
        _state.update { it.copy(selectedAnswers = emptyMap()) }
    }

    private fun runActiveTabGeneration() {
        val current = _state.value
        val source = current.sourceText
        if (source.isBlank()) {
            val noTextMsg = "No readable text found on this page to analyze."
            _state.update {
                it.copy(
                    summaryState = AiTextUiState.Error(noTextMsg),
                    explainState = AiTextUiState.Error(noTextMsg),
                    quizState = AiQuizUiState.Error(noTextMsg)
                )
            }
            return
        }

        when (current.activeTab) {
            AiStudyTab.SUMMARY -> {
                val prompt = """
                    Summarize the following PDF study material into concise, well-organized key points, definitions, and takeaways for quick revision:

                    $source
                """.trimIndent()
                streamToTextTab(AiStudyTab.SUMMARY, prompt)
            }
            AiStudyTab.EXPLAIN_BN -> {
                val prompt = """
                    Explain the following PDF study material in simple, easy-to-understand Bengali (সহজ বাংলায়) as if a great teacher is explaining it to a student. Include key concepts and practical examples if helpful:

                    $source
                """.trimIndent()
                streamToTextTab(AiStudyTab.EXPLAIN_BN, prompt)
            }
            AiStudyTab.MCQ_QUIZ -> {
                generateMcqQuiz(source)
            }
        }
    }

    private fun streamToTextTab(tab: AiStudyTab, prompt: String) {
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            updateTextState(tab, AiTextUiState.Loading)
            try {
                val fullText = runWithFallback(
                    primary = primaryTextModel,
                    fallback = fallbackTextModel
                ) { model ->
                    val accumulated = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            updateTextState(tab, AiTextUiState.Streaming(accumulated.toString()))
                        }
                    }
                    accumulated.toString()
                }

                if (fullText.isNotBlank()) {
                    updateTextState(tab, AiTextUiState.Success(fullText))
                } else {
                    updateTextState(tab, AiTextUiState.Error("Model returned an empty response."))
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI text generation timed out after fallback", e)
                updateTextState(tab, AiTextUiState.Error("Request timed out. Please check your connection and try again."))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI text generation failed", e)
                updateTextState(tab, AiTextUiState.Error(e.localizedMessage ?: "Failed to generate AI response."))
            }
        }
    }

    private fun generateMcqQuiz(source: String) {
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _state.update { it.copy(quizState = AiQuizUiState.Loading, selectedAnswers = emptyMap()) }
            val prompt = """
                Create 5 high-quality Multiple Choice Questions (MCQs) based strictly on the PDF text below.
                Match the language of the PDF text (if the text is in Bengali, write questions, options, and explanations in Bengali; if English, write in English).
                Ensure each question has exactly 4 distinct options and a valid correctIndex (0..3).

                PDF Text:
                $source
            """.trimIndent()

            try {
                val jsonString = runWithFallback(
                    primary = primaryQuizModel,
                    fallback = fallbackQuizModel
                ) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        buffer.append(chunk.text.orEmpty())
                    }
                    buffer.toString()
                }

                if (jsonString.isBlank()) {
                    _state.update { it.copy(quizState = AiQuizUiState.Error("Model returned empty quiz data.")) }
                    return@launch
                }

                val root = JSONObject(jsonString)
                val qArray = root.getJSONArray("questions")
                val parsed = buildList {
                    for (i in 0 until qArray.length()) {
                        val obj = qArray.getJSONObject(i)
                        val qText = obj.optString("question").trim()
                        val optsArray = obj.optJSONArray("options") ?: continue
                        val opts = (0 until optsArray.length()).map { idx -> optsArray.optString(idx).trim() }
                        val correctIdx = obj.optInt("correctIndex", 0).coerceIn(0, (opts.size - 1).coerceAtLeast(0))
                        val exp = obj.optString("explanation").trim()
                        if (qText.isNotEmpty() && opts.size >= 2) {
                            add(AiMcqItem(qText, opts, correctIdx, exp))
                        }
                    }
                }

                if (parsed.isEmpty()) {
                    _state.update { it.copy(quizState = AiQuizUiState.Error("Could not build quiz questions from this page.")) }
                } else {
                    _state.update { it.copy(quizState = AiQuizUiState.Success(parsed)) }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Quiz generation timed out after fallback", e)
                _state.update { it.copy(quizState = AiQuizUiState.Error("Quiz generation timed out. Please try again.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate or parse MCQ quiz JSON", e)
                _state.update { it.copy(quizState = AiQuizUiState.Error(e.localizedMessage ?: "Failed to generate quiz.")) }
            }
        }
    }

    private fun updateTextState(tab: AiStudyTab, newState: AiTextUiState) {
        _state.update { current ->
            when (tab) {
                AiStudyTab.SUMMARY -> current.copy(summaryState = newState)
                AiStudyTab.EXPLAIN_BN -> current.copy(explainState = newState)
                AiStudyTab.MCQ_QUIZ -> current
            }
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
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
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }
}
