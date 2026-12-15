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
import com.rejowan.pdfreaderpro.data.ai.AiStudyService
import com.rejowan.pdfreaderpro.data.local.AiPreferencesStore
import com.rejowan.pdfreaderpro.data.local.AiProvider
import com.rejowan.pdfreaderpro.data.local.AiStudyConfig
import com.rejowan.pdfreaderpro.data.local.McqExamStore
import com.rejowan.pdfreaderpro.domain.model.McqExamPaper
import com.rejowan.pdfreaderpro.domain.model.McqQuestion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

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
    val currentPage0: Int = 0,
    val totalPages: Int = 1,
    val documentTitle: String = "",
    val pageLabel: String = "",
    val sourceText: String = "",
    val mcqCount: Int = 5,
    val isExtractingText: Boolean = false,
    val activeConfig: AiStudyConfig = AiStudyConfig(),
    val lastSavedExamId: String? = null
)

class AiStudyViewModel(
    private val aiPreferencesStore: AiPreferencesStore,
    private val aiStudyService: AiStudyService,
    private val mcqExamStore: McqExamStore
) : ViewModel() {

    private val _state = MutableStateFlow(AiStudyState())
    val state: StateFlow<AiStudyState> = _state.asStateFlow()

    private var activeJob: Job? = null
    private var extractJob: Job? = null
    private var pageTextExtractor: (suspend (Int) -> String)? = null

    init {
        viewModelScope.launch {
            aiPreferencesStore.config.collect { cfg ->
                _state.update { it.copy(activeConfig = cfg) }
            }
        }
    }

    private val studySystemPrompt =
        "You are an expert, helpful academic tutor for students and teachers. " +
            "Base your answers strictly on the provided PDF excerpt. Use clear structure, " +
            "concise bullet points, and accurate academic terminology."

    private val studySystemInstruction = content {
        text(studySystemPrompt)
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
                description = "List of high-quality MCQs from the PDF text"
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
                maxOutputTokens = 8192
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

    fun prepareDocument(
        documentTitle: String,
        initialPage0: Int,
        totalPages: Int,
        extractor: suspend (Int) -> String
    ) {
        pageTextExtractor = extractor
        val safeTotal = totalPages.coerceAtLeast(1)
        val safePage0 = initialPage0.coerceIn(0, safeTotal - 1)
        val cur = _state.value
        val samePageAlreadyLoaded = cur.documentTitle == documentTitle &&
            cur.currentPage0 == safePage0 &&
            cur.totalPages == safeTotal &&
            cur.sourceText.isNotBlank()

        _state.update {
            it.copy(
                documentTitle = documentTitle,
                totalPages = safeTotal
            )
        }

        if (!samePageAlreadyLoaded) {
            loadPage(safePage0)
        }
    }

    fun loadPage(page0: Int, forceReload: Boolean = false) {
        val extractor = pageTextExtractor ?: return
        val safeTotal = _state.value.totalPages.coerceAtLeast(1)
        val safePage0 = page0.coerceIn(0, safeTotal - 1)

        if (!forceReload && _state.value.currentPage0 == safePage0 && _state.value.sourceText.isNotBlank() &&
            (_state.value.summaryState !is AiTextUiState.Idle || _state.value.explainState !is AiTextUiState.Idle || _state.value.quizState !is AiQuizUiState.Idle)
        ) {
            return
        }

        activeJob?.cancel()
        extractJob?.cancel()
        val label = "Page ${safePage0 + 1} / $safeTotal"

        _state.update {
            it.copy(
                currentPage0 = safePage0,
                pageLabel = label,
                sourceText = "",
                isExtractingText = true,
                summaryState = AiTextUiState.Idle,
                explainState = AiTextUiState.Idle,
                quizState = AiQuizUiState.Idle,
                selectedAnswers = emptyMap(),
                lastSavedExamId = null
            )
        }

        extractJob = viewModelScope.launch {
            val extracted = runCatching { extractor(safePage0).trim() }.getOrDefault("")
            _state.update {
                it.copy(
                    sourceText = extracted,
                    isExtractingText = false
                )
            }
            if (extracted.isNotBlank()) {
                runActiveTabGeneration()
            }
        }
    }

    fun prepareContext(pageLabel: String, extractedText: String) {
        val trimmed = extractedText.trim()
        val isNewContext = _state.value.sourceText != trimmed || _state.value.pageLabel != pageLabel
        if (isNewContext) {
            activeJob?.cancel()
            _state.update {
                it.copy(
                    pageLabel = pageLabel,
                    sourceText = trimmed,
                    isExtractingText = false,
                    summaryState = AiTextUiState.Idle,
                    explainState = AiTextUiState.Idle,
                    quizState = AiQuizUiState.Idle,
                    selectedAnswers = emptyMap(),
                    lastSavedExamId = null
                )
            }
            if (trimmed.isNotEmpty()) {
                runActiveTabGeneration()
            }
        }
    }

    fun useCustomSourceText(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        activeJob?.cancel()
        _state.update {
            it.copy(
                sourceText = trimmed,
                isExtractingText = false,
                summaryState = AiTextUiState.Idle,
                explainState = AiTextUiState.Idle,
                quizState = AiQuizUiState.Idle,
                selectedAnswers = emptyMap(),
                lastSavedExamId = null
            )
        }
        runActiveTabGeneration()
    }

    fun setMcqCount(count: Int) {
        val clean = count.coerceIn(3, 30)
        if (_state.value.mcqCount == clean) return
        _state.update { it.copy(mcqCount = clean, lastSavedExamId = null) }
        if (_state.value.activeTab == AiStudyTab.MCQ_QUIZ && _state.value.sourceText.isNotBlank()) {
            generateMcqQuiz(_state.value.sourceText, clean)
        }
    }

    fun saveAiConfig(
        provider: AiProvider,
        geminiApiKey: String,
        geminiModel: String,
        customBaseUrl: String,
        customApiKey: String,
        customModel: String
    ) {
        viewModelScope.launch {
            aiPreferencesStore.saveFullConfig(
                provider = provider,
                geminiApiKey = geminiApiKey,
                geminiModel = geminiModel,
                customBaseUrl = customBaseUrl,
                customApiKey = customApiKey,
                customModel = customModel
            )
            if (_state.value.sourceText.isNotBlank()) {
                runActiveTabGeneration()
            }
        }
    }

    fun selectTab(tab: AiStudyTab) {
        _state.update { it.copy(activeTab = tab) }
        val s = _state.value
        val needsGeneration = when (tab) {
            AiStudyTab.SUMMARY -> s.summaryState is AiTextUiState.Idle || s.summaryState is AiTextUiState.Error
            AiStudyTab.EXPLAIN_BN -> s.explainState is AiTextUiState.Idle || s.explainState is AiTextUiState.Error
            AiStudyTab.MCQ_QUIZ -> s.quizState is AiQuizUiState.Idle || s.quizState is AiQuizUiState.Error
        }
        if (needsGeneration && s.sourceText.isNotBlank() && !s.isExtractingText) {
            runActiveTabGeneration()
        }
    }

    fun regenerateCurrentTab() {
        val s = _state.value
        if (s.sourceText.isBlank()) {
            loadPage(s.currentPage0, forceReload = true)
        } else {
            runActiveTabGeneration()
        }
    }

    fun askFollowUp(question: String) {
        val q = question.trim()
        val source = _state.value.sourceText
        if (q.isEmpty()) return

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
        val contextSection = if (source.isNotBlank()) "PDF Excerpt:\n$source" else "Topic/Question context only."
        val prompt = """
            Student/Teacher Question: $q
            $langNote

            $contextSection
        """.trimIndent()

        generateTextToTab(tab, prompt)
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

    suspend fun saveMcqsToExamStore(): McqExamPaper? {
        val current = _state.value
        val quizSuccess = current.quizState as? AiQuizUiState.Success ?: return null
        if (quizSuccess.questions.isEmpty()) return null

        current.lastSavedExamId?.let { existingId ->
            mcqExamStore.getById(existingId)?.let { return it }
        }

        val pageNum = current.currentPage0 + 1
        val docName = current.documentTitle.removeSuffix(".pdf").removeSuffix(".PDF").ifBlank { "PDF Study" }
        val chapterLabel = "Page $pageNum"
        val questions = quizSuccess.questions.mapIndexed { idx, item ->
            val paddedOpts = if (item.options.size >= 4) {
                item.options.take(4)
            } else {
                item.options + List(4 - item.options.size) { "" }
            }
            McqQuestion(
                id = "ai_${idx + 1}_${UUID.randomUUID().toString().take(6)}",
                question = item.question,
                options = paddedOpts,
                correctIndex = item.correctIndex.coerceIn(0, (paddedOpts.size - 1).coerceAtLeast(0)),
                explanation = item.explanation,
                chapter = chapterLabel
            )
        }
        val durationMins = (questions.size).coerceIn(5, 60)
        val paper = McqExamPaper(
            id = "ai_${UUID.randomUUID().toString().take(10)}",
            title = "$docName — Page $pageNum Quiz",
            subject = docName,
            chapter = chapterLabel,
            description = "Generated by AI Study Assistant from $docName ($chapterLabel).",
            durationMinutes = durationMins,
            timerSeconds = durationMins * 60,
            questions = questions
        )
        val saved = mcqExamStore.save(paper)
        _state.update { it.copy(lastSavedExamId = saved.id) }
        return saved
    }

    private fun runActiveTabGeneration() {
        val current = _state.value
        val source = current.sourceText
        if (source.isBlank()) return

        when (current.activeTab) {
            AiStudyTab.SUMMARY -> {
                val prompt = """
                    Summarize the following PDF study material into concise, well-organized key points, definitions, and takeaways for quick revision.
                    Match the language of the material (if Bengali or mixed Bangla textbook, explain clearly in Bengali/English appropriately):

                    $source
                """.trimIndent()
                generateTextToTab(AiStudyTab.SUMMARY, prompt)
            }
            AiStudyTab.EXPLAIN_BN -> {
                val prompt = """
                    Explain the following PDF study material in simple, easy-to-understand Bengali (সহজ বাংলায়) as if a great teacher is explaining it to a student. Include key concepts and practical examples if helpful:

                    $source
                """.trimIndent()
                generateTextToTab(AiStudyTab.EXPLAIN_BN, prompt)
            }
            AiStudyTab.MCQ_QUIZ -> {
                generateMcqQuiz(source, current.mcqCount)
            }
        }
    }

    private fun generateTextToTab(tab: AiStudyTab, prompt: String) {
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            updateTextState(tab, AiTextUiState.Loading)
            try {
                val config = aiPreferencesStore.config.first()
                if (config.provider == AiProvider.BUILTIN) {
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
                        updateTextState(tab, AiTextUiState.Error("Model returned an empty response. Please try again."))
                    }
                } else {
                    val result = aiStudyService.generateText(
                        config = config,
                        prompt = prompt,
                        systemInstruction = studySystemPrompt,
                        expectJson = false
                    )
                    result.fold(
                        onSuccess = { text ->
                            if (text.isNotBlank()) {
                                updateTextState(tab, AiTextUiState.Success(text))
                            } else {
                                updateTextState(tab, AiTextUiState.Error("AI returned an empty response. Check your API settings."))
                            }
                        },
                        onFailure = { e ->
                            updateTextState(tab, AiTextUiState.Error(sanitizeError(e)))
                        }
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI text generation timed out", e)
                updateTextState(tab, AiTextUiState.Error("Request timed out. Please check your internet connection and retry."))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI text generation failed", e)
                updateTextState(tab, AiTextUiState.Error(sanitizeError(e)))
            }
        }
    }

    private fun generateMcqQuiz(source: String, count: Int) {
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _state.update {
                it.copy(
                    quizState = AiQuizUiState.Loading,
                    selectedAnswers = emptyMap(),
                    lastSavedExamId = null
                )
            }

            val prompt = """
                Create $count high-quality Multiple Choice Questions (MCQs) based strictly on the PDF text below.
                Match the language of the PDF text (if Bengali, write questions, options, and explanations in Bengali; if English, write in English).
                Ensure each question has exactly 4 distinct options and a valid zero-based correctIndex (0..3).
                Return valid JSON: {"questions":[{"question":"...","options":["...","...","...","..."],"correctIndex":0,"explanation":"..."}]}

                PDF Text:
                $source
            """.trimIndent()

            try {
                val config = aiPreferencesStore.config.first()
                val rawResponse = if (config.provider == AiProvider.BUILTIN) {
                    runWithFallback(
                        primary = primaryQuizModel,
                        fallback = fallbackQuizModel
                    ) { model ->
                        val buffer = StringBuilder()
                        model.generateContentStream(prompt).collect { chunk ->
                            buffer.append(chunk.text.orEmpty())
                        }
                        buffer.toString()
                    }
                } else {
                    aiStudyService.generateText(
                        config = config,
                        prompt = prompt,
                        systemInstruction = studySystemPrompt,
                        expectJson = true
                    ).getOrThrow()
                }

                val parsed = parseMcqList(rawResponse)
                if (parsed.isEmpty()) {
                    _state.update {
                        it.copy(quizState = AiQuizUiState.Error("Could not build valid MCQs from this text. Try another page or retry."))
                    }
                } else {
                    _state.update { it.copy(quizState = AiQuizUiState.Success(parsed)) }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Quiz generation timed out", e)
                _state.update { it.copy(quizState = AiQuizUiState.Error("Quiz generation timed out. Please try again.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate or parse MCQ quiz", e)
                _state.update { it.copy(quizState = AiQuizUiState.Error(sanitizeError(e))) }
            }
        }
    }

    private fun parseMcqList(raw: String): List<AiMcqItem> {
        val cleaned = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        if (cleaned.isEmpty()) return emptyList()

        val qArray: JSONArray? = when {
            cleaned.startsWith("[") -> runCatching { JSONArray(cleaned) }.getOrNull()
            else -> {
                val objStart = cleaned.indexOf('{')
                val objEnd = cleaned.lastIndexOf('}')
                if (objStart >= 0 && objEnd > objStart) {
                    val jsonSlice = cleaned.substring(objStart, objEnd + 1)
                    runCatching { JSONObject(jsonSlice).optJSONArray("questions") }.getOrNull()
                } else null
            }
        }
        if (qArray == null) return emptyList()

        return buildList {
            for (i in 0 until qArray.length()) {
                val obj = qArray.optJSONObject(i) ?: continue
                val qText = obj.optString("question").trim()
                val optsArray = obj.optJSONArray("options") ?: continue
                val opts = (0 until optsArray.length()).map { idx -> optsArray.optString(idx).trim() }.filter { it.isNotEmpty() }
                if (qText.isBlank() || opts.size < 2) continue

                val correctIdx = obj.optInt("correctIndex", 0).coerceIn(0, opts.size - 1)
                val exp = obj.optString("explanation").trim()
                add(AiMcqItem(qText, opts, correctIdx, exp))
            }
        }
    }

    private fun sanitizeError(t: Throwable): String {
        val raw = (t.localizedMessage ?: t.message).orEmpty().trim()
        return when {
            raw.isBlank() ->
                "Could not connect to AI service. Tap the API Settings icon above to verify or add your Gemini / Custom API key."
            "app check" in raw.lowercase() || "permission" in raw.lowercase() || "api key" in raw.lowercase() ->
                "$raw\nTip: Tap the Settings gear icon in the header to configure your own Gemini or Custom API key."
            else -> raw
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
