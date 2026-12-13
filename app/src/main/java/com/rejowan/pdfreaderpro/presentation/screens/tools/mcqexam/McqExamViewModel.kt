package com.rejowan.pdfreaderpro.presentation.screens.tools.mcqexam

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.data.local.McqExamStore
import com.rejowan.pdfreaderpro.domain.model.ExamMode
import com.rejowan.pdfreaderpro.domain.model.McqExamPaper
import com.rejowan.pdfreaderpro.domain.model.McqQuestion
import com.rejowan.pdfreaderpro.util.QuizSoundEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class McqExamPhase {
    SETUP,
    ACTIVE,
    RESULT
}

enum class ScratchTool {
    NONE,
    PEN,
    LASER
}

data class McqExamState(
    val phase: McqExamPhase = McqExamPhase.SETUP,
    val allExams: List<McqExamPaper> = emptyList(),
    val selectedSubjectFilter: String? = null,
    val selectedChapterFilter: String? = null,
    val selectedExam: McqExamPaper? = null,
    val mode: ExamMode = ExamMode.PRACTICE,
    val isMuted: Boolean = false,
    val activeQuestions: List<McqQuestion> = emptyList(),
    val currentQuestionIndex: Int = 0,
    /** Map of questionId -> selected option index (0..3). */
    val selectedAnswers: Map<String, Int> = emptyMap(),
    /** Questions whose answer & explanation have been revealed (automatic on Practice click, or manual peek in Exam). */
    val revealedQuestionIds: Set<String> = emptySet(),
    val remainingSeconds: Int = 0,
    val totalDurationSeconds: Int = 0,
    val elapsedSeconds: Int = 0,
    val isTimedOut: Boolean = false,
    val scratchTool: ScratchTool = ScratchTool.NONE,
    val isPaletteVisible: Boolean = false,
    val isPasteDialogVisible: Boolean = false,
    val pasteJsonInput: String = "",
    val pasteJsonError: String? = null,
    val showMistakesOnlyInReview: Boolean = true,
    val statusMessage: String? = null,
    val errorMessage: String? = null
) {
    val subjects: List<String>
        get() = allExams.map { it.subject.trim() }.filter { it.isNotEmpty() }.distinct().sorted()

    val chaptersForSubjectFilter: List<String>
        get() {
            val base = if (selectedSubjectFilter == null) {
                allExams
            } else {
                allExams.filter { it.subject.equals(selectedSubjectFilter, ignoreCase = true) }
            }
            return buildSet {
                base.forEach { exam ->
                    if (exam.chapter.isNotBlank()) add(exam.chapter.trim())
                    exam.questions.forEach { q ->
                        if (q.chapter.isNotBlank()) add(q.chapter.trim())
                    }
                }
            }.sorted()
        }

    val filteredExams: List<McqExamPaper>
        get() = allExams.filter { exam ->
            val subjectMatch = selectedSubjectFilter == null ||
                exam.subject.equals(selectedSubjectFilter, ignoreCase = true)
            val chapterMatch = selectedChapterFilter == null ||
                exam.chapter.equals(selectedChapterFilter, ignoreCase = true) ||
                exam.questions.any { it.chapter.equals(selectedChapterFilter, ignoreCase = true) }
            subjectMatch && chapterMatch
        }

    val currentQuestion: McqQuestion?
        get() = activeQuestions.getOrNull(currentQuestionIndex)

    val correctCount: Int
        get() = activeQuestions.count { q -> selectedAnswers[q.id] == q.correctIndex }

    val wrongCount: Int
        get() = activeQuestions.count { q ->
            val picked = selectedAnswers[q.id]
            picked != null && picked != q.correctIndex
        }

    val skippedCount: Int
        get() = (activeQuestions.size - correctCount - wrongCount).coerceAtLeast(0)
}

class McqExamViewModel(
    private val store: McqExamStore,
    private val soundEngine: QuizSoundEngine,
    private val application: Application
) : ViewModel() {

    private val _state = MutableStateFlow(McqExamState())
    val state: StateFlow<McqExamState> = _state.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            store.exams.collect { list ->
                _state.update { current ->
                    val updatedSelection = current.selectedExam?.let { prev ->
                        list.firstOrNull { it.id == prev.id }
                    } ?: list.firstOrNull()
                    current.copy(
                        allExams = list,
                        selectedExam = updatedSelection
                    )
                }
            }
        }
    }

    fun selectExamByIdIfPresent(examId: String?) {
        if (examId.isNullOrBlank()) return
        val match = store.getById(examId) ?: return
        _state.update { it.copy(selectedExam = match) }
    }

    fun selectExam(exam: McqExamPaper) {
        _state.update { it.copy(selectedExam = exam) }
    }

    fun setSubjectFilter(subject: String?) {
        _state.update {
            it.copy(
                selectedSubjectFilter = subject,
                selectedChapterFilter = null
            )
        }
    }

    fun setChapterFilter(chapter: String?) {
        _state.update { it.copy(selectedChapterFilter = chapter) }
    }

    fun setMode(mode: ExamMode) {
        _state.update { it.copy(mode = mode) }
    }

    fun toggleMute() {
        val nextMuted = !_state.value.isMuted
        soundEngine.isMuted = nextMuted
        _state.update { it.copy(isMuted = nextMuted) }
    }

    fun startQuiz(onlyQuestions: List<McqQuestion>? = null) {
        val exam = _state.value.selectedExam ?: return
        val chapterFilter = _state.value.selectedChapterFilter
        val baseQuestions = onlyQuestions ?: if (chapterFilter != null && exam.questions.any {
                it.chapter.equals(chapterFilter, ignoreCase = true)
            }
        ) {
            exam.questions.filter { it.chapter.equals(chapterFilter, ignoreCase = true) }
        } else {
            exam.questions
        }

        if (baseQuestions.isEmpty()) {
            _state.update { it.copy(errorMessage = application.getString(R.string.mcq_no_questions_to_start)) }
            return
        }

        val durationSec = exam.effectiveTimerSeconds.coerceAtLeast(30)
        timerJob?.cancel()
        _state.update {
            it.copy(
                phase = McqExamPhase.ACTIVE,
                activeQuestions = baseQuestions,
                currentQuestionIndex = 0,
                selectedAnswers = emptyMap(),
                revealedQuestionIds = emptySet(),
                totalDurationSeconds = durationSec,
                remainingSeconds = durationSec,
                elapsedSeconds = 0,
                isTimedOut = false,
                scratchTool = ScratchTool.NONE,
                isPaletteVisible = false
            )
        }
        startClock()
    }

    private fun startClock() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val snap = _state.value
                if (snap.phase != McqExamPhase.ACTIVE) break

                if (snap.mode == ExamMode.EXAM) {
                    val nextRemaining = (snap.remainingSeconds - 1).coerceAtLeast(0)
                    _state.update {
                        it.copy(
                            remainingSeconds = nextRemaining,
                            elapsedSeconds = it.elapsedSeconds + 1
                        )
                    }
                    if (nextRemaining == 0) {
                        finishQuiz(timedOut = true)
                        break
                    }
                } else {
                    _state.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
                }
            }
        }
    }

    fun selectAnswer(optionIndex: Int) {
        val snap = _state.value
        val question = snap.currentQuestion ?: return
        if (snap.mode == ExamMode.PRACTICE && question.id in snap.revealedQuestionIds) {
            return
        }

        val isCorrect = optionIndex == question.correctIndex
        if (snap.mode == ExamMode.PRACTICE) {
            if (isCorrect) {
                soundEngine.playCorrect()
            } else {
                soundEngine.playWrong()
            }
            _state.update {
                it.copy(
                    selectedAnswers = it.selectedAnswers + (question.id to optionIndex),
                    revealedQuestionIds = it.revealedQuestionIds + question.id
                )
            }
        } else {
            // Exam mode records answer cleanly without giving away the answer prematurely
            _state.update {
                it.copy(selectedAnswers = it.selectedAnswers + (question.id to optionIndex))
            }
        }
    }

    fun revealCurrentExplanationForTeaching() {
        val question = _state.value.currentQuestion ?: return
        val picked = _state.value.selectedAnswers[question.id]
        if (picked != null) {
            if (picked == question.correctIndex) soundEngine.playCorrect() else soundEngine.playWrong()
        }
        _state.update {
            it.copy(revealedQuestionIds = it.revealedQuestionIds + question.id)
        }
    }

    fun goToQuestion(index: Int) {
        _state.update {
            it.copy(
                currentQuestionIndex = index.coerceIn(0, (it.activeQuestions.size - 1).coerceAtLeast(0)),
                isPaletteVisible = false
            )
        }
    }

    fun nextQuestion() {
        val snap = _state.value
        if (snap.currentQuestionIndex < snap.activeQuestions.lastIndex) {
            _state.update { it.copy(currentQuestionIndex = it.currentQuestionIndex + 1) }
        } else {
            finishQuiz(timedOut = false)
        }
    }

    fun previousQuestion() {
        _state.update {
            it.copy(currentQuestionIndex = (it.currentQuestionIndex - 1).coerceAtLeast(0))
        }
    }

    fun setScratchTool(tool: ScratchTool) {
        _state.update {
            val next = if (it.scratchTool == tool) ScratchTool.NONE else tool
            it.copy(scratchTool = next)
        }
    }

    fun togglePalette() {
        _state.update { it.copy(isPaletteVisible = !it.isPaletteVisible) }
    }

    fun finishQuiz(timedOut: Boolean = false) {
        timerJob?.cancel()
        soundEngine.playFinish()
        _state.update {
            it.copy(
                phase = McqExamPhase.RESULT,
                isTimedOut = timedOut,
                scratchTool = ScratchTool.NONE,
                isPaletteVisible = false,
                showMistakesOnlyInReview = it.wrongCount > 0 || it.skippedCount > 0
            )
        }
    }

    fun retryMistakesOnly() {
        val snap = _state.value
        val mistakes = snap.activeQuestions.filter { q ->
            snap.selectedAnswers[q.id] != q.correctIndex
        }
        if (mistakes.isEmpty()) {
            startQuiz()
        } else {
            startQuiz(mistakes)
        }
    }

    fun returnToSetup() {
        timerJob?.cancel()
        _state.update {
            it.copy(
                phase = McqExamPhase.SETUP,
                scratchTool = ScratchTool.NONE,
                isPaletteVisible = false
            )
        }
    }

    fun setShowMistakesOnlyInReview(mistakesOnly: Boolean) {
        _state.update { it.copy(showMistakesOnlyInReview = mistakesOnly) }
    }

    fun showPasteDialog() {
        _state.update { it.copy(isPasteDialogVisible = true, pasteJsonError = null) }
    }

    fun hidePasteDialog() {
        _state.update { it.copy(isPasteDialogVisible = false, pasteJsonError = null) }
    }

    fun updatePasteJsonInput(raw: String) {
        _state.update { it.copy(pasteJsonInput = raw, pasteJsonError = null) }
    }

    fun importPastedJson() {
        val raw = _state.value.pasteJsonInput
        viewModelScope.launch {
            store.importJson(raw).onSuccess { imported ->
                val first = imported.firstOrNull()
                _state.update {
                    it.copy(
                        selectedExam = first ?: it.selectedExam,
                        isPasteDialogVisible = false,
                        pasteJsonInput = "",
                        pasteJsonError = null,
                        statusMessage = application.getString(
                            R.string.mcq_imported_exams_count,
                            imported.size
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
    }

    fun importJsonFromUri(uri: Uri) {
        viewModelScope.launch {
            val raw = runCatching {
                withContext(Dispatchers.IO) {
                    application.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: throw IllegalStateException("Unable to read selected file.")
                }
            }.getOrElse { err ->
                _state.update { it.copy(errorMessage = err.message) }
                return@launch
            }

            store.importJson(raw).onSuccess { imported ->
                _state.update {
                    it.copy(
                        selectedExam = imported.firstOrNull() ?: it.selectedExam,
                        statusMessage = application.getString(
                            R.string.mcq_imported_exams_count,
                            imported.size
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

    fun deleteExam(examId: String) {
        viewModelScope.launch {
            store.delete(examId)
            _state.update {
                it.copy(statusMessage = application.getString(R.string.mcq_exam_deleted))
            }
        }
    }

    fun clearMessages() {
        _state.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        soundEngine.release()
    }
}
