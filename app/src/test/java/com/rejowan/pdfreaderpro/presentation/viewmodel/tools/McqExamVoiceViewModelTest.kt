package com.rejowan.pdfreaderpro.presentation.viewmodel.tools

import android.app.Application
import com.rejowan.pdfreaderpro.data.local.McqExamStore
import com.rejowan.pdfreaderpro.data.local.StoredMascotPrefs
import com.rejowan.pdfreaderpro.domain.model.ExamMode
import com.rejowan.pdfreaderpro.domain.model.McqExamPaper
import com.rejowan.pdfreaderpro.domain.model.McqQuestion
import com.rejowan.pdfreaderpro.presentation.screens.tools.mcqexam.MascotMood
import com.rejowan.pdfreaderpro.presentation.screens.tools.mcqexam.McqExamPhase
import com.rejowan.pdfreaderpro.presentation.screens.tools.mcqexam.McqExamViewModel
import com.rejowan.pdfreaderpro.presentation.screens.tools.mcqexam.VoiceLanguageMode
import com.rejowan.pdfreaderpro.util.QuizSoundEngine
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class McqExamVoiceViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var store: McqExamStore
    private lateinit var soundEngine: QuizSoundEngine
    private lateinit var application: Application
    private lateinit var examsFlow: MutableStateFlow<List<McqExamPaper>>

    private val samplePaper = McqExamPaper(
        id = "paper_1",
        title = "Physics Voice Quiz",
        subject = "Physics",
        chapter = "Mechanics",
        durationMinutes = 5,
        questions = listOf(
            McqQuestion(
                id = "q1",
                question = "SI unit of force?",
                options = listOf("Joule", "Newton", "Watt", "Pascal"),
                correctIndex = 1
            ),
            McqQuestion(
                id = "q2",
                question = "SI unit of power?",
                options = listOf("Watt", "Volt", "Ampere", "Ohm"),
                correctIndex = 0
            )
        )
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        examsFlow = MutableStateFlow(listOf(samplePaper))
        store = mockk(relaxed = true)
        every { store.exams } returns examsFlow
        every { store.loadMascotPrefs() } returns StoredMascotPrefs()
        soundEngine = mockk(relaxed = true)
        application = mockk(relaxed = true)
        every { application.getString(any()) } returns "msg"
        every { application.getString(any(), *anyVararg()) } returns "msg"
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    private fun createStartedViewModel(mode: ExamMode): McqExamViewModel {
        val vm = McqExamViewModel(store, soundEngine, application)
        vm.setShuffleQuestions(false)
        vm.setShuffleOptions(false)
        vm.setMode(mode)
        return vm
    }

    @Test
    fun `voice commands answer, navigate next and prev, clear, and submit safely in Exam mode`() = runTest {
        val vm = createStartedViewModel(ExamMode.EXAM)
        runCurrent()
        vm.startQuiz()

        assertEquals(McqExamPhase.ACTIVE, vm.state.value.phase)
        assertEquals("q1", vm.state.value.currentQuestion?.id)

        // Voice selects Option B ("খ")
        vm.onVoiceHypotheses(listOf("খ"))
        assertEquals(1, vm.state.value.selectedAnswers["q1"])

        // Voice clears selection in Exam Mode
        vm.onVoiceHypotheses(listOf("মুছে ফেলো"))
        assertNull(vm.state.value.selectedAnswers["q1"])

        // Voice selects Option B again, then advances Next -> Q2
        vm.onVoiceHypotheses(listOf("option B"))
        vm.onVoiceHypotheses(listOf("next"))
        assertEquals(1, vm.state.value.currentQuestionIndex)
        assertEquals("q2", vm.state.value.currentQuestion?.id)

        // Voice navigates Previous -> Q1
        vm.onVoiceHypotheses(listOf("আগের প্রশ্ন"))
        assertEquals(0, vm.state.value.currentQuestionIndex)

        // Spoken Submit in Exam mode asks for confirmation first instead of ending immediately
        vm.onVoiceHypotheses(listOf("জমা দাও"))
        assertEquals(McqExamPhase.ACTIVE, vm.state.value.phase)
        assertTrue(vm.state.value.isPendingSubmitConfirm)

        // Cancel keeps user inside active exam
        vm.onVoiceHypotheses(listOf("না"))
        assertEquals(McqExamPhase.ACTIVE, vm.state.value.phase)
        assertFalse(vm.state.value.isPendingSubmitConfirm)

        // Submit + Confirm finishes quiz
        vm.onVoiceHypotheses(listOf("submit"))
        assertTrue(vm.state.value.isPendingSubmitConfirm)
        vm.onVoiceHypotheses(listOf("হ্যাঁ"))
        assertEquals(McqExamPhase.RESULT, vm.state.value.phase)
        assertEquals(1, vm.state.value.correctCount)
    }

    @Test
    fun `clearCurrentAnswer is blocked once revealed in Practice mode`() = runTest {
        val vm = createStartedViewModel(ExamMode.PRACTICE)
        runCurrent()
        vm.startQuiz()

        vm.onVoiceHypotheses(listOf("A"))
        assertEquals(0, vm.state.value.selectedAnswers["q1"])
        assertTrue("q1" in vm.state.value.revealedQuestionIds)

        // Cannot clear an already-revealed Practice question
        val cleared = vm.clearCurrentAnswer()
        assertFalse(cleared)
        assertEquals(0, vm.state.value.selectedAnswers["q1"])
        vm.returnToSetup()
    }

    @Test
    fun `cycleVoiceLanguageMode cycles Auto to English to Bengali to Auto`() = runTest {
        val vm = createStartedViewModel(ExamMode.PRACTICE)
        assertEquals(VoiceLanguageMode.AUTO, vm.state.value.voiceLanguageMode)
        vm.cycleVoiceLanguageMode()
        assertEquals(VoiceLanguageMode.ENGLISH, vm.state.value.voiceLanguageMode)
        vm.cycleVoiceLanguageMode()
        assertEquals(VoiceLanguageMode.BENGALI, vm.state.value.voiceLanguageMode)
        vm.cycleVoiceLanguageMode()
        assertEquals(VoiceLanguageMode.AUTO, vm.state.value.voiceLanguageMode)
    }

    @Test
    fun `mascot triggers hero entry, happy jump, and two-stage pout to comfort emotion`() = runTest {
        val vm = createStartedViewModel(ExamMode.PRACTICE)
        runCurrent()
        vm.startQuiz()

        assertEquals(MascotMood.HERO_ENTRY, vm.state.value.mascotMood)
        assertTrue(vm.state.value.showHeroGreeting)

        // Wrong pick triggers SAD_POUT -> COMFORT -> IDLE
        vm.selectAnswer(0)
        assertFalse(vm.state.value.showHeroGreeting)
        assertEquals(MascotMood.SAD_POUT, vm.state.value.mascotMood)
        advanceTimeBy(1700L)
        runCurrent()
        assertEquals(MascotMood.COMFORT, vm.state.value.mascotMood)
        advanceTimeBy(2700L)
        runCurrent()
        assertEquals(MascotMood.IDLE, vm.state.value.mascotMood)

        // Correct pick on Q2 triggers HAPPY_JUMP
        vm.nextQuestion()
        vm.selectAnswer(0)
        assertEquals(MascotMood.HAPPY_JUMP, vm.state.value.mascotMood)
        vm.returnToSetup()
    }

    @Test
    fun `result voice commands toggle fullscreen with mascot pull, retry mistakes, retake, and return to hub`() = runTest {
        val vm = createStartedViewModel(ExamMode.PRACTICE)
        runCurrent()
        vm.startQuiz()

        // Answer Q1 wrong, finish to RESULT
        vm.selectAnswer(0)
        vm.finishQuiz(timedOut = false)
        assertEquals(McqExamPhase.RESULT, vm.state.value.phase)

        vm.onResultVoiceHypotheses(listOf("ফুলস্ক্রিন"))
        assertTrue(vm.state.value.isReviewFullscreen)
        assertTrue(vm.state.value.isMascotPulling)
        advanceTimeBy(900L)
        runCurrent()
        assertFalse(vm.state.value.isMascotPulling)

        vm.onResultVoiceHypotheses(listOf("ছোট করো"))
        assertFalse(vm.state.value.isReviewFullscreen)

        vm.onResultVoiceHypotheses(listOf("Retry Mistake"))
        assertEquals(McqExamPhase.ACTIVE, vm.state.value.phase)

        vm.finishQuiz(timedOut = false)
        vm.onResultVoiceHypotheses(listOf("Retake Fullexam"))
        assertEquals(McqExamPhase.ACTIVE, vm.state.value.phase)
        assertEquals(2, vm.state.value.activeQuestions.size)

        vm.finishQuiz(timedOut = false)
        vm.onResultVoiceHypotheses(listOf("ফিরে যাও"))
        assertEquals(McqExamPhase.SETUP, vm.state.value.phase)
    }

    @Test
    fun `idle unanswered question triggers CHECK_WATCH after 12 seconds and cancels on answer`() = runTest {
        val vm = createStartedViewModel(ExamMode.PRACTICE)
        runCurrent()
        vm.startQuiz()
        vm.dismissHeroGreeting()

        // Wait 12s unanswered -> mascot glances at smartwatch!
        advanceTimeBy(12_100L)
        runCurrent()
        assertEquals(MascotMood.CHECK_WATCH, vm.state.value.mascotMood)

        // Move to Q2, answer before 12s -> CHECK_WATCH must not trigger
        vm.nextQuestion()
        advanceTimeBy(5_000L)
        runCurrent()
        vm.selectAnswer(0)
        advanceTimeBy(13_000L)
        runCurrent()
        assertTrue(vm.state.value.mascotMood != MascotMood.CHECK_WATCH)
        vm.returnToSetup()
    }

    @Test
    fun `finishQuiz populates Bengali teacher advice and selects celebration or sad ice tone by score`() = runTest {
        val vm = createStartedViewModel(ExamMode.EXAM)
        runCurrent()
        vm.setMascotStudentName("নাদিয়া")
        vm.startQuiz()

        // 0/2 = 0% -> low score sad ice tone + comforting teacher advice
        vm.finishQuiz(timedOut = false)
        assertTrue(vm.state.value.teacherAdviceText.contains("নাদিয়া"))
        assertTrue(vm.state.value.resultFxTriggerId >= 1L)
        verify(exactly = 1) { soundEngine.playSadIceTone() }

        // 2/2 = 100% -> high score celebration fanfare
        vm.startQuiz()
        vm.selectAnswer(1) // Q1 Newton
        vm.nextQuestion()
        vm.selectAnswer(0) // Q2 Watt
        vm.finishQuiz(timedOut = false)
        assertTrue(vm.state.value.teacherAdviceText.contains("নাদিয়া"))
        assertTrue(vm.state.value.resultFxTriggerId >= 2L)
        verify(exactly = 1) { soundEngine.playCelebration() }
    }
}

