package com.rejowan.pdfreaderpro.presentation.screens.tools.mcqexam

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.data.local.McqExamStore
import com.rejowan.pdfreaderpro.data.local.StoredMascotPrefs
import com.rejowan.pdfreaderpro.domain.model.ExamMode
import com.rejowan.pdfreaderpro.domain.model.McqExamPaper
import com.rejowan.pdfreaderpro.domain.model.McqQuestion
import com.rejowan.pdfreaderpro.domain.model.buildQuizSessionQuestions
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

data class VoiceFeedbackBanner(
    val message: String,
    val isSuccess: Boolean = true,
    val id: Long = System.nanoTime()
)

data class McqExamState(
    val phase: McqExamPhase = McqExamPhase.SETUP,
    val allExams: List<McqExamPaper> = emptyList(),
    val selectedSubjectFilter: String? = null,
    val selectedChapterFilter: String? = null,
    val selectedExam: McqExamPaper? = null,
    val mode: ExamMode = ExamMode.PRACTICE,
    val isMuted: Boolean = false,
    val shuffleQuestions: Boolean = true,
    val shuffleOptions: Boolean = true,
    val requestedQuestionCount: Int = 0,
    val fontScale: Float = 1.0f,
    val showAllOptionsInMistakeReview: Boolean = false,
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
    val errorMessage: String? = null,
    val voiceControlEnabled: Boolean = false,
    val isVoiceMuted: Boolean = false,
    val voiceLanguageMode: VoiceLanguageMode = VoiceLanguageMode.AUTO,
    val readQuestionsAloud: Boolean = false,
    val voiceStatus: VoiceListenStatus = VoiceListenStatus.IDLE,
    val voicePartialText: String = "",
    val voiceFeedbackBanner: VoiceFeedbackBanner? = null,
    val isPendingSubmitConfirm: Boolean = false,
    val isSpeechServiceAvailable: Boolean = true,
    val manualSpeakTriggerId: Long = 0L,
    val mascotConfig: MascotConfig = MascotConfig(),
    val mascotMood: MascotMood = MascotMood.IDLE,
    val showHeroGreeting: Boolean = false,
    val isReviewFullscreen: Boolean = false,
    val isMascotPulling: Boolean = false,
    val resultVoiceBanner: VoiceFeedbackBanner? = null,
    val teacherAdviceText: String = "",
    val resultFxTriggerId: Long = 0L,
    val manualTeacherSpeakTriggerId: Long = 0L,
    val battleConfig: BattleConfig = BattleConfig(),
    val battlePlayers: List<BattlePlayer> = defaultBattlePlayers(2),
    val battleSubPhase: BattleSubPhase = BattleSubPhase.NONE,
    val battleActivePlayerIndex: Int = 0,
    val battleOriginalPlayerIndex: Int = 0,
    val battleIsChallengeTurn: Boolean = false,
    val battleLockedPrimaryOption: Int? = null,
    val battlePrimaryAnswerTimeMs: Long = 0L,
    val battlePrimaryRemainingSec: Int = 0,
    val battleTurnRemainingSeconds: Int = 0,
    val battleTurnStartedAtMs: Long = 0L,
    val battleLastPointsBanner: String? = null,
    val battleTurnRecords: List<BattleTurnRecord> = emptyList(),
    val battleEliminatedOptionIndices: Set<Int> = emptySet()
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

    val availableQuestionsForSelection: List<McqQuestion>
        get() {
            val exam = selectedExam ?: return emptyList()
            val chapter = selectedChapterFilter
            return if (chapter != null && exam.questions.any { it.chapter.equals(chapter, ignoreCase = true) }) {
                exam.questions.filter { it.chapter.equals(chapter, ignoreCase = true) }
            } else {
                exam.questions
            }
        }

    val availableQuestionCount: Int
        get() = availableQuestionsForSelection.size

    val effectiveQuestionCount: Int
        get() = if (availableQuestionCount <= 0) {
            0
        } else if (requestedQuestionCount <= 0) {
            availableQuestionCount
        } else {
            requestedQuestionCount.coerceIn(1, availableQuestionCount)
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

    val isBattleMode: Boolean
        get() = mode == ExamMode.BATTLE

    val activeBattlePlayer: BattlePlayer?
        get() = battlePlayers.getOrNull(battleActivePlayerIndex)

    val rankedBattlePlayers: List<BattlePlayer>
        get() = rankBattlePlayers(battlePlayers)

    val battleMaxQuestionsPerPlayer: Int
        get() {
            val players = battleConfig.playerCount.coerceIn(2, 4)
            return (availableQuestionCount / players).coerceAtLeast(1)
        }

    val battleEffectiveQuestionsPerPlayer: Int
        get() {
            val max = battleMaxQuestionsPerPlayer
            return battleConfig.questionsPerPlayer.coerceIn(1, max)
        }

    val battleTotalQuestions: Int
        get() = battleConfig.playerCount.coerceIn(2, 4) * battleEffectiveQuestionsPerPlayer
}

class McqExamViewModel(
    private val store: McqExamStore,
    private val soundEngine: QuizSoundEngine,
    private val application: Application
) : ViewModel() {

    private val _state = MutableStateFlow(McqExamState())
    val state: StateFlow<McqExamState> = _state.asStateFlow()

    private var timerJob: Job? = null
    private var voiceBannerJob: Job? = null
    private var resultBannerJob: Job? = null
    private var submitConfirmJob: Job? = null
    private var mascotMoodJob: Job? = null
    private var heroGreetingJob: Job? = null
    private var mascotPullJob: Job? = null
    private var idleWatchJob: Job? = null
    private var battleHandoffJob: Job? = null
    private var resultAudioHandledExternally: Boolean = false

    fun setResultAudioHandledExternally(handled: Boolean) {
        resultAudioHandledExternally = handled
    }

    fun playResultFallbackTone(isPositive: Boolean) {
        if (_state.value.isMuted) return
        if (isPositive) {
            soundEngine.playCelebration()
        } else {
            soundEngine.playSadIceTone()
        }
    }

    init {
        val savedMascot = runCatching { store.loadMascotPrefs() }.getOrNull()
        if (savedMascot != null) {
            val loadedGender = MascotGender.fromName(savedMascot.gender)
            _state.update {
                it.copy(
                    mascotConfig = MascotConfig(
                        gender = loadedGender,
                        palette = MascotPalette.fromKey(savedMascot.palette),
                        studentName = savedMascot.studentName,
                        customGreeting = savedMascot.customGreeting
                    )
                )
            }
        }
        viewModelScope.launch {
            store.exams.collect { list ->
                _state.update { current ->
                    val updatedSelection = current.selectedExam?.let { prev ->
                        list.firstOrNull { it.id == prev.id }
                    } ?: list.firstOrNull()
                    val poolSize = updatedSelection?.let { exam ->
                        val ch = current.selectedChapterFilter
                        if (ch != null && exam.questions.any { it.chapter.equals(ch, ignoreCase = true) }) {
                            exam.questions.count { it.chapter.equals(ch, ignoreCase = true) }
                        } else {
                            exam.questions.size
                        }
                    } ?: 0
                    val nextCount = if (current.selectedExam?.id != updatedSelection?.id || current.requestedQuestionCount <= 0) {
                        poolSize
                    } else {
                        current.requestedQuestionCount.coerceIn(1, poolSize.coerceAtLeast(1))
                    }
                    current.copy(
                        allExams = list,
                        selectedExam = updatedSelection,
                        requestedQuestionCount = nextCount
                    )
                }
            }
        }
    }

    fun selectExamByIdIfPresent(examId: String?) {
        if (examId.isNullOrBlank()) return
        val match = store.getById(examId) ?: return
        _state.update {
            it.copy(
                selectedExam = match,
                requestedQuestionCount = match.questions.size
            )
        }
    }

    fun selectExam(exam: McqExamPaper) {
        _state.update {
            val ch = it.selectedChapterFilter
            val poolSize = if (ch != null && exam.questions.any { q -> q.chapter.equals(ch, ignoreCase = true) }) {
                exam.questions.count { q -> q.chapter.equals(ch, ignoreCase = true) }
            } else {
                exam.questions.size
            }
            it.copy(
                selectedExam = exam,
                requestedQuestionCount = poolSize
            )
        }
    }

    fun setSubjectFilter(subject: String?) {
        _state.update { current ->
            val temp = current.copy(
                selectedSubjectFilter = subject,
                selectedChapterFilter = null
            )
            val nextSelection = if (temp.selectedExam != null && temp.filteredExams.any { it.id == temp.selectedExam.id }) {
                temp.selectedExam
            } else {
                temp.filteredExams.firstOrNull()
            }
            temp.copy(
                selectedExam = nextSelection,
                requestedQuestionCount = nextSelection?.questions?.size ?: 0
            )
        }
    }

    fun setChapterFilter(chapter: String?) {
        _state.update { current ->
            val temp = current.copy(selectedChapterFilter = chapter)
            val nextSelection = if (temp.selectedExam != null && temp.filteredExams.any { it.id == temp.selectedExam.id }) {
                temp.selectedExam
            } else {
                temp.filteredExams.firstOrNull()
            }
            val poolSize = nextSelection?.let { exam ->
                if (chapter != null && exam.questions.any { it.chapter.equals(chapter, ignoreCase = true) }) {
                    exam.questions.count { it.chapter.equals(chapter, ignoreCase = true) }
                } else {
                    exam.questions.size
                }
            } ?: 0
            temp.copy(
                selectedExam = nextSelection,
                requestedQuestionCount = poolSize
            )
        }
    }

    fun setMode(mode: ExamMode) {
        _state.update { it.copy(mode = mode) }
    }

    // --- Battle Mode setup mutators ---
    fun setBattlePlayerCount(count: Int) {
        val safeCount = count.coerceIn(2, 4)
        _state.update { current ->
            val existing = current.battlePlayers
            val updatedPlayers = (0 until safeCount).map { idx ->
                existing.getOrNull(idx) ?: BattlePlayer(
                    id = "p_${idx + 1}",
                    name = defaultBattlePlayerName(idx),
                    mascotGender = MascotGender.entries[(idx + 2) % MascotGender.entries.size],
                    paletteIndex = idx
                )
            }
            val newMax = (current.availableQuestionCount / safeCount).coerceAtLeast(1)
            current.copy(
                battleConfig = current.battleConfig.copy(
                    playerCount = safeCount,
                    questionsPerPlayer = current.battleConfig.questionsPerPlayer.coerceIn(1, newMax)
                ),
                battlePlayers = updatedPlayers
            )
        }
    }

    fun updateBattlePlayerName(index: Int, name: String) {
        _state.update { current ->
            if (index !in current.battlePlayers.indices) return@update current
            val updated = current.battlePlayers.toMutableList()
            updated[index] = updated[index].copy(name = name.take(24))
            current.copy(battlePlayers = updated)
        }
    }

    fun updateBattlePlayerMascot(index: Int, gender: MascotGender) {
        _state.update { current ->
            if (index !in current.battlePlayers.indices) return@update current
            val updated = current.battlePlayers.toMutableList()
            updated[index] = updated[index].copy(mascotGender = gender)
            current.copy(battlePlayers = updated)
        }
    }

    fun updateBattlePlayerPalette(index: Int, paletteIndex: Int) {
        _state.update { current ->
            if (index !in current.battlePlayers.indices) return@update current
            val updated = current.battlePlayers.toMutableList()
            updated[index] = updated[index].copy(paletteIndex = paletteIndex.mod(battleTeamPalettes.size))
            current.copy(battlePlayers = updated)
        }
    }

    fun setBattleQuestionsPerPlayer(count: Int) {
        _state.update { current ->
            val max = current.battleMaxQuestionsPerPlayer
            current.copy(
                battleConfig = current.battleConfig.copy(
                    questionsPerPlayer = count.coerceIn(1, max)
                )
            )
        }
    }

    fun setBattleTurnTimerSeconds(seconds: Int) {
        _state.update { current ->
            current.copy(
                battleConfig = current.battleConfig.copy(
                    turnTimerSeconds = seconds.coerceAtLeast(0)
                )
            )
        }
    }

    fun setBattleSpeedBonus(enabled: Boolean) {
        _state.update { current ->
            current.copy(battleConfig = current.battleConfig.copy(enableSpeedBonus = enabled))
        }
    }

    fun setBattleNegativeMarking(enabled: Boolean) {
        _state.update { current ->
            current.copy(battleConfig = current.battleConfig.copy(enableNegativeMarking = enabled))
        }
    }

    fun setBattleChallengeMode(enabled: Boolean) {
        _state.update { current ->
            current.copy(battleConfig = current.battleConfig.copy(enableChallengeMode = enabled))
        }
    }

    fun setBattleChallengePenalty(points: Int) {
        val safe = if (points >= 20) 20 else 10
        _state.update { current ->
            current.copy(battleConfig = current.battleConfig.copy(challengePenaltyPoints = safe))
        }
    }

    fun acceptBattleChallenge(challengerIndex: Int) {
        battleHandoffJob?.cancel()
        val snap = _state.value
        if (snap.mode != ExamMode.BATTLE || snap.phase != McqExamPhase.ACTIVE) return
        if (snap.battleSubPhase != BattleSubPhase.CHALLENGE_DECISION) return
        if (challengerIndex !in snap.battlePlayers.indices || challengerIndex == snap.battleOriginalPlayerIndex) return
        val challenger = snap.battlePlayers[challengerIndex]
        _state.update {
            it.copy(
                battleActivePlayerIndex = challengerIndex,
                battleIsChallengeTurn = true,
                battleSubPhase = BattleSubPhase.QUESTION_ACTIVE,
                battleTurnRemainingSeconds = it.battleConfig.turnTimerSeconds,
                battleTurnStartedAtMs = System.currentTimeMillis(),
                battleLastPointsBanner = "চ্যালেঞ্জ: ${challenger.displayName}! (+২০ / −${it.battleConfig.challengePenaltyPoints})",
                mascotMood = MascotMood.THINKING
            )
        }
        startIdleWatchTimer()
    }

    fun declineBattleChallenge() {
        battleHandoffJob?.cancel()
        val snap = _state.value
        if (snap.mode != ExamMode.BATTLE || snap.phase != McqExamPhase.ACTIVE) return
        if (snap.battleSubPhase != BattleSubPhase.CHALLENGE_DECISION) return
        resolveBattleRound(challengerIdx = null, challengerOption = null, challengerElapsedMs = 0L)
    }

    fun dismissBattleHandoff() {
        battleHandoffJob?.cancel()
        val snap = _state.value
        if (snap.mode != ExamMode.BATTLE || snap.phase != McqExamPhase.ACTIVE) return
        if (snap.battleSubPhase != BattleSubPhase.HANDOFF) return
        _state.update {
            it.copy(
                battleSubPhase = BattleSubPhase.QUESTION_ACTIVE,
                battleTurnStartedAtMs = System.currentTimeMillis(),
                battleTurnRemainingSeconds = it.battleConfig.turnTimerSeconds
            )
        }
        startIdleWatchTimer()
    }

    fun startBattle() {
        val snap = _state.value
        val pool = snap.availableQuestionsForSelection
        val playerCount = snap.battleConfig.playerCount.coerceIn(2, 4)
        if (pool.size < playerCount) {
            _state.update {
                it.copy(errorMessage = "ব্যাটেল মোডের জন্য কমপক্ষে $playerCount টি প্রশ্ন প্রয়োজন।")
            }
            return
        }
        val perPlayer = snap.battleEffectiveQuestionsPerPlayer
        val totalNeeded = (playerCount * perPlayer).coerceAtMost(pool.size)
        val sessionQuestions = buildQuizSessionQuestions(
            pool = pool,
            shuffleQuestions = true,
            shuffleOptions = snap.shuffleOptions,
            maxCount = totalNeeded
        )
        val resetPlayers = snap.battlePlayers.take(playerCount).mapIndexed { idx, p ->
            p.copy(
                id = "p_${idx + 1}",
                name = p.name.trim().ifBlank { defaultBattlePlayerName(idx) },
                score = 0,
                correctCount = 0,
                wrongCount = 0,
                skippedCount = 0,
                challengeWinCount = 0,
                currentStreak = 0,
                bestStreak = 0,
                totalAnswerTimeMs = 0L,
                answeredTurns = 0
            )
        }

        timerJob?.cancel()
        submitConfirmJob?.cancel()
        mascotMoodJob?.cancel()
        heroGreetingJob?.cancel()
        mascotPullJob?.cancel()
        battleHandoffJob?.cancel()
        cancelIdleWatchTimer()

        _state.update {
            it.copy(
                phase = McqExamPhase.ACTIVE,
                mode = ExamMode.BATTLE,
                activeQuestions = sessionQuestions,
                currentQuestionIndex = 0,
                selectedAnswers = emptyMap(),
                revealedQuestionIds = emptySet(),
                showAllOptionsInMistakeReview = false,
                totalDurationSeconds = it.battleConfig.turnTimerSeconds,
                remainingSeconds = it.battleConfig.turnTimerSeconds,
                elapsedSeconds = 0,
                isTimedOut = false,
                scratchTool = ScratchTool.NONE,
                isPaletteVisible = false,
                isPendingSubmitConfirm = false,
                voicePartialText = "",
                voiceFeedbackBanner = null,
                mascotMood = MascotMood.HERO_ENTRY,
                showHeroGreeting = false,
                isReviewFullscreen = false,
                isMascotPulling = false,
                resultVoiceBanner = null,
                teacherAdviceText = "",
                battlePlayers = resetPlayers,
                battleSubPhase = BattleSubPhase.HANDOFF,
                battleActivePlayerIndex = 0,
                battleOriginalPlayerIndex = 0,
                battleIsChallengeTurn = false,
                battleLockedPrimaryOption = null,
                battlePrimaryAnswerTimeMs = 0L,
                battlePrimaryRemainingSec = it.battleConfig.turnTimerSeconds,
                battleTurnRemainingSeconds = it.battleConfig.turnTimerSeconds,
                battleTurnStartedAtMs = 0L,
                battleLastPointsBanner = null,
                battleTurnRecords = emptyList(),
                battleEliminatedOptionIndices = emptySet()
            )
        }
        scheduleBattleHandoffAutoDismiss(1600L)
        startClock()
    }

    fun rematchBattle() {
        startBattle()
    }

    private fun scheduleBattleHandoffAutoDismiss(delayMs: Long) {
        battleHandoffJob?.cancel()
        battleHandoffJob = viewModelScope.launch {
            delay(delayMs)
            dismissBattleHandoff()
        }
    }

    fun setShuffleQuestions(enabled: Boolean) {
        _state.update { it.copy(shuffleQuestions = enabled) }
    }

    fun setShuffleOptions(enabled: Boolean) {
        _state.update { it.copy(shuffleOptions = enabled) }
    }

    fun setRequestedQuestionCount(count: Int) {
        _state.update { current ->
            val max = current.availableQuestionCount.coerceAtLeast(1)
            current.copy(requestedQuestionCount = count.coerceIn(1, max))
        }
    }

    fun setFontScale(scale: Float) {
        _state.update { it.copy(fontScale = scale.coerceIn(0.75f, 1.40f)) }
    }

    fun toggleShowAllOptionsInMistakeReview() {
        _state.update { it.copy(showAllOptionsInMistakeReview = !it.showAllOptionsInMistakeReview) }
    }

    fun toggleMute() {
        val nextMuted = !_state.value.isMuted
        soundEngine.isMuted = nextMuted
        _state.update { it.copy(isMuted = nextMuted) }
    }

    fun setMascotGender(gender: MascotGender) {
        updateMascotConfig { it.copy(gender = gender) }
    }

    fun setMascotPalette(palette: MascotPalette) {
        updateMascotConfig { it.copy(palette = palette) }
    }

    fun setMascotStudentName(name: String) {
        updateMascotConfig { it.copy(studentName = name.take(32)) }
    }

    fun setMascotCustomGreeting(greeting: String) {
        updateMascotConfig { it.copy(customGreeting = greeting.take(80)) }
    }

    private fun updateMascotConfig(transform: (MascotConfig) -> MascotConfig) {
        val updated = transform(_state.value.mascotConfig)
        _state.update { it.copy(mascotConfig = updated) }
        runCatching {
            store.saveMascotPrefs(
                StoredMascotPrefs(
                    gender = updated.gender.name,
                    palette = updated.palette.key,
                    studentName = updated.studentName,
                    customGreeting = updated.customGreeting
                )
            )
        }
    }

    fun dismissHeroGreeting() {
        heroGreetingJob?.cancel()
        _state.update {
            it.copy(
                showHeroGreeting = false,
                mascotMood = if (it.mascotMood == MascotMood.HERO_ENTRY) MascotMood.IDLE else it.mascotMood
            )
        }
        startIdleWatchTimer()
    }

    fun replayTeacherAdvice() {
        _state.update { it.copy(manualTeacherSpeakTriggerId = it.manualTeacherSpeakTriggerId + 1L) }
    }

    private fun startIdleWatchTimer() {
        idleWatchJob?.cancel()
        idleWatchJob = viewModelScope.launch {
            delay(12_000L)
            _state.update { current ->
                val q = current.currentQuestion
                val unanswered = q != null && q.id !in current.selectedAnswers
                val canInterrupt = current.mascotMood == MascotMood.IDLE ||
                    current.mascotMood == MascotMood.THINKING
                if (current.phase == McqExamPhase.ACTIVE &&
                    !current.showHeroGreeting &&
                    unanswered &&
                    canInterrupt
                ) {
                    current.copy(mascotMood = MascotMood.CHECK_WATCH)
                } else {
                    current
                }
            }
        }
    }

    private fun cancelIdleWatchTimer() {
        idleWatchJob?.cancel()
        idleWatchJob = null
    }

    fun toggleReviewFullscreen() {
        setReviewFullscreen(!_state.value.isReviewFullscreen)
    }

    fun setReviewFullscreen(fullscreen: Boolean) {
        if (_state.value.isReviewFullscreen == fullscreen) return
        mascotPullJob?.cancel()
        _state.update {
            it.copy(
                isReviewFullscreen = fullscreen,
                isMascotPulling = fullscreen
            )
        }
        if (fullscreen) {
            mascotPullJob = viewModelScope.launch {
                delay(780L)
                _state.update { it.copy(isMascotPulling = false) }
            }
        }
    }

    fun onResultVoiceHypotheses(hypotheses: List<String>) {
        val snap = _state.value
        if (snap.phase != McqExamPhase.RESULT) return
        when (McqVoiceCommandParser.parseResultHypotheses(hypotheses)) {
            McqResultVoiceCommand.RetryMistakes -> {
                showResultBanner(application.getString(R.string.mcq_result_voice_retry), isSuccess = true)
                retryMistakesOnly()
            }
            McqResultVoiceCommand.RetakeFullExam -> {
                showResultBanner(application.getString(R.string.mcq_result_voice_retake), isSuccess = true)
                startQuiz()
            }
            McqResultVoiceCommand.ExpandFullscreenReview -> {
                setReviewFullscreen(true)
                showResultBanner(application.getString(R.string.mcq_result_voice_expand), isSuccess = true)
            }
            McqResultVoiceCommand.ExitFullscreenReview -> {
                setReviewFullscreen(false)
                showResultBanner(application.getString(R.string.mcq_result_voice_restore), isSuccess = true)
            }
            McqResultVoiceCommand.ToggleFullscreenReview -> toggleReviewFullscreen()
            McqResultVoiceCommand.BackToHub -> {
                showResultBanner(application.getString(R.string.mcq_result_voice_hub), isSuccess = true)
                returnToSetup()
            }
            null -> Unit
        }
    }

    private fun showResultBanner(message: String, isSuccess: Boolean) {
        val banner = VoiceFeedbackBanner(message = message, isSuccess = isSuccess)
        _state.update { it.copy(resultVoiceBanner = banner) }
        resultBannerJob?.cancel()
        resultBannerJob = viewModelScope.launch {
            delay(2200L)
            _state.update { current ->
                if (current.resultVoiceBanner?.id == banner.id) {
                    current.copy(resultVoiceBanner = null)
                } else {
                    current
                }
            }
        }
    }

    fun setVoiceControlEnabled(enabled: Boolean) {
        _state.update {
            it.copy(
                voiceControlEnabled = enabled,
                isVoiceMuted = if (enabled) false else it.isVoiceMuted,
                voicePartialText = if (enabled) it.voicePartialText else "",
                voiceStatus = if (!enabled) VoiceListenStatus.IDLE else it.voiceStatus
            )
        }
    }

    fun toggleVoiceMute() {
        _state.update { current ->
            if (!current.voiceControlEnabled) {
                current.copy(voiceControlEnabled = true, isVoiceMuted = false)
            } else {
                val nextMuted = !current.isVoiceMuted
                current.copy(
                    isVoiceMuted = nextMuted,
                    voicePartialText = if (nextMuted) "" else current.voicePartialText
                )
            }
        }
    }

    fun setVoiceLanguageMode(mode: VoiceLanguageMode) {
        _state.update { it.copy(voiceLanguageMode = mode) }
    }

    fun cycleVoiceLanguageMode() {
        val next = when (_state.value.voiceLanguageMode) {
            VoiceLanguageMode.AUTO -> VoiceLanguageMode.ENGLISH
            VoiceLanguageMode.ENGLISH -> VoiceLanguageMode.BENGALI
            VoiceLanguageMode.BENGALI -> VoiceLanguageMode.AUTO
        }
        setVoiceLanguageMode(next)
    }

    fun setReadQuestionsAloud(enabled: Boolean) {
        _state.update {
            it.copy(
                readQuestionsAloud = enabled,
                manualSpeakTriggerId = if (enabled && it.phase == McqExamPhase.ACTIVE) {
                    it.manualSpeakTriggerId + 1L
                } else {
                    it.manualSpeakTriggerId
                }
            )
        }
    }

    fun toggleReadQuestionsAloud() {
        setReadQuestionsAloud(!_state.value.readQuestionsAloud)
    }

    fun triggerSpeakCurrentQuestion() {
        _state.update { it.copy(manualSpeakTriggerId = it.manualSpeakTriggerId + 1L) }
    }

    fun updateVoiceServiceAvailability(available: Boolean) {
        _state.update { it.copy(isSpeechServiceAvailable = available) }
    }

    fun updateVoiceUiStatus(status: VoiceListenStatus, partialText: String) {
        _state.update { current ->
            current.copy(
                voiceStatus = status,
                voicePartialText = partialText
            )
        }
    }

    fun clearCurrentAnswer(): Boolean {
        val snap = _state.value
        val question = snap.currentQuestion ?: return false
        if (snap.mode == ExamMode.PRACTICE && question.id in snap.revealedQuestionIds) {
            return false
        }
        if (question.id !in snap.selectedAnswers) {
            return false
        }
        _state.update {
            it.copy(
                selectedAnswers = it.selectedAnswers - question.id,
                isPendingSubmitConfirm = false
            )
        }
        return true
    }

    fun requestVoiceSubmit() {
        val snap = _state.value
        if (snap.phase != McqExamPhase.ACTIVE) return
        if (snap.mode == ExamMode.PRACTICE || snap.isPendingSubmitConfirm) {
            submitConfirmJob?.cancel()
            finishQuiz(timedOut = false)
        } else {
            _state.update { it.copy(isPendingSubmitConfirm = true) }
            submitConfirmJob?.cancel()
            submitConfirmJob = viewModelScope.launch {
                delay(6500L)
                _state.update { it.copy(isPendingSubmitConfirm = false) }
            }
        }
    }

    fun confirmVoiceSubmit() {
        submitConfirmJob?.cancel()
        finishQuiz(timedOut = false)
    }

    fun cancelVoiceSubmit() {
        submitConfirmJob?.cancel()
        _state.update { it.copy(isPendingSubmitConfirm = false) }
        showVoiceBanner(application.getString(R.string.mcq_voice_submit_cancelled), isSuccess = false)
    }

    fun onVoiceHypotheses(hypotheses: List<String>) {
        val snap = _state.value
        if (snap.phase != McqExamPhase.ACTIVE) return
        val match = McqVoiceCommandParser.parseHypotheses(
            hypotheses = hypotheses,
            currentQuestion = snap.currentQuestion,
            isPendingSubmitConfirm = snap.isPendingSubmitConfirm
        )
        if (match == null) {
            val heard = hypotheses.firstOrNull().orEmpty().trim().take(36)
            if (heard.isNotBlank()) {
                showVoiceBanner(
                    application.getString(R.string.mcq_voice_feedback_unrecognized, heard),
                    isSuccess = false
                )
            }
            return
        }

        _state.update { it.copy(voicePartialText = "") }

        when (val cmd = match.command) {
            is McqVoiceCommand.SelectOption -> {
                val question = snap.currentQuestion ?: return
                if (snap.mode == ExamMode.PRACTICE && question.id in snap.revealedQuestionIds) {
                    showVoiceBanner(
                        application.getString(R.string.mcq_voice_feedback_locked_practice),
                        isSuccess = false
                    )
                } else {
                    selectAnswer(cmd.optionIndex)
                    val letter = listOf("A", "B", "C", "D").getOrElse(cmd.optionIndex) {
                        "${cmd.optionIndex + 1}"
                    }
                    showVoiceBanner(
                        application.getString(R.string.mcq_voice_feedback_selected, letter),
                        isSuccess = true
                    )
                }
            }
            McqVoiceCommand.NextQuestion -> {
                nextQuestion()
                showVoiceBanner(application.getString(R.string.mcq_voice_feedback_next), isSuccess = true)
            }
            McqVoiceCommand.PreviousQuestion -> {
                previousQuestion()
                showVoiceBanner(application.getString(R.string.mcq_voice_feedback_prev), isSuccess = true)
            }
            McqVoiceCommand.ClearAnswer -> {
                if (clearCurrentAnswer()) {
                    showVoiceBanner(application.getString(R.string.mcq_voice_feedback_cleared), isSuccess = true)
                } else {
                    showVoiceBanner(
                        application.getString(R.string.mcq_voice_feedback_locked_practice),
                        isSuccess = false
                    )
                }
            }
            McqVoiceCommand.SubmitExam -> requestVoiceSubmit()
            McqVoiceCommand.ConfirmSubmit -> confirmVoiceSubmit()
            McqVoiceCommand.CancelSubmit -> cancelVoiceSubmit()
            McqVoiceCommand.RepeatQuestion -> {
                triggerSpeakCurrentQuestion()
                showVoiceBanner(application.getString(R.string.mcq_voice_feedback_repeat), isSuccess = true)
            }
        }
    }

    private fun showVoiceBanner(message: String, isSuccess: Boolean) {
        val banner = VoiceFeedbackBanner(message = message, isSuccess = isSuccess)
        _state.update { it.copy(voiceFeedbackBanner = banner) }
        voiceBannerJob?.cancel()
        voiceBannerJob = viewModelScope.launch {
            delay(2500L)
            _state.update { current ->
                if (current.voiceFeedbackBanner?.id == banner.id) {
                    current.copy(voiceFeedbackBanner = null)
                } else {
                    current
                }
            }
        }
    }

    fun startQuiz(onlyQuestions: List<McqQuestion>? = null) {
        val snap = _state.value
        if (onlyQuestions == null && snap.mode == ExamMode.BATTLE) {
            startBattle()
            return
        }
        val exam = snap.selectedExam ?: return
        val pool = onlyQuestions ?: snap.availableQuestionsForSelection

        if (pool.isEmpty()) {
            _state.update { it.copy(errorMessage = application.getString(R.string.mcq_no_questions_to_start)) }
            return
        }

        val targetCount = if (onlyQuestions != null) {
            pool.size
        } else {
            snap.effectiveQuestionCount.coerceIn(1, pool.size)
        }

        val sessionQuestions = buildQuizSessionQuestions(
            pool = pool,
            shuffleQuestions = snap.shuffleQuestions,
            shuffleOptions = snap.shuffleOptions,
            maxCount = targetCount
        )

        val durationSec = exam.effectiveTimerSeconds.coerceAtLeast(30)
        timerJob?.cancel()
        submitConfirmJob?.cancel()
        mascotMoodJob?.cancel()
        heroGreetingJob?.cancel()
        mascotPullJob?.cancel()
        cancelIdleWatchTimer()
        _state.update {
            it.copy(
                phase = McqExamPhase.ACTIVE,
                activeQuestions = sessionQuestions,
                currentQuestionIndex = 0,
                selectedAnswers = emptyMap(),
                revealedQuestionIds = emptySet(),
                showAllOptionsInMistakeReview = false,
                totalDurationSeconds = durationSec,
                remainingSeconds = durationSec,
                elapsedSeconds = 0,
                isTimedOut = false,
                scratchTool = ScratchTool.NONE,
                isPaletteVisible = false,
                isPendingSubmitConfirm = false,
                voicePartialText = "",
                voiceFeedbackBanner = null,
                mascotMood = MascotMood.HERO_ENTRY,
                showHeroGreeting = true,
                isReviewFullscreen = false,
                isMascotPulling = false,
                resultVoiceBanner = null,
                teacherAdviceText = ""
            )
        }
        heroGreetingJob = viewModelScope.launch {
            delay(3600L)
            var dismissed = false
            _state.update { current ->
                if (current.showHeroGreeting) {
                    dismissed = true
                    current.copy(
                        showHeroGreeting = false,
                        mascotMood = if (current.mascotMood == MascotMood.HERO_ENTRY) MascotMood.IDLE else current.mascotMood
                    )
                } else {
                    current
                }
            }
            if (dismissed) startIdleWatchTimer()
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

                if (snap.mode == ExamMode.BATTLE) {
                    if (snap.battleSubPhase == BattleSubPhase.QUESTION_ACTIVE && snap.battleConfig.turnTimerSeconds > 0) {
                        val nextTurnRem = (snap.battleTurnRemainingSeconds - 1).coerceAtLeast(0)
                        _state.update {
                            it.copy(
                                battleTurnRemainingSeconds = nextTurnRem,
                                elapsedSeconds = it.elapsedSeconds + 1
                            )
                        }
                        if (nextTurnRem == 0) {
                            handleBattleTurnTimeout()
                        }
                    } else {
                        _state.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
                    }
                } else if (snap.mode == ExamMode.EXAM) {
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

    private fun handleBattleTurnTimeout() {
        val snap = _state.value
        val question = snap.currentQuestion ?: return
        val isChallenge = snap.battleIsChallengeTurn
        val elapsedMs = if (snap.battleTurnStartedAtMs > 0L) {
            (System.currentTimeMillis() - snap.battleTurnStartedAtMs).coerceAtLeast(0L)
        } else {
            snap.battleConfig.turnTimerSeconds * 1000L
        }

        if (isChallenge) {
            // Challenger ran out of time: resolve primary player's locked answer without penalizing challenger
            resolveBattleRound(challengerIdx = null, challengerOption = null, challengerElapsedMs = 0L, extraBanner = "চ্যালেঞ্জারের সময় শেষ! ")
            return
        }

        soundEngine.playWrong()
        val playerIdx = snap.battleActivePlayerIndex
        val player = snap.battlePlayers.getOrNull(playerIdx) ?: return
        val updatedPlayers = snap.battlePlayers.toMutableList()
        updatedPlayers[playerIdx] = player.copy(
            skippedCount = player.skippedCount + 1,
            currentStreak = 0,
            totalAnswerTimeMs = player.totalAnswerTimeMs + elapsedMs,
            answeredTurns = player.answeredTurns + 1
        )
        val record = BattleTurnRecord(
            questionIndex = snap.currentQuestionIndex,
            questionText = question.question,
            options = question.options,
            correctIndex = question.correctIndex,
            explanation = question.explanation,
            playerId = player.id,
            playerName = player.displayName,
            playerColor = player.palette.primary,
            selectedOption = null,
            isCorrect = false,
            isChallengeAttempt = false,
            pointsDelta = 0,
            answerTimeMs = elapsedMs
        )
        _state.update {
            it.copy(
                battlePlayers = updatedPlayers,
                battleTurnRecords = it.battleTurnRecords + record,
                revealedQuestionIds = it.revealedQuestionIds + question.id,
                battleSubPhase = BattleSubPhase.ANSWER_FEEDBACK,
                battleLastPointsBanner = "সময় শেষ! (${player.displayName})",
                mascotMood = MascotMood.SAD_POUT
            )
        }
        triggerAnswerEmotion(isCorrect = false)
    }

    fun selectAnswer(optionIndex: Int) {
        val snap = _state.value
        val question = snap.currentQuestion ?: return
        if (snap.mode == ExamMode.BATTLE) {
            handleBattleSelectAnswer(optionIndex)
            return
        }
        if (snap.mode == ExamMode.PRACTICE && question.id in snap.revealedQuestionIds) {
            return
        }

        val isCorrect = optionIndex == question.correctIndex
        cancelIdleWatchTimer()
        if (snap.mode == ExamMode.PRACTICE) {
            if (isCorrect) {
                soundEngine.playCorrect()
            } else {
                soundEngine.playWrong()
            }
            _state.update {
                it.copy(
                    selectedAnswers = it.selectedAnswers + (question.id to optionIndex),
                    revealedQuestionIds = it.revealedQuestionIds + question.id,
                    showAllOptionsInMistakeReview = false,
                    isPendingSubmitConfirm = false,
                    showHeroGreeting = false
                )
            }
            triggerAnswerEmotion(isCorrect = isCorrect)
        } else {
            // Exam mode records answer cleanly without giving away the answer prematurely
            _state.update {
                it.copy(
                    selectedAnswers = it.selectedAnswers + (question.id to optionIndex),
                    isPendingSubmitConfirm = false,
                    showHeroGreeting = false,
                    mascotMood = MascotMood.THINKING
                )
            }
        }
    }

    private fun handleBattleSelectAnswer(optionIndex: Int) {
        val snap = _state.value
        val question = snap.currentQuestion ?: return
        if (snap.battleSubPhase != BattleSubPhase.QUESTION_ACTIVE) return

        val elapsedMs = if (snap.battleTurnStartedAtMs > 0L) {
            (System.currentTimeMillis() - snap.battleTurnStartedAtMs).coerceAtLeast(250L)
        } else {
            1000L
        }

        if (!snap.battleIsChallengeTurn) {
            // PRIMARY TURN (Exam-style blind lock: do NOT reveal right/wrong yet!)
            cancelIdleWatchTimer()
            val primaryPlayer = snap.battlePlayers.getOrNull(snap.battleOriginalPlayerIndex) ?: return
            val canOfferChallenge = snap.battleConfig.enableChallengeMode && snap.battlePlayers.size >= 2
            if (canOfferChallenge) {
                val letter = listOf("A", "B", "C", "D").getOrElse(optionIndex) { "${optionIndex + 1}" }
                _state.update {
                    it.copy(
                        battleLockedPrimaryOption = optionIndex,
                        battlePrimaryAnswerTimeMs = elapsedMs,
                        battlePrimaryRemainingSec = it.battleTurnRemainingSeconds,
                        battleSubPhase = BattleSubPhase.CHALLENGE_DECISION,
                        battleLastPointsBanner = "${primaryPlayer.displayName} অপশন $letter লক করেছেন — চ্যালেঞ্জ করবেন?",
                        isPendingSubmitConfirm = false,
                        mascotMood = MascotMood.THINKING
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        battleLockedPrimaryOption = optionIndex,
                        battlePrimaryAnswerTimeMs = elapsedMs,
                        battlePrimaryRemainingSec = it.battleTurnRemainingSeconds
                    )
                }
                resolveBattleRound(challengerIdx = null, challengerOption = null, challengerElapsedMs = 0L)
            }
        } else {
            // CHALLENGE TURN: Challenger MUST pick a different option from primary player's locked choice!
            if (optionIndex == snap.battleLockedPrimaryOption) return
            cancelIdleWatchTimer()
            resolveBattleRound(
                challengerIdx = snap.battleActivePlayerIndex,
                challengerOption = optionIndex,
                challengerElapsedMs = elapsedMs
            )
        }
    }

    private fun resolveBattleRound(
        challengerIdx: Int?,
        challengerOption: Int?,
        challengerElapsedMs: Long,
        extraBanner: String = ""
    ) {
        val snap = _state.value
        val question = snap.currentQuestion ?: return
        val primaryIdx = snap.battleOriginalPlayerIndex
        val primaryOption = snap.battleLockedPrimaryOption ?: return
        val primaryPlayer = snap.battlePlayers.getOrNull(primaryIdx) ?: return

        val updatedPlayers = snap.battlePlayers.toMutableList()
        val newRecords = mutableListOf<BattleTurnRecord>()

        // 1) Score Primary player
        val primaryCorrect = primaryOption == question.correctIndex
        val primaryDelta = if (primaryCorrect) {
            calculateBattleCorrectPoints(
                isChallenge = false,
                enableSpeedBonus = snap.battleConfig.enableSpeedBonus,
                turnTimerSeconds = snap.battleConfig.turnTimerSeconds,
                remainingTurnSeconds = snap.battlePrimaryRemainingSec
            )
        } else {
            calculateBattleWrongPoints(
                isChallenge = false,
                enableNegativeMarking = snap.battleConfig.enableNegativeMarking,
                challengePenaltyPoints = snap.battleConfig.challengePenaltyPoints
            )
        }
        val pNewStreak = if (primaryCorrect) primaryPlayer.currentStreak + 1 else 0
        updatedPlayers[primaryIdx] = primaryPlayer.copy(
            score = primaryPlayer.score + primaryDelta,
            correctCount = primaryPlayer.correctCount + if (primaryCorrect) 1 else 0,
            wrongCount = primaryPlayer.wrongCount + if (!primaryCorrect) 1 else 0,
            currentStreak = pNewStreak,
            bestStreak = maxOf(primaryPlayer.bestStreak, pNewStreak),
            totalAnswerTimeMs = primaryPlayer.totalAnswerTimeMs + snap.battlePrimaryAnswerTimeMs,
            answeredTurns = primaryPlayer.answeredTurns + 1
        )
        newRecords.add(
            BattleTurnRecord(
                questionIndex = snap.currentQuestionIndex,
                questionText = question.question,
                options = question.options,
                correctIndex = question.correctIndex,
                explanation = question.explanation,
                playerId = primaryPlayer.id,
                playerName = primaryPlayer.displayName,
                playerColor = primaryPlayer.palette.primary,
                selectedOption = primaryOption,
                isCorrect = primaryCorrect,
                isChallengeAttempt = false,
                pointsDelta = primaryDelta,
                answerTimeMs = snap.battlePrimaryAnswerTimeMs
            )
        )

        // 2) Score Challenger (if challenged)
        var anyPositiveSound = primaryCorrect
        val bannerParts = mutableListOf<String>()
        if (primaryCorrect) {
            bannerParts.add("${primaryPlayer.displayName} +$primaryDelta")
        } else if (primaryDelta < 0) {
            bannerParts.add("${primaryPlayer.displayName} $primaryDelta")
        } else {
            bannerParts.add("${primaryPlayer.displayName} ভুল (০)")
        }

        var highlightOption = primaryOption
        if (challengerIdx != null && challengerOption != null && challengerIdx in updatedPlayers.indices) {
            val challenger = updatedPlayers[challengerIdx]
            val cCorrect = challengerOption == question.correctIndex
            val cDelta = if (cCorrect) {
                calculateBattleCorrectPoints(
                    isChallenge = true,
                    enableSpeedBonus = false,
                    turnTimerSeconds = 0,
                    remainingTurnSeconds = 0
                )
            } else {
                calculateBattleWrongPoints(
                    isChallenge = true,
                    enableNegativeMarking = false,
                    challengePenaltyPoints = snap.battleConfig.challengePenaltyPoints
                )
            }
            val cNewStreak = if (cCorrect) challenger.currentStreak + 1 else 0
            updatedPlayers[challengerIdx] = challenger.copy(
                score = challenger.score + cDelta,
                correctCount = challenger.correctCount + if (cCorrect) 1 else 0,
                wrongCount = challenger.wrongCount + if (!cCorrect) 1 else 0,
                challengeWinCount = challenger.challengeWinCount + if (cCorrect) 1 else 0,
                currentStreak = cNewStreak,
                bestStreak = maxOf(challenger.bestStreak, cNewStreak),
                totalAnswerTimeMs = challenger.totalAnswerTimeMs + challengerElapsedMs,
                answeredTurns = challenger.answeredTurns + 1
            )
            newRecords.add(
                BattleTurnRecord(
                    questionIndex = snap.currentQuestionIndex,
                    questionText = question.question,
                    options = question.options,
                    correctIndex = question.correctIndex,
                    explanation = question.explanation,
                    playerId = challenger.id,
                    playerName = challenger.displayName,
                    playerColor = challenger.palette.primary,
                    selectedOption = challengerOption,
                    isCorrect = cCorrect,
                    isChallengeAttempt = true,
                    pointsDelta = cDelta,
                    answerTimeMs = challengerElapsedMs
                )
            )
            anyPositiveSound = cCorrect
            highlightOption = challengerOption
            if (cCorrect) {
                bannerParts.add("চ্যালেঞ্জ জয়! ${challenger.displayName} +$cDelta")
            } else {
                bannerParts.add("চ্যালেঞ্জ ব্যর্থ! ${challenger.displayName} $cDelta")
            }
        }

        if (anyPositiveSound) soundEngine.playCorrect() else soundEngine.playWrong()
        _state.update {
            it.copy(
                battlePlayers = updatedPlayers,
                selectedAnswers = it.selectedAnswers + (question.id to highlightOption),
                revealedQuestionIds = it.revealedQuestionIds + question.id,
                battleTurnRecords = it.battleTurnRecords + newRecords,
                battleSubPhase = BattleSubPhase.ANSWER_FEEDBACK,
                battleLastPointsBanner = extraBanner + bannerParts.joinToString(" • "),
                isPendingSubmitConfirm = false
            )
        }
        triggerAnswerEmotion(isCorrect = anyPositiveSound)
    }

    private fun triggerAnswerEmotion(isCorrect: Boolean) {
        heroGreetingJob?.cancel()
        mascotMoodJob?.cancel()
        if (isCorrect) {
            _state.update { it.copy(mascotMood = MascotMood.HAPPY_JUMP) }
            mascotMoodJob = viewModelScope.launch {
                delay(2400L)
                _state.update { current ->
                    if (current.mascotMood == MascotMood.HAPPY_JUMP) {
                        current.copy(mascotMood = MascotMood.IDLE)
                    } else {
                        current
                    }
                }
            }
        } else {
            // Two-stage emotional arc: brief pout/sadness -> warm comforting encouragement!
            _state.update { it.copy(mascotMood = MascotMood.SAD_POUT) }
            mascotMoodJob = viewModelScope.launch {
                delay(1600L)
                _state.update { current ->
                    if (current.mascotMood == MascotMood.SAD_POUT) {
                        current.copy(mascotMood = MascotMood.COMFORT)
                    } else {
                        current
                    }
                }
                delay(2600L)
                _state.update { current ->
                    if (current.mascotMood == MascotMood.COMFORT) {
                        current.copy(mascotMood = MascotMood.IDLE)
                    } else {
                        current
                    }
                }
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
            it.copy(
                revealedQuestionIds = it.revealedQuestionIds + question.id,
                showAllOptionsInMistakeReview = false
            )
        }
        if (picked != null) {
            triggerAnswerEmotion(isCorrect = picked == question.correctIndex)
        }
    }

    fun goToQuestion(index: Int) {
        submitConfirmJob?.cancel()
        heroGreetingJob?.cancel()
        mascotMoodJob?.cancel()
        _state.update {
            it.copy(
                currentQuestionIndex = index.coerceIn(0, (it.activeQuestions.size - 1).coerceAtLeast(0)),
                isPaletteVisible = false,
                showAllOptionsInMistakeReview = false,
                isPendingSubmitConfirm = false,
                showHeroGreeting = false,
                mascotMood = MascotMood.IDLE
            )
        }
        startIdleWatchTimer()
    }

    fun nextQuestion() {
        submitConfirmJob?.cancel()
        heroGreetingJob?.cancel()
        mascotMoodJob?.cancel()
        battleHandoffJob?.cancel()
        val snap = _state.value
        if (snap.mode == ExamMode.BATTLE) {
            if (snap.currentQuestionIndex < snap.activeQuestions.lastIndex) {
                val nextQIdx = snap.currentQuestionIndex + 1
                val nextOwnerIdx = nextQIdx % snap.battlePlayers.size.coerceAtLeast(1)
                _state.update {
                    it.copy(
                        currentQuestionIndex = nextQIdx,
                        battleActivePlayerIndex = nextOwnerIdx,
                        battleOriginalPlayerIndex = nextOwnerIdx,
                        battleIsChallengeTurn = false,
                        battleLockedPrimaryOption = null,
                        battlePrimaryAnswerTimeMs = 0L,
                        battlePrimaryRemainingSec = it.battleConfig.turnTimerSeconds,
                        battleSubPhase = BattleSubPhase.HANDOFF,
                        battleTurnRemainingSeconds = it.battleConfig.turnTimerSeconds,
                        battleTurnStartedAtMs = 0L,
                        battleLastPointsBanner = null,
                        battleEliminatedOptionIndices = emptySet(),
                        showAllOptionsInMistakeReview = false,
                        isPendingSubmitConfirm = false,
                        mascotMood = MascotMood.HERO_ENTRY
                    )
                }
                scheduleBattleHandoffAutoDismiss(1500L)
            } else {
                finishQuiz(timedOut = false)
            }
            return
        }
        if (snap.currentQuestionIndex < snap.activeQuestions.lastIndex) {
            _state.update {
                it.copy(
                    currentQuestionIndex = it.currentQuestionIndex + 1,
                    showAllOptionsInMistakeReview = false,
                    isPendingSubmitConfirm = false,
                    showHeroGreeting = false,
                    mascotMood = MascotMood.IDLE
                )
            }
            startIdleWatchTimer()
        } else {
            finishQuiz(timedOut = false)
        }
    }

    fun previousQuestion() {
        submitConfirmJob?.cancel()
        heroGreetingJob?.cancel()
        mascotMoodJob?.cancel()
        _state.update {
            it.copy(
                currentQuestionIndex = (it.currentQuestionIndex - 1).coerceAtLeast(0),
                showAllOptionsInMistakeReview = false,
                isPendingSubmitConfirm = false,
                showHeroGreeting = false,
                mascotMood = MascotMood.IDLE
            )
        }
        startIdleWatchTimer()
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
        submitConfirmJob?.cancel()
        heroGreetingJob?.cancel()
        mascotMoodJob?.cancel()
        mascotPullJob?.cancel()
        battleHandoffJob?.cancel()
        cancelIdleWatchTimer()
        val snap = _state.value
        if (snap.mode == ExamMode.BATTLE) {
            val champion = snap.rankedBattlePlayers.firstOrNull()
            val champGrade = champion?.gradeInfo ?: computeMcqGrade(0, 1)
            if (!resultAudioHandledExternally) {
                if (champGrade.percentage >= 50) {
                    soundEngine.playCelebration()
                } else {
                    soundEngine.playSadIceTone()
                }
            }
            _state.update {
                it.copy(
                    phase = McqExamPhase.RESULT,
                    battleSubPhase = BattleSubPhase.PODIUM,
                    isTimedOut = timedOut,
                    scratchTool = ScratchTool.NONE,
                    isPaletteVisible = false,
                    isPendingSubmitConfirm = false,
                    voicePartialText = "",
                    voiceFeedbackBanner = null,
                    showHeroGreeting = false,
                    isReviewFullscreen = false,
                    isMascotPulling = false,
                    mascotMood = MascotMood.RESULT_TROPHY,
                    resultFxTriggerId = it.resultFxTriggerId + 1L
                )
            }
            return
        }
        val gradeInfo = computeMcqGrade(snap.correctCount, snap.activeQuestions.size)
        if (!resultAudioHandledExternally) {
            if (gradeInfo.percentage >= 50) {
                soundEngine.playCelebration()
            } else {
                soundEngine.playSadIceTone()
            }
        }
        val advice = buildBengaliTeacherAdvice(
            grade = gradeInfo.grade,
            studentName = snap.mascotConfig.studentName,
            correct = snap.correctCount,
            total = snap.activeQuestions.size,
            wrong = snap.wrongCount,
            skipped = snap.skippedCount
        )
        _state.update {
            it.copy(
                phase = McqExamPhase.RESULT,
                isTimedOut = timedOut,
                scratchTool = ScratchTool.NONE,
                isPaletteVisible = false,
                isPendingSubmitConfirm = false,
                voicePartialText = "",
                voiceFeedbackBanner = null,
                showHeroGreeting = false,
                isReviewFullscreen = false,
                isMascotPulling = false,
                mascotMood = gradeInfo.resultMood,
                showMistakesOnlyInReview = it.wrongCount > 0 || it.skippedCount > 0,
                teacherAdviceText = advice,
                resultFxTriggerId = it.resultFxTriggerId + 1L,
                manualTeacherSpeakTriggerId = 0L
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
        submitConfirmJob?.cancel()
        heroGreetingJob?.cancel()
        mascotMoodJob?.cancel()
        mascotPullJob?.cancel()
        battleHandoffJob?.cancel()
        cancelIdleWatchTimer()
        _state.update {
            it.copy(
                phase = McqExamPhase.SETUP,
                battleSubPhase = BattleSubPhase.NONE,
                battleLastPointsBanner = null,
                battleEliminatedOptionIndices = emptySet(),
                scratchTool = ScratchTool.NONE,
                isPaletteVisible = false,
                isPendingSubmitConfirm = false,
                voicePartialText = "",
                voiceFeedbackBanner = null,
                showHeroGreeting = false,
                isReviewFullscreen = false,
                isMascotPulling = false,
                mascotMood = MascotMood.IDLE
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
        voiceBannerJob?.cancel()
        resultBannerJob?.cancel()
        submitConfirmJob?.cancel()
        mascotMoodJob?.cancel()
        heroGreetingJob?.cancel()
        mascotPullJob?.cancel()
        battleHandoffJob?.cancel()
        cancelIdleWatchTimer()
        soundEngine.release()
    }
}
