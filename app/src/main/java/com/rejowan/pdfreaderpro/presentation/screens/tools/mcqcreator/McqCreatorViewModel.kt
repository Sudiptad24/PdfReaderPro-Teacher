package com.rejowan.pdfreaderpro.presentation.screens.tools.mcqcreator

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.data.local.McqExamStore
import com.rejowan.pdfreaderpro.domain.model.McqExamPaper
import com.rejowan.pdfreaderpro.domain.model.McqJsonCodec
import com.rejowan.pdfreaderpro.domain.model.McqQuestion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class McqCreatorState(
    val examId: String = UUID.randomUUID().toString(),
    val createdAt: Long = System.currentTimeMillis(),
    val title: String = "",
    val subject: String = "",
    val chapter: String = "",
    val durationMinutesText: String = "10",
    val description: String = "",
    val questions: List<McqQuestion> = listOf(emptyQuestion()),
    val selectedQuestionIndex: Int = 0,
    val savedExams: List<McqExamPaper> = emptyList(),
    val isPasteJsonDialogVisible: Boolean = false,
    val pasteJsonInput: String = "",
    val pasteJsonError: String? = null,
    val pasteJsonPreview: McqExamPaper? = null,
    val isLoadLibraryDialogVisible: Boolean = false,
    val isJsonPreviewVisible: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
) {
    val activeQuestion: McqQuestion
        get() = questions.getOrElse(selectedQuestionIndex) { questions.firstOrNull() ?: emptyQuestion() }

    companion object {
        fun emptyQuestion(): McqQuestion = McqQuestion(
            id = UUID.randomUUID().toString(),
            question = "",
            options = listOf("", "", "", ""),
            correctIndex = 0,
            explanation = "",
            chapter = ""
        )
    }
}

class McqCreatorViewModel(
    private val store: McqExamStore,
    private val application: Application
) : ViewModel() {

    private val _state = MutableStateFlow(McqCreatorState())
    val state: StateFlow<McqCreatorState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            store.exams.collect { list ->
                _state.update { it.copy(savedExams = list) }
            }
        }
    }

    fun loadExamByIdIfPresent(examId: String?) {
        if (examId.isNullOrBlank()) return
        val existing = store.getById(examId) ?: return
        loadPaperIntoEditor(existing, isReEditCopyIfBuiltIn = true)
    }

    fun updateTitle(value: String) {
        _state.update { it.copy(title = value) }
    }

    fun updateSubject(value: String) {
        _state.update { it.copy(subject = value) }
    }

    fun updateChapter(value: String) {
        _state.update { it.copy(chapter = value) }
    }

    fun updateDurationMinutes(value: String) {
        val digitsOnly = value.filter { it.isDigit() }.take(3)
        _state.update { it.copy(durationMinutesText = digitsOnly) }
    }

    fun updateDescription(value: String) {
        _state.update { it.copy(description = value) }
    }

    fun selectQuestion(index: Int) {
        _state.update {
            it.copy(selectedQuestionIndex = index.coerceIn(0, (it.questions.size - 1).coerceAtLeast(0)))
        }
    }

    fun addQuestion() {
        _state.update {
            val updated = it.questions + McqCreatorState.emptyQuestion()
            it.copy(questions = updated, selectedQuestionIndex = updated.lastIndex)
        }
    }

    fun duplicateActiveQuestion() {
        _state.update { current ->
            val source = current.activeQuestion
            val copy = source.copy(id = UUID.randomUUID().toString())
            val insertAt = (current.selectedQuestionIndex + 1).coerceAtMost(current.questions.size)
            val updated = current.questions.toMutableList().apply { add(insertAt, copy) }
            current.copy(questions = updated, selectedQuestionIndex = insertAt)
        }
    }

    fun removeActiveQuestion() {
        _state.update { current ->
            if (current.questions.size <= 1) {
                current.copy(questions = listOf(McqCreatorState.emptyQuestion()), selectedQuestionIndex = 0)
            } else {
                val updated = current.questions.toMutableList().apply {
                    removeAt(current.selectedQuestionIndex.coerceIn(indices))
                }
                val nextIdx = current.selectedQuestionIndex.coerceAtMost(updated.lastIndex)
                current.copy(questions = updated, selectedQuestionIndex = nextIdx)
            }
        }
    }

    fun updateActiveQuestionText(text: String) {
        updateActiveQuestion { copy(question = text) }
    }

    fun updateActiveQuestionChapter(chapter: String) {
        updateActiveQuestion { copy(chapter = chapter) }
    }

    fun updateActiveQuestionOption(optionIndex: Int, value: String) {
        updateActiveQuestion {
            val nextOptions = options.toMutableList()
            while (nextOptions.size < 4) nextOptions.add("")
            if (optionIndex in 0..3) {
                nextOptions[optionIndex] = value
            }
            copy(options = nextOptions)
        }
    }

    fun updateActiveQuestionCorrectIndex(index: Int) {
        updateActiveQuestion { copy(correctIndex = index.coerceIn(0, 3)) }
    }

    fun updateActiveQuestionExplanation(explanation: String) {
        updateActiveQuestion { copy(explanation = explanation) }
    }

    private inline fun updateActiveQuestion(transform: McqQuestion.() -> McqQuestion) {
        _state.update { current ->
            val idx = current.selectedQuestionIndex.coerceIn(0, (current.questions.size - 1).coerceAtLeast(0))
            val updated = current.questions.toMutableList()
            if (idx in updated.indices) {
                updated[idx] = updated[idx].transform()
            }
            current.copy(questions = updated)
        }
    }

    fun showPasteJsonDialog() {
        _state.update {
            it.copy(
                isPasteJsonDialogVisible = true,
                pasteJsonError = null
            )
        }
    }

    fun hidePasteJsonDialog() {
        _state.update { it.copy(isPasteJsonDialogVisible = false, pasteJsonError = null) }
    }

    fun updatePasteJsonInput(raw: String) {
        val parsed = if (raw.isBlank()) null else McqJsonCodec.parseSingle(raw)
        _state.update {
            it.copy(
                pasteJsonInput = raw,
                pasteJsonPreview = parsed?.getOrNull(),
                pasteJsonError = if (raw.isBlank()) null else parsed?.exceptionOrNull()?.message
            )
        }
    }

    fun applyPastedJson() {
        val raw = _state.value.pasteJsonInput
        val result = McqJsonCodec.parseSingle(raw)
        result.onSuccess { paper ->
            loadPaperIntoEditor(paper, isReEditCopyIfBuiltIn = false)
            _state.update {
                it.copy(
                    isPasteJsonDialogVisible = false,
                    pasteJsonInput = "",
                    pasteJsonError = null,
                    pasteJsonPreview = null,
                    statusMessage = application.getString(
                        R.string.mcq_json_applied_count,
                        paper.questions.size
                    )
                )
            }
        }.onFailure { err ->
            _state.update {
                it.copy(
                    pasteJsonError = err.message ?: application.getString(R.string.mcq_invalid_json)
                )
            }
        }
    }

    fun openJsonFromUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val raw = withContext(Dispatchers.IO) {
                    application.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: throw IllegalStateException("Unable to read selected file.")
                }
                McqJsonCodec.parseSingle(raw).getOrThrow()
            }.onSuccess { paper ->
                loadPaperIntoEditor(paper, isReEditCopyIfBuiltIn = false)
                _state.update {
                    it.copy(
                        statusMessage = application.getString(
                            R.string.mcq_json_loaded_file,
                            paper.title
                        )
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(errorMessage = err.message ?: application.getString(R.string.mcq_invalid_json))
                }
            }
        }
    }

    fun showLoadLibraryDialog() {
        _state.update { it.copy(isLoadLibraryDialogVisible = true) }
    }

    fun hideLoadLibraryDialog() {
        _state.update { it.copy(isLoadLibraryDialogVisible = false) }
    }

    fun loadPaperFromLibrary(paper: McqExamPaper) {
        loadPaperIntoEditor(paper, isReEditCopyIfBuiltIn = true)
        _state.update {
            it.copy(
                isLoadLibraryDialogVisible = false,
                statusMessage = application.getString(R.string.mcq_json_loaded_file, paper.title)
            )
        }
    }

    fun showJsonPreview() {
        _state.update { it.copy(isJsonPreviewVisible = true) }
    }

    fun hideJsonPreview() {
        _state.update { it.copy(isJsonPreviewVisible = false) }
    }

    fun resetNewExam() {
        _state.value = McqCreatorState(savedExams = _state.value.savedExams)
    }

    fun buildCurrentJsonString(): String {
        val paper = buildValidatedPaperOrFallback(allowIncomplete = true)
        return McqJsonCodec.encode(paper)
    }

    fun suggestedExportFilename(): String {
        val rawTitle = _state.value.title.trim().ifBlank { "mcq_exam" }
        val slug = rawTitle.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(40)
            .ifBlank { "mcq_exam" }
        return "$slug.json"
    }

    fun saveToLibrary(onSaved: ((McqExamPaper) -> Unit)? = null) {
        val validationError = validateBeforeSave()
        if (validationError != null) {
            _state.update { it.copy(errorMessage = validationError) }
            return
        }
        val paper = buildValidatedPaperOrFallback(allowIncomplete = false)
        viewModelScope.launch {
            val saved = store.save(paper)
            _state.update {
                it.copy(
                    examId = saved.id,
                    statusMessage = application.getString(R.string.mcq_saved_to_library)
                )
            }
            onSaved?.invoke(saved)
        }
    }

    fun exportToUri(uri: Uri) {
        val validationError = validateBeforeSave()
        if (validationError != null) {
            _state.update { it.copy(errorMessage = validationError) }
            return
        }
        val paper = buildValidatedPaperOrFallback(allowIncomplete = false)
        viewModelScope.launch {
            runCatching {
                val saved = store.save(paper)
                val encoded = McqJsonCodec.encode(saved)
                withContext(Dispatchers.IO) {
                    application.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                        it.write(encoded)
                    } ?: throw IllegalStateException("Could not write to selected location.")
                }
                saved
            }.onSuccess { saved ->
                _state.update {
                    it.copy(
                        examId = saved.id,
                        statusMessage = application.getString(R.string.mcq_exported_success)
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(errorMessage = err.message ?: application.getString(R.string.mcq_export_failed))
                }
            }
        }
    }

    fun clearStatusMessage() {
        _state.update { it.copy(statusMessage = null) }
    }

    fun clearErrorMessage() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun loadPaperIntoEditor(paper: McqExamPaper, isReEditCopyIfBuiltIn: Boolean) {
        val normalizedQuestions = paper.questions.map { q ->
            val opts = if (q.options.size >= 4) q.options.take(4) else q.options + List(4 - q.options.size) { "" }
            q.copy(options = opts)
        }.ifEmpty { listOf(McqCreatorState.emptyQuestion()) }

        _state.update {
            it.copy(
                examId = if (isReEditCopyIfBuiltIn && paper.isBuiltIn) UUID.randomUUID().toString() else paper.id,
                createdAt = paper.createdAt,
                title = paper.title,
                subject = paper.subject,
                chapter = paper.chapter,
                durationMinutesText = paper.durationMinutes.coerceAtLeast(1).toString(),
                description = paper.description,
                questions = normalizedQuestions,
                selectedQuestionIndex = 0
            )
        }
    }

    private fun validateBeforeSave(): String? {
        val s = _state.value
        if (s.title.isBlank()) return application.getString(R.string.mcq_validation_title)
        if (s.subject.isBlank()) return application.getString(R.string.mcq_validation_subject)
        val validQuestions = s.questions.filter { q ->
            q.question.isNotBlank() && q.options.count { it.isNotBlank() } >= 2
        }
        if (validQuestions.isEmpty()) return application.getString(R.string.mcq_validation_questions)
        return null
    }

    private fun buildValidatedPaperOrFallback(allowIncomplete: Boolean): McqExamPaper {
        val s = _state.value
        val mins = s.durationMinutesText.toIntOrNull()?.coerceIn(1, 300) ?: 10
        val cleanQuestions = if (allowIncomplete) {
            s.questions
        } else {
            s.questions.mapNotNull { q ->
                if (q.question.isBlank() || q.options.count { it.isNotBlank() } < 2) {
                    null
                } else {
                    val trimmedOpts = q.options.map { it.trim() }
                    val safeCorrect = q.correctIndex.coerceIn(0, trimmedOpts.lastIndex)
                    q.copy(
                        question = q.question.trim(),
                        options = trimmedOpts,
                        correctIndex = safeCorrect,
                        explanation = q.explanation.trim(),
                        chapter = q.chapter.trim().ifBlank { s.chapter.trim() }
                    )
                }
            }
        }
        return McqExamPaper(
            id = s.examId,
            title = s.title.trim(),
            subject = s.subject.trim(),
            chapter = s.chapter.trim(),
            description = s.description.trim(),
            durationMinutes = mins,
            timerSeconds = mins * 60,
            questions = cleanQuestions,
            createdAt = s.createdAt,
            updatedAt = System.currentTimeMillis()
        )
    }
}
