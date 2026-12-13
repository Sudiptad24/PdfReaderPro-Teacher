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

    @Test
    fun `withShuffledOptions preserves exact correct answer across repeated randomizations`() {
        val original = McqQuestion(
            id = "q_bn",
            question = "‘সঞ্চয়’ শব্দের সঠিক সন্ধি-বিচ্ছেদ কোনটি?",
            options = listOf("সম্ + চয়", "সন + চয়", "সং + চয়", "সম + চয়"),
            correctIndex = 0,
            explanation = "ম্ + চ-বর্গীয়"
        )
        val expectedCorrectText = original.options[original.correctIndex]
        val seenIndices = mutableSetOf<Int>()

        for (seed in 1..100) {
            val shuffled = original.withShuffledOptions(kotlin.random.Random(seed))
            assertEquals(4, shuffled.options.size)
            assertEquals(expectedCorrectText, shuffled.options[shuffled.correctIndex])
            assertEquals(original.options.toSet(), shuffled.options.toSet())
            seenIndices += shuffled.correctIndex
        }
        // Across 100 seeds all 4 option positions must appear at least once
        assertEquals(setOf(0, 1, 2, 3), seenIndices)
    }

    @Test
    fun `withShuffledOptions ignores blank trailing slots`() {
        val twoOption = McqQuestion(
            id = "q_2",
            question = "True or False?",
            options = listOf("True", "False", "", ""),
            correctIndex = 1
        )
        for (seed in 1..25) {
            val shuffled = twoOption.withShuffledOptions(kotlin.random.Random(seed))
            assertEquals(2, shuffled.options.size)
            assertEquals("False", shuffled.options[shuffled.correctIndex])
        }
    }

    @Test
    fun `buildQuizSessionQuestions honors maxCount and preserves correct answers when shuffled`() {
        val pool = (1..12).map { i ->
            McqQuestion(
                id = "q_$i",
                question = "Question $i",
                options = listOf("Opt A$i", "Opt B$i", "Opt C$i", "Opt D$i"),
                correctIndex = i % 4
            )
        }
        val expectedAnswerById = pool.associate { it.id to it.options[it.correctIndex] }

        val session = buildQuizSessionQuestions(
            pool = pool,
            shuffleQuestions = true,
            shuffleOptions = true,
            maxCount = 5,
            random = kotlin.random.Random(42)
        )

        assertEquals(5, session.size)
        assertEquals(5, session.map { it.id }.toSet().size)
        session.forEach { q ->
            assertEquals(expectedAnswerById[q.id], q.options[q.correctIndex])
        }
    }
}
