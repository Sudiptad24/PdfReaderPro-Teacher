package com.rejowan.pdfreaderpro.presentation.screens.tools.mcqexam

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class McqBattleModelsTest {

    @Test
    fun `defaultBattlePlayers assigns unique mascots and valid count`() {
        val players = defaultBattlePlayers(4)
        assertEquals(4, players.size)
        assertEquals(4, players.map { it.mascotGender }.distinct().size)
        assertEquals(4, players.map { it.paletteIndex }.distinct().size)
        assertEquals(2, defaultBattlePlayers(1).size)
        assertEquals(4, defaultBattlePlayers(9).size)
    }

    @Test
    fun `calculateBattleCorrectPoints awards base, speed bonus, and double challenge points`() {
        assertEquals(10, calculateBattleCorrectPoints(false, false, 20, 19))
        assertEquals(10, calculateBattleCorrectPoints(false, true, 0, 10))
        assertEquals(10, calculateBattleCorrectPoints(false, true, 20, 10))
        assertEquals(10, calculateBattleCorrectPoints(false, true, 20, 5))
        val fastBonus = calculateBattleCorrectPoints(false, true, 20, 18)
        assertTrue("Expected speed bonus > 10, got $fastBonus", fastBonus in 11..15)
        assertEquals(15, calculateBattleCorrectPoints(false, true, 20, 20))
        assertEquals(20, calculateBattleCorrectPoints(true, true, 20, 20))
    }

    @Test
    fun `calculateBattleWrongPoints applies balanced or double challenge penalty`() {
        assertEquals(0, calculateBattleWrongPoints(false, false, 10))
        assertEquals(-2, calculateBattleWrongPoints(false, true, 10))
        assertEquals(-10, calculateBattleWrongPoints(true, false, 10))
        assertEquals(-20, calculateBattleWrongPoints(true, false, 20))
        assertEquals(-20, calculateBattleWrongPoints(true, true, 20))
    }

    @Test
    fun `rankBattlePlayers breaks ties by accuracy then faster average time`() {
        val p1 = BattlePlayer(
            id = "p_1", name = "A", mascotGender = MascotGender.GIRL, paletteIndex = 0,
            score = 20, correctCount = 2, wrongCount = 1, totalAnswerTimeMs = 9000L, answeredTurns = 3
        )
        val p2 = BattlePlayer(
            id = "p_2", name = "B", mascotGender = MascotGender.BOY, paletteIndex = 1,
            score = 20, correctCount = 2, wrongCount = 0, totalAnswerTimeMs = 8000L, answeredTurns = 2
        )
        val p3 = BattlePlayer(
            id = "p_3", name = "C", mascotGender = MascotGender.NINJA, paletteIndex = 2,
            score = 20, correctCount = 2, wrongCount = 0, totalAnswerTimeMs = 5000L, answeredTurns = 2
        )
        val p4 = BattlePlayer(
            id = "p_4", name = "D", mascotGender = MascotGender.ROBO_CAT, paletteIndex = 3,
            score = 30, correctCount = 3, wrongCount = 0, totalAnswerTimeMs = 15000L, answeredTurns = 3
        )

        val ranked = rankBattlePlayers(listOf(p1, p2, p3, p4))
        assertEquals(listOf("p_4", "p_3", "p_2", "p_1"), ranked.map { it.id })
    }
}
