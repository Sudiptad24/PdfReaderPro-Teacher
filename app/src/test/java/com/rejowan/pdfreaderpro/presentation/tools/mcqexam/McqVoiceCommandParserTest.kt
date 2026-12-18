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
}
