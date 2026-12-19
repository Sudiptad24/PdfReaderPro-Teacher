package com.rejowan.pdfreaderpro.presentation.screens.tools.mcqexam

import androidx.compose.ui.graphics.Color

/**
 * Distinct team accent colors for 2–4 player classroom Battle Mode.
 */
data class BattleTeamPalette(
    val id: String,
    val labelBn: String,
    val primary: Color,
    val glow: Color,
    val surface: Color,
    val mascotPalette: MascotPalette
)

val battleTeamPalettes = listOf(
    BattleTeamPalette(
        id = "teal",
        labelBn = "সায়ান দল",
        primary = Color(0xFF26C6DA),
        glow = Color(0xFF80DEEA),
        surface = Color(0xFF102A33),
        mascotPalette = MascotPalette.TEAL
    ),
    BattleTeamPalette(
        id = "amber",
        labelBn = "অ্যাম্বার দল",
        primary = Color(0xFFFFCA28),
        glow = Color(0xFFFFE082),
        surface = Color(0xFF332A10),
        mascotPalette = MascotPalette.AMBER
    ),
    BattleTeamPalette(
        id = "rose",
        labelBn = "রোজ দল",
        primary = Color(0xFFFF6B9D),
        glow = Color(0xFFFFB3CE),
        surface = Color(0xFF331422),
        mascotPalette = MascotPalette.ROSE
    ),
    BattleTeamPalette(
        id = "emerald",
        labelBn = "এমেরাল্ড দল",
        primary = Color(0xFF34D399),
        glow = Color(0xFF86EFAC),
        surface = Color(0xFF103026),
        mascotPalette = MascotPalette.EMERALD
    )
)

fun battlePaletteForIndex(index: Int): BattleTeamPalette =
    battleTeamPalettes[index.mod(battleTeamPalettes.size)]

data class BattlePlayer(
    val id: String,
    val name: String,
    val mascotGender: MascotGender,
    val paletteIndex: Int,
    val score: Int = 0,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val skippedCount: Int = 0,
    val challengeWinCount: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val totalAnswerTimeMs: Long = 0L,
    val answeredTurns: Int = 0
) {
    val palette: BattleTeamPalette
        get() = battlePaletteForIndex(paletteIndex)

    val mascotConfig: MascotConfig
        get() = MascotConfig(
            gender = mascotGender,
            palette = palette.mascotPalette,
            studentName = displayName
        )

    val totalAttempts: Int
        get() = correctCount + wrongCount + skippedCount

    val accuracyPercent: Int
        get() {
            if (totalAttempts == 0) return 0
            return ((correctCount.toFloat() / totalAttempts) * 100f).toInt().coerceIn(0, 100)
        }

    val averageAnswerSeconds: Float
        get() {
            if (answeredTurns == 0) return 0f
            return (totalAnswerTimeMs / 1000f) / answeredTurns
        }

    val gradeInfo: McqGradeInfo
        get() = computeMcqGrade(correctCount, totalAttempts.coerceAtLeast(1))

    val displayName: String
        get() = name.trim().ifBlank { "প্রতিযোগী" }
}

data class BattleConfig(
    val playerCount: Int = 2,
    val questionsPerPlayer: Int = 3,
    val turnTimerSeconds: Int = 20, // 0 = Off
    val enableSpeedBonus: Boolean = true,
    val enableNegativeMarking: Boolean = false,
    val enableChallengeMode: Boolean = true,
    /** Penalty when a challenger picks wrong: 10 (balanced classroom) or 20 (strict double-risk). */
    val challengePenaltyPoints: Int = 10
)

enum class BattleSubPhase {
    NONE,
    HANDOFF,
    QUESTION_ACTIVE,
    CHALLENGE_DECISION,
    ANSWER_FEEDBACK,
    PODIUM
}

data class BattleTurnRecord(
    val questionIndex: Int,
    val questionText: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val playerId: String,
    val playerName: String,
    val playerColor: Color,
    val selectedOption: Int?,
    val isCorrect: Boolean,
    val isChallengeAttempt: Boolean = false,
    val pointsDelta: Int = 0,
    val answerTimeMs: Long = 0L
)

private val defaultBattleCharacters = listOf(
    MascotGender.ROBO_CAT,
    MascotGender.NINJA,
    MascotGender.GIRL,
    MascotGender.BOY,
    MascotGender.JESTER,
    MascotGender.SKY_HERO,
    MascotGender.FOODIE_BUDDY,
    MascotGender.DRUM_BUDDY
)

fun defaultBattlePlayerName(index: Int): String = when (index) {
    0 -> "প্রতিযোগী ১"
    1 -> "প্রতিযোগী ২"
    2 -> "প্রতিযোগী ৩"
    else -> "প্রতিযোগী ${index + 1}"
}

fun defaultBattlePlayers(count: Int): List<BattlePlayer> {
    val safeCount = count.coerceIn(2, 4)
    return (0 until safeCount).map { idx ->
        BattlePlayer(
            id = "p_${idx + 1}",
            name = defaultBattlePlayerName(idx),
            mascotGender = defaultBattleCharacters[idx % defaultBattleCharacters.size],
            paletteIndex = idx
        )
    }
}

/**
 * Deterministic classroom Battle Mode ranking:
 * 1) Higher totalScore
 * 2) Higher accuracyPercent
 * 3) Faster averageAnswerSeconds
 * 4) Higher bestStreak
 */
fun rankBattlePlayers(players: List<BattlePlayer>): List<BattlePlayer> {
    return players.sortedWith(
        compareByDescending<BattlePlayer> { it.score }
            .thenByDescending { it.accuracyPercent }
            .thenBy { if (it.answeredTurns > 0) it.averageAnswerSeconds else Float.MAX_VALUE }
            .thenByDescending { it.bestStreak }
    )
}

/**
 * Computes points earned for a correct Battle Mode answer:
 * - Normal primary answer: Base +10 (+1..+5 speed bonus in first half of timer).
 * - Successful Challenge: Double points (+20)!
 */
fun calculateBattleCorrectPoints(
    isChallenge: Boolean,
    enableSpeedBonus: Boolean,
    turnTimerSeconds: Int,
    remainingTurnSeconds: Int
): Int {
    if (isChallenge) return 20
    val base = 10
    if (!enableSpeedBonus || turnTimerSeconds <= 0) return base
    val half = turnTimerSeconds / 2f
    if (remainingTurnSeconds <= half) return base
    val ratio = ((remainingTurnSeconds - half) / half).coerceIn(0f, 1f)
    val bonus = kotlin.math.ceil(ratio * 5f).toInt().coerceIn(1, 5)
    return base + bonus
}

/**
 * Computes points deducted for a wrong Battle Mode answer:
 * - Failed Challenge: -challengePenaltyPoints (-10 balanced or -20 strict double-risk).
 * - Wrong primary answer: -2 if negative marking is enabled, otherwise 0.
 */
fun calculateBattleWrongPoints(
    isChallenge: Boolean,
    enableNegativeMarking: Boolean,
    challengePenaltyPoints: Int
): Int {
    return if (isChallenge) {
        -kotlin.math.abs(challengePenaltyPoints).coerceAtLeast(1)
    } else if (enableNegativeMarking) {
        -2
    } else {
        0
    }
}
