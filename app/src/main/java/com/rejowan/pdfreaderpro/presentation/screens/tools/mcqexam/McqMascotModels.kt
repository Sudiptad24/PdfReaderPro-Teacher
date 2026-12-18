package com.rejowan.pdfreaderpro.presentation.screens.tools.mcqexam

import androidx.compose.ui.graphics.Color
import com.rejowan.pdfreaderpro.R

enum class MascotGender(val labelRes: Int) {
    GIRL(R.string.mcq_mascot_girl),
    BOY(R.string.mcq_mascot_boy),
    ROBO_CAT(R.string.mcq_mascot_robo_cat),
    NINJA(R.string.mcq_mascot_ninja),
    JESTER(R.string.mcq_mascot_jester),
    SKY_HERO(R.string.mcq_mascot_sky_hero),
    FOODIE_BUDDY(R.string.mcq_mascot_foodie_buddy),
    DRUM_BUDDY(R.string.mcq_mascot_drum_buddy);

    companion object {
        fun fromName(name: String?): MascotGender {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: GIRL
        }
    }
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
    CHECK_WATCH,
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
        pct >= 40 -> McqGradeInfo("C", pct, Color(0xFFFFCA28), "আরও ভালো হবে! (GPA 2.0)", MascotMood.RESULT_CHEER)
        pct >= 33 -> McqGradeInfo("D", pct, Color(0xFFFF9800), "পাস! একটু চেষ্টা বাড়াও", MascotMood.RESULT_CHEER)
        else -> McqGradeInfo("F", pct, Color(0xFFFF5252), "হাল ছেড়ো না, আবার চেষ্টা করো!", MascotMood.RESULT_HUG)
    }
}

/**
 * Pre-generated varied warm Bangladeshi-teacher commentary phrases tailored to score band & student name.
 */
fun buildBengaliTeacherAdvice(
    grade: String,
    studentName: String,
    correct: Int,
    total: Int,
    wrong: Int,
    skipped: Int,
    variantSeed: Int = kotlin.math.abs(System.nanoTime().toInt())
): String {
    val name = studentName.trim().ifBlank { "প্রিয় শিক্ষার্থী" }
    val mistakes = wrong + skipped
    val pool = when (grade) {
        "A+" -> listOf(
            "শাবাশ $name! $total টির মধ্যে $correct টি সঠিক করে তুমি সত্যিই দারুণ মেধার পরিচয় দিয়েছো। এভাবেই মনোযোগ ধরে রাখো, সাফল্য তোমার সাথেই আছে!",
            "অসাধারণ ফলাফল $name! তোমার প্রস্তুতি একদম চ্যাম্পিয়নের মতো। প্রতিদিন একটু রিভিশন করলে আরও ভালো করবে।",
            "খুবই গর্বিত বোধ করছি $name! $correct টি সঠিক উত্তর! ভুল থাকলে ব্যাখ্যাটা দেখে নিয়ে এগিয়ে যাও।"
        )
        "A" -> listOf(
            "খুবই ভালো করেছো $name! $total টির মধ্যে $correct টি সঠিক হয়েছে। আর মাত্র $mistakes টি প্রশ্ন একটু মনোযোগ দিয়ে দেখলেই A+ নিশ্চিত!",
            "দারুণ অগ্রগতি $name! তোমার ধারণা বেশ পরিষ্কার। যে প্রশ্নগুলো ভুল হয়েছে, ব্যাখ্যা পড়ে একবার ঝালিয়ে নাও।"
        )
        "A-" -> listOf(
            "ভালো চেষ্টা $name! $correct টি সঠিক উত্তর পেয়েছো। এখন $mistakes টি ভুল প্রশ্নের ব্যাখ্যাগুলো ভালো করে বুঝে নিলে পরের বার অনেক এগিয়ে যাবে।",
            "চমৎকার শুরু $name! আরেকটু অনুশীলন আর ধৈর্য ধরে প্রশ্ন পড়লে তুমি সহজেই শীর্ষে পৌঁছে যাবে।"
        )
        "B" -> listOf(
            "ভালো প্রস্তুতি $name! $total টির মধ্যে $correct টি সঠিক হয়েছে। ডানপাশের ব্যাখ্যাগুলো মন দিয়ে পড়ো, দেখবে পরের পরীক্ষায় ফলাফল আরও উজ্জ্বল হবে।",
            "তুমি ঠিক পথেই আছো $name! তাড়াহুড়ো না করে প্রশ্নটা ভালোভাবে বুঝে উত্তর দিলে ভুলগুলো অর্ধেকে নেমে আসবে।"
        )
        "C" -> listOf(
            "মন খারাপ করো না $name! $correct টি সঠিক হয়েছে, এটা ভালো ভিত্তি। এখন ভুলগুলো আবার অনুশীলন করো, তাহলেই আত্মবিশ্বাস বাড়বে।",
            "ধীরে ধীরে উন্নতি হচ্ছে $name! প্রতিটি ভুল উত্তরই আসলে নতুন কিছু শেখার সুযোগ। ব্যাখ্যাগুলো দেখে আবার চেষ্টা করো।"
        )
        "D" -> listOf(
            "পাস করেছো, অভিনন্দন $name! তবে তোমার ভেতরে আরও ভালো করার ক্ষমতা আছে। আজকের $mistakes টি ভুল প্রশ্ন মন দিয়ে পড়ে আবার পরীক্ষা দাও।",
            "হাল ছাড়ার কোনো কারণ নেই $name! ছোট ছোট লক্ষ্য নিয়ে প্রতিদিন ১০ মিনিট প্র্যাক্টিস করলেই দারুণ উন্নতি দেখবে।"
        )
        else -> listOf(
            "$name, একদম মন খারাপ করো না! বড় সাফল্যের শুরুতেই এমন হতে পারে। এখন শান্ত মাথায় ব্যাখ্যাগুলো একবার পড়ো আর 'ভুলগুলো আবার' বাটনে চাপ দাও—আমি জানি পরের বার তুমি অবশ্যই পারবে!",
            "প্রিয় $name, এই নম্বর দেখে মোটেও ভেঙে পড়ো না! শিক্ষকের কথা শোনো—যে প্রশ্নগুলো কঠিন লেগেছে সেগুলোর ব্যাখ্যা বুঝে নিয়ে আবার চেষ্টা করো। তোমার পাশে আমি সবসময় আছি।",
            "সাহস রাখো $name! ভুল করা মানেই চেষ্টা করা। প্রতিটি ভুল থেকে শিখলে পরের কুইজেই তুমি সবাইকে চমকে দেবে!"
        )
    }
    return pool[kotlin.math.abs(variantSeed) % pool.size]
}

