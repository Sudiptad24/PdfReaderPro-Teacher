package com.rejowan.pdfreaderpro.presentation.screens.tools.mcqexam

import com.rejowan.pdfreaderpro.domain.model.McqQuestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class McqVoiceCommandParserTest {

    private val sampleQuestionEn = McqQuestion(
        id = "q_en",
        question = "What is the SI unit of force?",
        options = listOf("Joule", "Newton", "Watt", "Pascal"),
        correctIndex = 1
    )

    private val sampleQuestionBn = McqQuestion(
        id = "q_bn",
        question = "বলের আন্তর্জাতিক একক কী?",
        options = listOf("জুল", "নিউটন", "ওয়াট", "প্যাসকেল"),
        correctIndex = 1
    )

    @Test
    fun `parses English option letters, numbers, and NATO phonetics`() {
        assertEquals(McqVoiceCommand.SelectOption(0), McqVoiceCommandParser.parseSingle("A", sampleQuestionEn, false))
        assertEquals(McqVoiceCommand.SelectOption(1), McqVoiceCommandParser.parseSingle("option B", sampleQuestionEn, false))
        assertEquals(McqVoiceCommand.SelectOption(2), McqVoiceCommandParser.parseSingle("charlie", sampleQuestionEn, false))
        assertEquals(McqVoiceCommand.SelectOption(3), McqVoiceCommandParser.parseSingle("answer 4", sampleQuestionEn, false))
        assertEquals(McqVoiceCommand.SelectOption(2), McqVoiceCommandParser.parseSingle("see", sampleQuestionEn, false))
        assertEquals(McqVoiceCommand.SelectOption(1), McqVoiceCommandParser.parseSingle("second", sampleQuestionEn, false))
    }

    @Test
    fun `parses Bengali option letters and numerals`() {
        assertEquals(McqVoiceCommand.SelectOption(0), McqVoiceCommandParser.parseSingle("ক", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.SelectOption(1), McqVoiceCommandParser.parseSingle("অপশন খ", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.SelectOption(2), McqVoiceCommandParser.parseSingle("গ নম্বর", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.SelectOption(3), McqVoiceCommandParser.parseSingle("উত্তর ঘ", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.SelectOption(0), McqVoiceCommandParser.parseSingle("এক", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.SelectOption(2), McqVoiceCommandParser.parseSingle("৩", sampleQuestionBn, false))
    }

    @Test
    fun `parses spoken option text cleanly without false ambiguity`() {
        assertEquals(
            McqVoiceCommand.SelectOption(1),
            McqVoiceCommandParser.parseSingle("Newton", sampleQuestionEn, false)
        )
        assertEquals(
            McqVoiceCommand.SelectOption(3),
            McqVoiceCommandParser.parseSingle("প্যাসকেল", sampleQuestionBn, false)
        )
    }

    @Test
    fun `parses navigation, clear, repeat, and submit commands in both languages`() {
        assertEquals(McqVoiceCommand.NextQuestion, McqVoiceCommandParser.parseSingle("Next", sampleQuestionEn, false))
        assertEquals(McqVoiceCommand.NextQuestion, McqVoiceCommandParser.parseSingle("পরের প্রশ্ন", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.PreviousQuestion, McqVoiceCommandParser.parseSingle("previous", sampleQuestionEn, false))
        assertEquals(McqVoiceCommand.PreviousQuestion, McqVoiceCommandParser.parseSingle("আগের প্রশ্ন", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.ClearAnswer, McqVoiceCommandParser.parseSingle("clear answer", sampleQuestionEn, false))
        assertEquals(McqVoiceCommand.ClearAnswer, McqVoiceCommandParser.parseSingle("মুছে ফেলো", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.RepeatQuestion, McqVoiceCommandParser.parseSingle("read again", sampleQuestionEn, false))
        assertEquals(McqVoiceCommand.RepeatQuestion, McqVoiceCommandParser.parseSingle("আবার পড়ো", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.SubmitExam, McqVoiceCommandParser.parseSingle("submit", sampleQuestionEn, false))
        assertEquals(McqVoiceCommand.SubmitExam, McqVoiceCommandParser.parseSingle("জমা দাও", sampleQuestionBn, false))
    }

    @Test
    fun `handles confirm and cancel phrases only when submit confirmation is pending`() {
        assertEquals(
            McqVoiceCommand.ConfirmSubmit,
            McqVoiceCommandParser.parseSingle("হ্যাঁ", sampleQuestionBn, isPendingSubmitConfirm = true)
        )
        assertEquals(
            McqVoiceCommand.ConfirmSubmit,
            McqVoiceCommandParser.parseSingle("yes", sampleQuestionEn, isPendingSubmitConfirm = true)
        )
        assertEquals(
            McqVoiceCommand.CancelSubmit,
            McqVoiceCommandParser.parseSingle("না", sampleQuestionBn, isPendingSubmitConfirm = true)
        )
        assertNull(
            McqVoiceCommandParser.parseSingle("hello random chatter", sampleQuestionEn, isPendingSubmitConfirm = true)
        )
    }

    @Test
    fun `parseHypotheses picks best matching hypothesis from N-best list`() {
        val match = McqVoiceCommandParser.parseHypotheses(
            hypotheses = listOf("random noise", "bee", "option B"),
            currentQuestion = sampleQuestionEn,
            isPendingSubmitConfirm = false
        )
        assertEquals(McqVoiceCommand.SelectOption(1), match?.command)
    }

    @Test
    fun `buildQuestionSpeechText formats Bengali and English scripts cleanly`() {
        val bnSpeech = McqVoiceCommandParser.buildQuestionSpeechText(sampleQuestionBn, 1, VoiceLanguageMode.AUTO)
        assertTrue(bnSpeech.contains("প্রশ্ন 1"))
        assertTrue(bnSpeech.contains("অপশন ক"))
        assertTrue(bnSpeech.contains("অপশন খ"))

        val enSpeech = McqVoiceCommandParser.buildQuestionSpeechText(sampleQuestionEn, 2, VoiceLanguageMode.ENGLISH)
        assertTrue(enSpeech.contains("Question 2"))
        assertTrue(enSpeech.contains("Option A"))
        assertTrue(enSpeech.contains("Option B"))
    }

    @Test
    fun `parses bilingual result-screen voice commands including exit before expand`() {
        assertEquals(McqResultVoiceCommand.RetryMistakes, McqVoiceCommandParser.parseResultHypotheses(listOf("Retry Mistake")))
        assertEquals(McqResultVoiceCommand.RetryMistakes, McqVoiceCommandParser.parseResultHypotheses(listOf("ভুলগুলো আবার")))
        assertEquals(McqResultVoiceCommand.RetakeFullExam, McqVoiceCommandParser.parseResultHypotheses(listOf("Retake Fullexam")))
        assertEquals(McqResultVoiceCommand.RetakeFullExam, McqVoiceCommandParser.parseResultHypotheses(listOf("আবার পরীক্ষা নাও")))
        assertEquals(McqResultVoiceCommand.ExpandFullscreenReview, McqVoiceCommandParser.parseResultHypotheses(listOf("fullscreen")))
        assertEquals(McqResultVoiceCommand.ExpandFullscreenReview, McqVoiceCommandParser.parseResultHypotheses(listOf("ফুলস্ক্রিন")))
        assertEquals(McqResultVoiceCommand.ExitFullscreenReview, McqVoiceCommandParser.parseResultHypotheses(listOf("exit fullscreen")))
        assertEquals(McqResultVoiceCommand.ExitFullscreenReview, McqVoiceCommandParser.parseResultHypotheses(listOf("ছোট করো")))
        assertEquals(McqResultVoiceCommand.BackToHub, McqVoiceCommandParser.parseResultHypotheses(listOf("Exam Hub")))
        assertEquals(McqResultVoiceCommand.BackToHub, McqVoiceCommandParser.parseResultHypotheses(listOf("ফিরে যাও")))
        assertNull(McqVoiceCommandParser.parseResultHypotheses(listOf("random words")))
    }

    @Test
    fun `computeMcqGrade maps Bangladesh grading scale boundaries accurately`() {
        assertEquals("A+", computeMcqGrade(10, 10).grade)
        assertEquals("A+", computeMcqGrade(8, 10).grade)
        assertEquals(MascotMood.RESULT_TROPHY, computeMcqGrade(8, 10).resultMood)
        assertEquals("A", computeMcqGrade(79, 100).grade)
        assertEquals("A", computeMcqGrade(70, 100).grade)
        assertEquals("A-", computeMcqGrade(60, 100).grade)
        assertEquals(MascotMood.RESULT_CLAP, computeMcqGrade(60, 100).resultMood)
        assertEquals("B", computeMcqGrade(50, 100).grade)
        assertEquals("C", computeMcqGrade(40, 100).grade)
        assertEquals(MascotMood.RESULT_CHEER, computeMcqGrade(40, 100).resultMood)
        assertEquals("D", computeMcqGrade(33, 100).grade)
        assertEquals("F", computeMcqGrade(32, 100).grade)
        assertEquals(MascotMood.RESULT_HUG, computeMcqGrade(0, 10).resultMood)
    }

    @Test
    fun `parses easy slurred and Bengali phonetic option shortcuts`() {
        assertEquals(McqVoiceCommand.SelectOption(0), McqVoiceCommandParser.parseSingle("এ", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.SelectOption(0), McqVoiceCommandParser.parseSingle("এই", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.SelectOption(1), McqVoiceCommandParser.parseSingle("বি", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.SelectOption(1), McqVoiceCommandParser.parseSingle("ভি", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.SelectOption(2), McqVoiceCommandParser.parseSingle("ছি", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.SelectOption(3), McqVoiceCommandParser.parseSingle("দী", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.SelectOption(3), McqVoiceCommandParser.parseSingle("টি", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.SelectOption(0), McqVoiceCommandParser.parseSingle("won", sampleQuestionEn, false))
        assertEquals(McqVoiceCommand.SelectOption(2), McqVoiceCommandParser.parseSingle("tin", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.SelectOption(3), McqVoiceCommandParser.parseSingle("char", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.SelectOption(0), McqVoiceCommandParser.parseSingle("এ হবে", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.SelectOption(1), McqVoiceCommandParser.parseSingle("দুই দাও", sampleQuestionBn, false))
        // Fuzzy answer text tolerance
        assertEquals(McqVoiceCommand.SelectOption(1), McqVoiceCommandParser.parseSingle("newtan", sampleQuestionEn, false))
        assertEquals(McqVoiceCommand.SelectOption(1), McqVoiceCommandParser.parseSingle("নিউটোন", sampleQuestionBn, false))
    }

    @Test
    fun `resolves all 8 mascot characters and builds warm Bengali teacher advice for all grades`() {
        assertEquals(8, MascotGender.entries.size)
        MascotGender.entries.forEach { gender ->
            assertEquals(gender, MascotGender.fromName(gender.name.lowercase()))
        }
        assertEquals(MascotGender.GIRL, MascotGender.fromName("unknown_character"))

        val grades = listOf("A+", "A", "A-", "B", "C", "D", "F")
        grades.forEachIndexed { idx, grade ->
            val advice = buildBengaliTeacherAdvice(
                grade = grade,
                studentName = "রাফি",
                correct = 5,
                total = 10,
                wrong = 4,
                skipped = 1,
                variantSeed = idx
            )
            assertTrue(advice.isNotBlank())
            assertTrue(advice.contains("রাফি"))
        }
    }

    @Test
    fun `parses elongated Bengali and English option variants and phonetic Bengali text`() {
        assertEquals(McqVoiceCommand.SelectOption(1), McqVoiceCommandParser.parseSingle("বিই", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.SelectOption(1), McqVoiceCommandParser.parseSingle("বিইই", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.SelectOption(2), McqVoiceCommandParser.parseSingle("সিই", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.SelectOption(2), McqVoiceCommandParser.parseSingle("তিইন", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.SelectOption(2), McqVoiceCommandParser.parseSingle("তিইইন", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.SelectOption(3), McqVoiceCommandParser.parseSingle("ডিই", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.SelectOption(1), McqVoiceCommandParser.parseSingle("beeee", sampleQuestionEn, false))
        assertEquals(McqVoiceCommand.SelectOption(2), McqVoiceCommandParser.parseSingle("tiiiin", sampleQuestionBn, false))
        assertEquals(McqVoiceCommand.SelectOption(3), McqVoiceCommandParser.parseSingle("পাসকেল", sampleQuestionBn, false))
    }

    @Test
    fun `partial mode matches clear answers quickly and rejects unrelated chatter sentences`() {
        assertEquals(
            McqVoiceCommand.SelectOption(0),
            McqVoiceCommandParser.parseHypotheses(listOf("এ"), sampleQuestionBn, false, isPartial = true)?.command
        )
        assertEquals(
            McqVoiceCommand.SelectOption(1),
            McqVoiceCommandParser.parseHypotheses(listOf("B"), sampleQuestionEn, false, isPartial = true)?.command
        )
        assertEquals(
            McqVoiceCommand.SelectOption(1),
            McqVoiceCommandParser.parseHypotheses(listOf("Newton"), sampleQuestionEn, false, isPartial = true)?.command
        )
        assertNull(
            McqVoiceCommandParser.parseHypotheses(
                listOf("আমি আজকে বাড়ি গিয়ে এক গ্লাস জল খাব"),
                sampleQuestionBn,
                false,
                isPartial = true
            )
        )
        assertNull(
            McqVoiceCommandParser.parseHypotheses(
                listOf("আমি আজকে বাড়ি গিয়ে এক গ্লাস জল খাব"),
                sampleQuestionBn,
                false,
                isPartial = false
            )
        )
    }
}
