package com.rejowan.pdfreaderpro.presentation.screens.tools.mcqexam

import androidx.compose.ui.graphics.Color
import com.rejowan.pdfreaderpro.R

enum class MascotGender {
    GIRL,
    BOY
}

enum class MascotPalette(
    val key: String,
    val labelRes: Int,
    val primary: Color,
    val secondary: Color,
    val hairAccent: Color,
    val glow: Color,
    val cheekTint: Color
) {
    TEAL(
        key = "TEAL",
        labelRes = R.string.mcq_mascot_color_teal,
        primary = Color(0xFF26C6DA),
        secondary = Color(0xFF00838F),
        hairAccent = Color(0xFF80DEEA),
        glow = Color(0xFF4DD0E1),
        cheekTint = Color(0xFFFF8A9B)
    ),
    VIOLET(
        key = "VIOLET",
        labelRes = R.string.mcq_mascot_color_violet,
        primary = Color(0xFF9C7CFA),
        secondary = Color(0xFF5E35B1),
        hairAccent = Color(0xFFD1C4E9),
        glow = Color(0xFFB39DDB),
        cheekTint = Color(0xFFFF94B8)
    ),
    ROSE(
        key = "ROSE",
        labelRes = R.string.mcq_mascot_color_rose,
        primary = Color(0xFFFF6B9D),
        secondary = Color(0xFFC2185B),
        hairAccent = Color(0xFFFFC1D9),
        glow = Color(0xFFFF85B3),
        cheekTint = Color(0xFFFF7AA2)
    ),
    AMBER(
        key = "AMBER",
        labelRes = R.string.mcq_mascot_color_amber,
        primary = Color(0xFFFFCA28),
        secondary = Color(0xFFEF6C00),
        hairAccent = Color(0xFFFFE57F),
        glow = Color(0xFFFFD54F),
        cheekTint = Color(0xFFFF9E80)
    ),
    EMERALD(
        key = "EMERALD",
        labelRes = R.string.mcq_mascot_color_emerald,
        primary = Color(0xFF34D399),
        secondary = Color(0xFF047857),
        hairAccent = Color(0xFFA7F3D0),
        glow = Color(0xFF6EE7B7),
        cheekTint = Color(0xFFFF8A9B)
    ),
    CRIMSON(
        key = "CRIMSON",
        labelRes = R.string.mcq_mascot_color_crimson,
        primary = Color(0xFFFF5E5E),
        secondary = Color(0xFFC62828),
        hairAccent = Color(0xFFFFB4B4),
        glow = Color(0xFFFF7A7A),
        cheekTint = Color(0xFFFF8A80)
    );

    companion object {
        fun fromKey(key: String?): MascotPalette {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: TEAL
        }
    }
}

enum class MascotMood {
    HERO_ENTRY,
    IDLE,
    THINKING,
    LISTENING,
    SPEAKING,
    HAPPY_JUMP,
    SAD_POUT,
    COMFORT,
    RESULT_TROPHY,
    RESULT_CLAP,
    RESULT_CHEER,
    RESULT_HUG,
    PULL_EXPAND
}

data class MascotConfig(
    val gender: MascotGender = MascotGender.GIRL,
    val palette: MascotPalette = MascotPalette.TEAL,
    val studentName: String = "",
    val customGreeting: String = ""
)

data class McqGradeInfo(
    val grade: String,
    val percentage: Int,
    val accentColor: Color,
    val labelBn: String,
    val resultMood: MascotMood
)

/**
 * Bangladesh Standard Grading Scale (A+ >= 80, A >= 70, A- >= 60, B >= 50, C >= 40, D >= 33, F < 33).
 */
fun computeMcqGrade(correct: Int, total: Int): McqGradeInfo {
    val safeTotal = total.coerceAtLeast(1)
    val pct = ((correct.coerceIn(0, safeTotal) * 100f) / safeTotal).toInt()
    return when {
        pct >= 80 -> McqGradeInfo("A+", pct, Color(0xFF4CAF50), "অসাধারণ! (GPA 5.0)", MascotMood.RESULT_TROPHY)
        pct >= 70 -> McqGradeInfo("A", pct, Color(0xFF26C6DA), "দারুণ ফলাফল! (GPA 4.0)", MascotMood.RESULT_TROPHY)
        pct >= 60 -> McqGradeInfo("A-", pct, Color(0xFF42A5F5), "খুব ভালো! (GPA 3.5)", MascotMood.RESULT_CLAP)
        pct >= 50 -> McqGradeInfo("B", pct, Color(0xFF9C7CFA), "ভালো প্রস্তুতি! (GPA 3.0)", MascotMood.RESULT_CLAP)
        pct >= 40 -> McqGradeInfo("C", pct, Color(0xFFFFCA28), "আরও ভালো করা যাবে! (GPA 2.0)", MascotMood.RESULT_CHEER)
        pct >= 33 -> McqGradeInfo("D", pct, Color(0xFFFF9800), "পাস! একটু চেষ্টা বাড়াও (GPA 1.0)", MascotMood.RESULT_CHEER)
        else -> McqGradeInfo("F", pct, Color(0xFFFF5252), "হাল ছেড়ো না, আবার চেষ্টা করো!", MascotMood.RESULT_HUG)
    }
}
