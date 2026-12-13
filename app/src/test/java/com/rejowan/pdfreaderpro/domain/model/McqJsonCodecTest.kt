package com.rejowan.pdfreaderpro.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class McqJsonCodecTest {

    @Test
    fun `parseSingle supports custom JSON fields, timerMinutes, letter answers, and option maps`() {
        val raw = """
            {
              "examTitle": "HSC Physics Model 1",
              "topic": "Physics",
              "unit": "Vector",
              "timerMinutes": 15,
              "questions": [
                {
                  "prompt": "Which is a vector quantity?",
                  "options": { "A": "Speed", "B": "Velocity", "C": "Mass", "D": "Time" },
                  "correctAnswer": "B",
                  "reason": "Velocity has both magnitude and direction."
                },
                {
                  "question": "Unit of work is?",
                  "optionA": "Newton",
                  "optionB": "Watt",
                  "optionC": "Joule",
                  "optionD": "Pascal",
                  "answer": "Joule",
                  "explanation": "Work = F·d measured in Joules."
                }
              ]
            }
        """.trimIndent()

        val result = McqJsonCodec.parseSingle(raw)
        assertTrue(result.isSuccess)
        val paper = result.getOrThrow()
        assertEquals("HSC Physics Model 1", paper.title)
        assertEquals("Physics", paper.subject)
        assertEquals("Vector", paper.chapter)
        assertEquals(15, paper.durationMinutes)
        assertEquals(900, paper.effectiveTimerSeconds)
        assertEquals(2, paper.questions.size)
        assertEquals(1, paper.questions[0].correctIndex)
        assertEquals("Velocity has both magnitude and direction.", paper.questions[0].explanation)
        assertEquals(2, paper.questions[1].correctIndex)
    }

    @Test
    fun `encode and parseSingle round-trips cleanly`() {
        val starter = McqJsonCodec.builtInStarterExams().first()
        val encoded = McqJsonCodec.encode(starter)
        val decoded = McqJsonCodec.parseSingle(encoded).getOrThrow()

        assertEquals(starter.title, decoded.title)
        assertEquals(starter.subject, decoded.subject)
        assertEquals(starter.chapter, decoded.chapter)
        assertEquals(starter.durationMinutes, decoded.durationMinutes)
        assertEquals(starter.questions.size, decoded.questions.size)
        assertEquals(starter.questions[0].correctIndex, decoded.questions[0].correctIndex)
    }
}
