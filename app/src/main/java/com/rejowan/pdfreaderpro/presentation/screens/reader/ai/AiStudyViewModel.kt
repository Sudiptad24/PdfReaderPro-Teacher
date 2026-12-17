package com.rejowan.pdfreaderpro.presentation.screens.reader.ai

import android.graphics.Bitmap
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
import android.content.Context
import com.rejowan.pdfreaderpro.data.ai.AiStudyService
import com.rejowan.pdfreaderpro.data.local.AiPreferencesStore
import com.rejowan.pdfreaderpro.data.local.AiProvider
import com.rejowan.pdfreaderpro.data.local.AiStudyConfig
import com.rejowan.pdfreaderpro.data.local.McqExamStore
import com.rejowan.pdfreaderpro.data.local.StudyNoteStore
import com.rejowan.pdfreaderpro.domain.model.McqExamPaper
import com.rejowan.pdfreaderpro.domain.model.McqQuestion
import com.rejowan.pdfreaderpro.domain.model.StudyNote
import com.rejowan.pdfreaderpro.domain.model.StudyNoteType
import com.rejowan.pdfreaderpro.domain.repository.RecentRepository
import com.rejowan.pdfreaderpro.presentation.screens.reader.AiSourcePayload
import com.rejowan.pdfreaderpro.util.StudyPdfExporter
import java.io.File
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
    MCQ_QUIZ,
    CUSTOM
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
    val customPrompt: String = "",
    val customState: AiTextUiState = AiTextUiState.Idle,
    val selectedAnswers: Map<Int, Int> = emptyMap(),
    val currentPage0: Int = 0,
    val rangeStartPage0: Int = 0,
    val rangeEndPage0: Int = 0,
    val totalPages: Int = 1,
    val documentTitle: String = "",
    val pageLabel: String = "",
    val sourceText: String = "",
    val sourceImages: List<Bitmap> = emptyList(),
    val includeVisionImages: Boolean = false,
    val isVisionActive: Boolean = false,
    val mcqCount: Int = 5,
    val isExtractingText: Boolean = false,
    val activeConfig: AiStudyConfig = AiStudyConfig(),
    val lastSavedExamId: String? = null
) {
    val hasSourceMaterial: Boolean
        get() = sourceText.isNotBlank() || sourceImages.isNotEmpty()
}

class AiStudyViewModel(
    private val aiPreferencesStore: AiPreferencesStore,
    private val aiStudyService: AiStudyService,
    private val mcqExamStore: McqExamStore,
    private val studyNoteStore: StudyNoteStore,
    private val recentRepository: RecentRepository
) : ViewModel() {

    private val _state = MutableStateFlow(AiStudyState())
    val state: StateFlow<AiStudyState> = _state.asStateFlow()

    private var activeJob: Job? = null
    private var extractJob: Job? = null
    private var rangeSourceExtractor: (suspend (Int, Int, Boolean) -> AiSourcePayload)? = null

    init {
        viewModelScope.launch {
            aiPreferencesStore.config.collect { cfg ->
                _state.update { it.copy(activeConfig = cfg) }
            }
        }
    }

    private val studySystemPrompt =
        "You are an expert, helpful academic tutor for students and teachers. " +
            "Base your answers strictly on the provided PDF text and/or PDF page images. " +
            "Use clean Markdown sections (## headings), concise bullet points (-), and **bold** for key concepts."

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
                description = "List of high-quality MCQs from the PDF content"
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

    private fun thinkingLevelForModel(modelName: String): ThinkingLevel = when (modelName) {
        "gemini-3.5-flash-lite" -> ThinkingLevel.MINIMAL
        else -> ThinkingLevel.LOW // gemini-4-hydrogen, gemini-3.8-flash, gemini-4-argon
    }

    private fun primaryTextModelFor(modelName: String): GenerativeModel {
        val clean = modelName.trim().ifBlank { "gemini-4-hydrogen" }
        return createTextModel(clean, thinkingLevelForModel(clean))
    }

    private val fallbackTextModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun primaryQuizModelFor(modelName: String): GenerativeModel {
        val clean = modelName.trim().ifBlank { "gemini-4-hydrogen" }
        return createQuizModel(clean, thinkingLevelForModel(clean))
    }

    private val fallbackQuizModel by lazy {
        createQuizModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    /**
     * Prepares the AI Study workspace for the given document & initial page.
     * Extracts page text / renders Vision preview locally ONLY — never triggers an API call automatically.
     */
    fun prepareDocument(
        documentTitle: String,
        initialPage0: Int,
        totalPages: Int,
        extractor: suspend (Int, Int, Boolean) -> AiSourcePayload
    ) {
        rangeSourceExtractor = extractor
        val safeTotal = totalPages.coerceAtLeast(1)
        val safePage0 = initialPage0.coerceIn(0, safeTotal - 1)
        val cur = _state.value
        val samePageAlreadyLoaded = cur.documentTitle == documentTitle &&
            cur.rangeStartPage0 == safePage0 &&
            cur.rangeEndPage0 == safePage0 &&
            cur.totalPages == safeTotal &&
            cur.hasSourceMaterial

        _state.update {
            it.copy(
                documentTitle = documentTitle,
                totalPages = safeTotal
            )
        }

        if (!samePageAlreadyLoaded) {
            loadPageRange(safePage0, safePage0, forceReload = true)
        }
    }

    fun loadPage(page0: Int, forceReload: Boolean = false) {
        loadPageRange(page0, page0, forceReload = forceReload)
    }

    /**
     * Extracts text and/or Vision images for [startPage0]..[endPage0] locally and resets states to Idle.
     * Intentionally does NOT make any API call until the user taps Generate or sends a question.
     */
    fun loadPageRange(
        startPage0: Int,
        endPage0: Int,
        forceReload: Boolean = false,
        includeVision: Boolean = _state.value.includeVisionImages
    ) {
        val extractor = rangeSourceExtractor ?: return
        val safeTotal = _state.value.totalPages.coerceAtLeast(1)
        val safeStart = minOf(startPage0, endPage0).coerceIn(0, safeTotal - 1)
        val safeEnd = maxOf(startPage0, endPage0).coerceIn(safeStart, safeTotal - 1)

        val cur = _state.value
        if (!forceReload &&
            cur.rangeStartPage0 == safeStart &&
            cur.rangeEndPage0 == safeEnd &&
            cur.includeVisionImages == includeVision &&
            cur.hasSourceMaterial
        ) {
            return
        }

        activeJob?.cancel()
        extractJob?.cancel()

        val label = if (safeStart == safeEnd) {
            "Page ${safeStart + 1} / $safeTotal"
        } else {
            "Pages ${safeStart + 1}–${safeEnd + 1} / $safeTotal"
        }

        _state.update {
            it.copy(
                currentPage0 = safeStart,
                rangeStartPage0 = safeStart,
                rangeEndPage0 = safeEnd,
                pageLabel = label,
                sourceText = "",
                sourceImages = emptyList(),
                includeVisionImages = includeVision,
                isVisionActive = false,
                isExtractingText = true,
                summaryState = AiTextUiState.Idle,
                explainState = AiTextUiState.Idle,
                quizState = AiQuizUiState.Idle,
                customState = AiTextUiState.Idle,
                selectedAnswers = emptyMap(),
                lastSavedExamId = null
            )
        }

        extractJob = viewModelScope.launch {
            val payload = runCatching { extractor(safeStart, safeEnd, includeVision) }
                .getOrElse { AiSourcePayload(text = "", images = emptyList(), isVisionMode = false, capturedPagesCount = 0) }
            _state.update {
                it.copy(
                    sourceText = payload.text.trim(),
                    sourceImages = payload.images,
                    isVisionActive = payload.isVisionMode,
                    isExtractingText = false
                )
            }
        }
    }

    fun toggleIncludeVision(enabled: Boolean) {
        val cur = _state.value
        if (cur.includeVisionImages == enabled) return
        loadPageRange(
            startPage0 = cur.rangeStartPage0,
            endPage0 = cur.rangeEndPage0,
            forceReload = true,
            includeVision = enabled
        )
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
                customState = AiTextUiState.Idle,
                selectedAnswers = emptyMap(),
                lastSavedExamId = null
            )
        }
        generateActiveTab()
    }

    fun setMcqCount(count: Int) {
        val clean = count.coerceIn(3, 30)
        if (_state.value.mcqCount == clean) return
        _state.update { it.copy(mcqCount = clean, lastSavedExamId = null) }
    }

    fun saveAiConfig(
        provider: AiProvider,
        geminiApiKey: String,
        geminiModel: String,
        customBaseUrl: String,
        customApiKey: String,
        customModel: String,
        builtinModel: String = "gemini-4-hydrogen"
    ) {
        viewModelScope.launch {
            aiPreferencesStore.saveFullConfig(
                provider = provider,
                geminiApiKey = geminiApiKey,
                geminiModel = geminiModel,
                customBaseUrl = customBaseUrl,
                customApiKey = customApiKey,
                customModel = customModel,
                builtinModel = builtinModel
            )
        }
    }

    fun selectTab(tab: AiStudyTab) {
        _state.update { it.copy(activeTab = tab) }
    }

    fun setCustomPrompt(text: String) {
        _state.update { it.copy(customPrompt = text.take(2000)) }
    }

    /** Generates the answer for the user's own custom prompt on the selected PDF scope. */
    fun generateCustomPrompt() {
        val s = _state.value
        val promptText = s.customPrompt.trim()
        if (promptText.isEmpty()) {
            updateTextState(AiStudyTab.CUSTOM, AiTextUiState.Error("Type a prompt first."))
            return
        }
        if (!s.hasSourceMaterial) {
            loadPageRange(s.rangeStartPage0, s.rangeEndPage0, forceReload = true)
            return
        }
        runCustomPromptGeneration(promptText)
    }

    private fun runCustomPromptGeneration(promptText: String) {
        val current = _state.value
        val images = current.sourceImages
        val visionHint = if (images.isNotEmpty()) {
            "\nAlso inspect the attached PDF page image(s) carefully—read any story text, speech bubbles, labels, charts, or handwritten notes visible in the pages."
        } else ""
        val sourceBlock = if (current.sourceText.isNotBlank()) {
            "\n\nExtracted Text (${current.pageLabel}):\n${current.sourceText}"
        } else {
            "\n\nScope: ${current.pageLabel} (see attached page images)."
        }
        val prompt = """
            User instruction: $promptText
            Answer strictly from the provided PDF study material. Use clean Markdown headings (##), bullet points, and **bold** key terms, and match the language requested by the user (Bengali or English).$visionHint$sourceBlock
        """.trimIndent()
        generateTextToTab(AiStudyTab.CUSTOM, prompt, images)
    }

    /**
     * Explicit user action to generate content for the currently selected tab.
     */
    fun generateActiveTab() {
        val s = _state.value
        if (s.activeTab == AiStudyTab.CUSTOM) {
            generateCustomPrompt()
            return
        }
        if (!s.hasSourceMaterial) {
            loadPageRange(s.rangeStartPage0, s.rangeEndPage0, forceReload = true)
            return
        }
        runActiveTabGeneration()
    }

    fun regenerateCurrentTab() {
        generateActiveTab()
    }

    fun askFollowUp(question: String) {
        val q = question.trim()
        val s = _state.value
        if (q.isEmpty()) return

        val tab = when (s.activeTab) {
            AiStudyTab.MCQ_QUIZ -> AiStudyTab.EXPLAIN_BN
            else -> s.activeTab
        }
        _state.update { it.copy(activeTab = tab) }

        val langNote = if (tab == AiStudyTab.EXPLAIN_BN) {
            "Answer in simple, natural Bengali with structured Markdown headings (##), bullet points, and bold highlights."
        } else {
            "Answer clearly and concisely with structured Markdown headings (##) and bullet points in the same language as the question (Bengali or English)."
        }

        val rangeNote = "Selected Scope: ${s.pageLabel}"
        val visionNote = if (s.sourceImages.isNotEmpty()) {
            "\nNote: Read all visible text, speech bubbles, diagrams, and captions in the attached PDF page image(s)."
        } else {
            ""
        }
        val contextSection = when {
            s.sourceText.isNotBlank() -> "PDF Excerpt ($rangeNote):\n${s.sourceText}"
            s.sourceImages.isNotEmpty() -> "Analyze the attached PDF page image(s) ($rangeNote)."
            else -> "Topic/Question context only."
        }
        val prompt = """
            Student/Teacher Question: $q
            $langNote$visionNote

            $contextSection
        """.trimIndent()

        generateTextToTab(tab, prompt, s.sourceImages)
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

        val start1 = current.rangeStartPage0 + 1
        val end1 = current.rangeEndPage0 + 1
        val docName = current.documentTitle.removeSuffix(".pdf").removeSuffix(".PDF").ifBlank { "PDF Study" }
        val chapterLabel = if (start1 == end1) "Page $start1" else "Pages $start1–$end1"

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
            title = "$docName — $chapterLabel Quiz",
            subject = docName,
            chapter = chapterLabel,
            description = "Generated by Study Assistant from $docName ($chapterLabel).",
            durationMinutes = durationMins,
            timerSeconds = durationMins * 60,
            questions = questions
        )
        val saved = mcqExamStore.save(paper)
        _state.update { it.copy(lastSavedExamId = saved.id) }
        return saved
    }

    suspend fun saveCurrentOutputToStudyNotes(): Result<StudyNote> {
        val current = _state.value
        val docName = current.documentTitle.removeSuffix(".pdf").removeSuffix(".PDF").ifBlank { "Study" }
        val pageLabel = current.pageLabel.ifBlank { "Page ${current.currentPage0 + 1}" }

        val (type, typeTitle, textContent) = when (current.activeTab) {
            AiStudyTab.SUMMARY -> {
                val txt = when (val s = current.summaryState) {
                    is AiTextUiState.Streaming -> s.text
                    is AiTextUiState.Success -> s.text
                    else -> ""
                }
                if (txt.isBlank()) return Result.failure(IllegalStateException("No summary available to save"))
                Triple(StudyNoteType.SUMMARY, "Summary — $docName ($pageLabel)", txt)
            }
            AiStudyTab.EXPLAIN_BN -> {
                val txt = when (val s = current.explainState) {
                    is AiTextUiState.Streaming -> s.text
                    is AiTextUiState.Success -> s.text
                    else -> ""
                }
                if (txt.isBlank()) return Result.failure(IllegalStateException("No explanation available to save"))
                Triple(StudyNoteType.EXPLANATION, "Explanation — $docName ($pageLabel)", txt)
            }
            AiStudyTab.MCQ_QUIZ -> {
                val quiz = current.quizState as? AiQuizUiState.Success
                    ?: return Result.failure(IllegalStateException("No quiz questions available to save"))
                val formatted = buildString {
                    quiz.questions.forEachIndexed { idx, q ->
                        append("${idx + 1}. ${q.question}\n")
                        q.options.forEachIndexed { optIdx, opt ->
                            val letter = ('A' + optIdx).toString()
                            val mark = if (optIdx == q.correctIndex) " (✓)" else ""
                            append("   ($letter) $opt$mark\n")
                        }
                        if (q.explanation.isNotBlank()) {
                            append("   Explanation: ${q.explanation}\n")
                        }
                        append("\n")
                    }
                }
                Triple(StudyNoteType.MCQ, "Quiz (${quiz.questions.size} MCQs) — $docName ($pageLabel)", formatted)
            }
            AiStudyTab.CUSTOM -> {
                val txt = when (val s = current.customState) {
                    is AiTextUiState.Streaming -> s.text
                    is AiTextUiState.Success -> s.text
                    else -> ""
                }
                if (txt.isBlank()) return Result.failure(IllegalStateException("No custom answer available to save"))
                val promptLabel = current.customPrompt.trim().take(40).ifBlank { "Custom" }
                Triple(StudyNoteType.CUSTOM, "$promptLabel — $docName ($pageLabel)", txt)
            }
        }

        val note = StudyNote(
            id = "note_${UUID.randomUUID().toString().take(10)}",
            title = typeTitle,
            sourceDocName = docName,
            pageRangeLabel = pageLabel,
            type = type,
            content = textContent
        )
        val saved = studyNoteStore.save(note)
        return Result.success(saved)
    }

    suspend fun exportCurrentOutputToPdf(context: Context): Result<File> {
        val current = _state.value
        val docName = current.documentTitle.removeSuffix(".pdf").removeSuffix(".PDF").ifBlank { "Study" }
        val pageLabel = current.pageLabel.ifBlank { "Page ${current.currentPage0 + 1}" }

        val (typeLabel, textContent, questions) = when (current.activeTab) {
            AiStudyTab.SUMMARY -> {
                val txt = when (val s = current.summaryState) {
                    is AiTextUiState.Streaming -> s.text
                    is AiTextUiState.Success -> s.text
                    else -> ""
                }
                if (txt.isBlank()) return Result.failure(IllegalStateException("No content available to export"))
                Triple("Summary", txt, emptyList<AiMcqItem>())
            }
            AiStudyTab.EXPLAIN_BN -> {
                val txt = when (val s = current.explainState) {
                    is AiTextUiState.Streaming -> s.text
                    is AiTextUiState.Success -> s.text
                    else -> ""
                }
                if (txt.isBlank()) return Result.failure(IllegalStateException("No content available to export"))
                Triple("Easy Explanation", txt, emptyList<AiMcqItem>())
            }
            AiStudyTab.MCQ_QUIZ -> {
                val quiz = current.quizState as? AiQuizUiState.Success
                    ?: return Result.failure(IllegalStateException("No quiz questions available to export"))
                Triple("MCQ Quiz", "", quiz.questions)
            }
            AiStudyTab.CUSTOM -> {
                val txt = when (val s = current.customState) {
                    is AiTextUiState.Streaming -> s.text
                    is AiTextUiState.Success -> s.text
                    else -> ""
                }
                if (txt.isBlank()) return Result.failure(IllegalStateException("No content available to export"))
                Triple("Custom Prompt", txt, emptyList<AiMcqItem>())
            }
        }

        val res = StudyPdfExporter.exportStudyOutputToPdf(
            context = context,
            title = "$typeLabel — $docName",
            documentTitle = docName,
            pageRangeLabel = pageLabel,
            contentType = typeLabel,
            contentMarkdown = textContent,
            questions = questions
        )
        res.onSuccess { file ->
            recentRepository.addOrUpdateRecent(
                path = file.absolutePath,
                name = file.name,
                size = file.length(),
                totalPages = 1,
                currentPage = 0
            )
        }
        return res
    }

    private fun runActiveTabGeneration() {
        val current = _state.value
        val source = current.sourceText
        val images = current.sourceImages
        if (source.isBlank() && images.isEmpty()) return

        val visionHint = if (images.isNotEmpty()) {
            "\nAlso inspect the attached PDF page image(s) carefully—read any story text, speech bubbles, labels, charts, or handwritten notes visible in the pages."
        } else {
            ""
        }
        val sourceBlock = if (source.isNotBlank()) "\n\nExtracted Text (${current.pageLabel}):\n$source" else "\n\nScope: ${current.pageLabel} (see attached page images)."

        when (current.activeTab) {
            AiStudyTab.SUMMARY -> {
                val prompt = """
                    Summarize the provided PDF study material (${current.pageLabel}) into well-structured sections using Markdown headings (##), bullet points (-), and **bold** key terms for quick revision.
                    Match the language of the material (use Bengali if the page is Bengali or mixed Bangla textbook; otherwise English).$visionHint$sourceBlock
                """.trimIndent()
                generateTextToTab(AiStudyTab.SUMMARY, prompt, images)
            }
            AiStudyTab.EXPLAIN_BN -> {
                val prompt = """
                    Explain the provided PDF study material (${current.pageLabel}) in simple, easy-to-understand Bengali (সহজ বাংলায়) like an engaging teacher.
                    Organize cleanly with Markdown headings (##), bullet points (-), key vocabulary in **bold**, and clear examples where helpful.$visionHint$sourceBlock
                """.trimIndent()
                generateTextToTab(AiStudyTab.EXPLAIN_BN, prompt, images)
            }
            AiStudyTab.MCQ_QUIZ -> {
                generateMcqQuiz(source, images, current.pageLabel, current.mcqCount)
            }
            AiStudyTab.CUSTOM -> {
                runCustomPromptGeneration(current.customPrompt.trim())
            }
        }
    }

    private fun generateTextToTab(
        tab: AiStudyTab,
        prompt: String,
        images: List<Bitmap>
    ) {
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            updateTextState(tab, AiTextUiState.Loading)
            try {
                val config = aiPreferencesStore.config.first()
                if (config.provider == AiProvider.BUILTIN) {
                    val requestContent = content {
                        images.forEach { bmp -> image(bmp) }
                        text(prompt)
                    }
                    val fullText = runWithFallback(
                        primary = primaryTextModelFor(config.builtinModel),
                        fallback = fallbackTextModel
                    ) { model ->
                        val accumulated = StringBuilder()
                        model.generateContentStream(requestContent).collect { chunk ->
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
                        expectJson = false,
                        images = images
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

    private fun generateMcqQuiz(
        source: String,
        images: List<Bitmap>,
        pageLabel: String,
        count: Int
    ) {
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _state.update {
                it.copy(
                    quizState = AiQuizUiState.Loading,
                    selectedAnswers = emptyMap(),
                    lastSavedExamId = null
                )
            }

            val visionHint = if (images.isNotEmpty()) {
                "\nRead all text, dialogue bubbles, illustrations, and diagrams from the attached PDF page image(s)."
            } else {
                ""
            }
            val textSection = if (source.isNotBlank()) "\n\nPDF Text ($pageLabel):\n$source" else "\n\nScope: $pageLabel (from attached images)."

            val prompt = """
                Create $count high-quality Multiple Choice Questions (MCQs) based strictly on the provided PDF study material ($pageLabel).$visionHint
                Match the language of the PDF material (if Bengali, write questions, options, and explanations in Bengali; if English, write in English).
                Ensure each question has exactly 4 distinct options and a valid zero-based correctIndex (0..3).
                Return valid JSON: {"questions":[{"question":"...","options":["...","...","...","..."],"correctIndex":0,"explanation":"..."}]}
                $textSection
            """.trimIndent()

            try {
                val config = aiPreferencesStore.config.first()
                val rawResponse = if (config.provider == AiProvider.BUILTIN) {
                    val requestContent = content {
                        images.forEach { bmp -> image(bmp) }
                        text(prompt)
                    }
                    runWithFallback(
                        primary = primaryQuizModelFor(config.builtinModel),
                        fallback = fallbackQuizModel
                    ) { model ->
                        val buffer = StringBuilder()
                        model.generateContentStream(requestContent).collect { chunk ->
                            buffer.append(chunk.text.orEmpty())
                        }
                        buffer.toString()
                    }
                } else {
                    aiStudyService.generateText(
                        config = config,
                        prompt = prompt,
                        systemInstruction = studySystemPrompt,
                        expectJson = true,
                        images = images
                    ).getOrThrow()
                }

                val parsed = parseMcqList(rawResponse)
                if (parsed.isEmpty()) {
                    _state.update {
                        it.copy(quizState = AiQuizUiState.Error("Could not build valid MCQs from this content. Try another page range or retry."))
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
                AiStudyTab.CUSTOM -> current.copy(customState = newState)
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
