package com.rejowan.pdfreaderpro.presentation.viewmodel.tools

import android.app.Application
import com.rejowan.pdfreaderpro.data.local.McqExamStore
import com.rejowan.pdfreaderpro.domain.model.ExamMode
import com.rejowan.pdfreaderpro.domain.model.McqExamPaper
import com.rejowan.pdfreaderpro.domain.model.McqQuestion
import com.rejowan.pdfreaderpro.presentation.screens.tools.mcqexam.McqExamPhase
import com.rejowan.pdfreaderpro.presentation.screens.tools.mcqexam.McqExamViewModel
import com.rejowan.pdfreaderpro.presentation.screens.tools.mcqexam.VoiceLanguageMode
import com.rejowan.pdfreaderpro.util.QuizSoundEngine
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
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
}
