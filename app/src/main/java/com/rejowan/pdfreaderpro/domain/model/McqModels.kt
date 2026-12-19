package com.rejowan.pdfreaderpro.domain.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.util.UUID

import kotlin.random.Random

enum class ExamMode {
    PRACTICE,
    EXAM,
    BATTLE
}

@Serializable
data class McqQuestion(
    val id: String = UUID.randomUUID().toString(),
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String = "",
    val chapter: String = ""
) {
    /**
     * Returns a copy whose non-blank options are shuffled cleanly while remapping [correctIndex]
     * so the exact same correct answer text remains selected as correct.
     */
    fun withShuffledOptions(random: Random = Random.Default): McqQuestion {
        val safeCorrect = correctIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0))
        val nonBlankTagged = options.mapIndexedNotNull { idx, raw ->
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) null else (idx == safeCorrect) to trimmed
        }
        if (nonBlankTagged.size < 2) return this

        val shuffled = nonBlankTagged.shuffled(random)
        val newCorrectIndex = shuffled.indexOfFirst { it.first }.coerceAtLeast(0)
        return copy(
            options = shuffled.map { it.second },
            correctIndex = newCorrectIndex
        )
    }
}

/**
 * Builds the active quiz session list without mutating the source exam paper:
 * optionally shuffles question order, caps to [maxCount], and optionally shuffles
 * each question's options while preserving accurate [McqQuestion.correctIndex] mapping.
 */
fun buildQuizSessionQuestions(
    pool: List<McqQuestion>,
    shuffleQuestions: Boolean,
    shuffleOptions: Boolean,
    maxCount: Int,
    random: Random = Random.Default
): List<McqQuestion> {
    if (pool.isEmpty()) return emptyList()
    val ordered = if (shuffleQuestions) pool.shuffled(random) else pool
    val limited = ordered.take(maxCount.coerceIn(1, pool.size))
    return if (shuffleOptions) {
        limited.map { it.withShuffledOptions(random) }
    } else {
        limited
    }
}

@Serializable
data class McqExamPaper(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val subject: String,
    val chapter: String = "",
    val description: String = "",
    val durationMinutes: Int = 10,
    val timerSeconds: Int = durationMinutes * 60,
    val questions: List<McqQuestion>,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isBuiltIn: Boolean = false
) {
    val effectiveTimerSeconds: Int
        get() = when {
            timerSeconds > 0 -> timerSeconds
            durationMinutes > 0 -> durationMinutes * 60
            else -> 600
        }
}

object McqJsonCodec {
    private val prettyJson = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun encode(paper: McqExamPaper): String {
        val letters = listOf("A", "B", "C", "D")
        val obj = buildJsonObject {
            put("id", paper.id)
            put("title", paper.title.trim())
            put("subject", paper.subject.trim())
            put("chapter", paper.chapter.trim())
            put("description", paper.description.trim())
            put("durationMinutes", paper.durationMinutes.coerceAtLeast(1))
            put("timerSeconds", paper.effectiveTimerSeconds)
            put("questions", buildJsonArray {
                paper.questions.forEach { q ->
                    add(buildJsonObject {
                        put("id", q.id)
                        put("question", q.question.trim())
                        put("options", buildJsonArray {
                            q.options.forEach { opt -> add(JsonPrimitive(opt.trim())) }
                        })
                        val safeIdx = q.correctIndex.coerceIn(0, (q.options.size - 1).coerceAtLeast(0))
                        put("correctIndex", safeIdx)
                        put("correctOption", letters.getOrElse(safeIdx) { "A" })
                        if (q.explanation.isNotBlank()) put("explanation", q.explanation.trim())
                        if (q.chapter.isNotBlank()) put("chapter", q.chapter.trim())
                    })
                }
            })
        }
        return prettyJson.encodeToString(JsonElement.serializer(), obj)
    }

    fun parseSingle(raw: String): Result<McqExamPaper> = parseAll(raw).mapCatching { list ->
        list.firstOrNull() ?: throw IllegalArgumentException("No valid exam found in JSON.")
    }

    fun parseAll(raw: String): Result<List<McqExamPaper>> = runCatching {
        val trimmed = raw.trim()
        require(trimmed.isNotEmpty()) { "JSON input is empty." }
        val root = prettyJson.parseToJsonElement(trimmed)
        val examObjects: List<JsonObject> = when (root) {
            is JsonObject -> {
                val nested = root["exams"] ?: root["papers"] ?: root["quizzes"]
                if (nested is JsonArray) {
                    nested.map { it.jsonObject }
                } else {
                    listOf(root)
                }
            }
            is JsonArray -> root.map { it.jsonObject }
            else -> throw IllegalArgumentException("JSON root must be an object or array.")
        }

        val parsed = examObjects.map { parsePaperObject(it) }
        require(parsed.isNotEmpty()) { "No exam objects found in JSON." }
        parsed
    }

    private fun parsePaperObject(obj: JsonObject): McqExamPaper {
        val title = obj.str("title", "examTitle", "name")
        val subject = obj.str("subject", "topic", "course").ifBlank { "General" }
        val chapter = obj.str("chapter", "unit", "lesson")
        val description = obj.str("description", "desc", "instructions")
        val id = obj.str("id").ifBlank { UUID.randomUUID().toString() }

        val rawTimerSeconds = obj.int("timerSeconds", "durationSeconds", "timeLimitSeconds")
        val rawMinutes = obj.int("durationMinutes", "timerMinutes", "timeLimitMinutes", "duration", "timer")
        val durationMinutes = when {
            rawMinutes != null && rawMinutes > 0 -> rawMinutes
            rawTimerSeconds != null && rawTimerSeconds > 0 -> ((rawTimerSeconds + 59) / 60).coerceAtLeast(1)
            else -> 10
        }
        val timerSeconds = when {
            rawTimerSeconds != null && rawTimerSeconds > 0 -> rawTimerSeconds
            rawMinutes != null && rawMinutes > 0 -> rawMinutes * 60
            else -> durationMinutes * 60
        }

        val rawQuestions = (obj["questions"] ?: obj["mcqs"] ?: obj["items"]) as? JsonArray
            ?: throw IllegalArgumentException("Missing 'questions' array in JSON.")

        val questions = rawQuestions.mapIndexedNotNull { idx, elem ->
            val qObj = elem as? JsonObject ?: return@mapIndexedNotNull null
            parseQuestionObject(qObj, chapter, idx)
        }
        require(questions.isNotEmpty()) { "Exam must contain at least 1 valid MCQ with options." }

        val effectiveTitle = title.ifBlank {
            if (chapter.isNotBlank()) "$subject — $chapter" else "$subject Practice Set"
        }

        return McqExamPaper(
            id = id,
            title = effectiveTitle,
            subject = subject,
            chapter = chapter,
            description = description,
            durationMinutes = durationMinutes,
            timerSeconds = timerSeconds,
            questions = questions,
            createdAt = obj.long("createdAt") ?: System.currentTimeMillis(),
            updatedAt = obj.long("updatedAt") ?: System.currentTimeMillis(),
            isBuiltIn = false
        )
    }

    private fun parseQuestionObject(obj: JsonObject, fallbackChapter: String, index: Int): McqQuestion? {
        val questionText = obj.str("question", "prompt", "text", "q")
        if (questionText.isBlank()) return null

        val options = extractOptions(obj)
        if (options.size < 2) return null

        val paddedOptions = if (options.size < 4) {
            options + List(4 - options.size) { "" }
        } else {
            options.take(4)
        }

        val correctIdx = resolveCorrectIndex(obj, paddedOptions)
        val explanation = obj.str("explanation", "reason", "solution", "note", "feedback")
        val qChapter = obj.str("chapter", "topic", "unit").ifBlank { fallbackChapter }
        val qId = obj.str("id").ifBlank { "q_${index + 1}_${UUID.randomUUID().toString().take(6)}" }

        return McqQuestion(
            id = qId,
            question = questionText,
            options = paddedOptions,
            correctIndex = correctIdx.coerceIn(0, (paddedOptions.size - 1).coerceAtLeast(0)),
            explanation = explanation,
            chapter = qChapter
        )
    }

    private fun extractOptions(obj: JsonObject): List<String> {
        val optionsElem = obj["options"] ?: obj["choices"]
        if (optionsElem is JsonArray) {
            return optionsElem.mapNotNull { it.jsonPrimitive.contentOrNull?.trim() }.filter { it.isNotEmpty() }
        }
        if (optionsElem is JsonObject) {
            val keys = listOf("A", "a", "B", "b", "C", "c", "D", "d")
            val collected = mutableListOf<String>()
            for (pair in keys.chunked(2)) {
                val value = optionsElem[pair[0]]?.jsonPrimitive?.contentOrNull
                    ?: optionsElem[pair[1]]?.jsonPrimitive?.contentOrNull
                if (!value.isNullOrBlank()) collected += value.trim()
            }
            if (collected.isNotEmpty()) return collected
        }

        val flat = listOf(
            obj.str("optionA", "a", "A", "optA"),
            obj.str("optionB", "b", "B", "optB"),
            obj.str("optionC", "c", "C", "optC"),
            obj.str("optionD", "d", "D", "optD")
        ).filter { it.isNotBlank() }
        return flat
    }

    private fun resolveCorrectIndex(obj: JsonObject, options: List<String>): Int {
        val idxVal = obj.int("correctIndex", "answerIndex", "correct_index")
        if (idxVal != null && idxVal in options.indices) return idxVal

        val ansRaw = obj.str("correctOption", "correctAnswer", "answer", "correct", "ans").trim()
        if (ansRaw.isNotEmpty()) {
            when (ansRaw.uppercase()) {
                "A", "OPTION A", "1" -> return 0
                "B", "OPTION B", "2" -> return 1.coerceAtMost(options.lastIndex)
                "C", "OPTION C", "3" -> return 2.coerceAtMost(options.lastIndex)
                "D", "OPTION D", "4" -> return 3.coerceAtMost(options.lastIndex)
            }
            val numeric = ansRaw.toIntOrNull()
            if (numeric != null) {
                if (numeric in options.indices) return numeric
                if ((numeric - 1) in options.indices) return numeric - 1
            }
            val exactMatch = options.indexOfFirst { it.equals(ansRaw, ignoreCase = true) }
            if (exactMatch >= 0) return exactMatch
        }
        return 0
    }

    private fun JsonObject.str(vararg keys: String): String {
        for (k in keys) {
            val prim = this[k] as? JsonPrimitive ?: continue
            val value = prim.contentOrNull
            if (!value.isNullOrBlank()) return value.trim()
        }
        return ""
    }

    private fun JsonObject.int(vararg keys: String): Int? {
        for (k in keys) {
            val prim = this[k] as? JsonPrimitive ?: continue
            prim.intOrNull?.let { return it }
            val text = prim.contentOrNull ?: continue
            Regex("""\d+""").find(text)?.value?.toIntOrNull()?.let { return it }
        }
        return null
    }

    private fun JsonObject.long(vararg keys: String): Long? {
        for (k in keys) {
            val prim = this[k] as? JsonPrimitive ?: continue
            prim.contentOrNull?.toLongOrNull()?.let { return it }
        }
        return null
    }

    fun sampleJsonTemplate(): String {
        val sample = McqExamPaper(
            id = "sample_physics_motion",
            title = "Motion & Newton's Laws Model Test",
            subject = "Physics",
            chapter = "Chapter 3: Force & Motion",
            description = "Classroom live quiz on force, acceleration, and momentum.",
            durationMinutes = 5,
            timerSeconds = 300,
            questions = listOf(
                McqQuestion(
                    id = "q_1",
                    question = "What is the SI unit of force?",
                    options = listOf("Joule (J)", "Newton (N)", "Watt (W)", "Pascal (Pa)"),
                    correctIndex = 1,
                    explanation = "Force = mass × acceleration (kg·m/s²), which is defined as 1 Newton (N). Joule is energy, Watt is power, and Pascal is pressure.",
                    chapter = "Chapter 3: Force & Motion"
                ),
                McqQuestion(
                    id = "q_2",
                    question = "Which law of motion defines inertia?",
                    options = listOf("Newton's First Law", "Newton's Second Law", "Newton's Third Law", "Law of Gravitation"),
                    correctIndex = 0,
                    explanation = "Newton's First Law states that an object remains at rest or in uniform motion unless acted upon by an external net force—this property is inertia.",
                    chapter = "Chapter 3: Force & Motion"
                )
            )
        )
        return encode(sample)
    }

    fun builtInStarterExams(): List<McqExamPaper> = listOf(
        McqExamPaper(
            id = "starter_bangla_grammar",
            title = "বাংলা ব্যাকরণ ও সাহিত্য — ক্লাস কুইজ",
            subject = "বাংলা",
            chapter = "সন্ধি, সমাস ও সাহিত্য",
            description = "টিভিতে লাইভ ক্লাস ও প্র্যাক্টিসের জন্য বাংলা ফন্ট-সমৃদ্ধ নমুনা কুইজ।",
            durationMinutes = 5,
            timerSeconds = 300,
            isBuiltIn = true,
            questions = listOf(
                McqQuestion(
                    id = "bn_1",
                    question = "‘সঞ্চয়’ শব্দের সঠিক সন্ধি-বিচ্ছেদ কোনটি?",
                    options = listOf("সম্ + চয়", "সন + চয়", "সং + চয়", "সম + চয়"),
                    correctIndex = 0,
                    explanation = "ম্-এর পর চ-বর্গীয় ধ্বনি থাকলে ম্ স্থানে অনুস্বার বা পরবর্তী বর্গের নাসিক্য (ঞ) হয়; তাই সম্ + চয় = সঞ্চয়।",
                    chapter = "সন্ধি"
                ),
                McqQuestion(
                    id = "bn_2",
                    question = "‘নীল যে অম্বর = নীলাম্বর’ — এটি কোন সমাসের উদাহরণ?",
                    options = listOf("তৎপুরুষ সমাস", "কর্মধারয় সমাস", "বহুব্রীহি সমাস", "দ্বন্দ্ব সমাস"),
                    correctIndex = 1,
                    explanation = "বিশেষণ ও বিশেষ্য পদে যে সমাস হয় এবং পরপদের অর্থ প্রধান থাকে, তাকে কর্মধারয় সমাস বলে।",
                    chapter = "সমাস"
                ),
                McqQuestion(
                    id = "bn_3",
                    question = "বাংলা গদ্যের জনক কাকে বলা হয়?",
                    options = listOf("রবীন্দ্রনাথ ঠাকুর", "বঙ্কিমচন্দ্র চট্টোপাধ্যায়", "ঈশ্বরচন্দ্র বিদ্যাসাগর", "মাইকেল মধুসূদন দত্ত"),
                    correctIndex = 2,
                    explanation = "বাংলা গদ্যে যতিচিহ্নের সুশৃঙ্খল ব্যবহার ও সাবলীল রূপদানের জন্য ঈশ্বরচন্দ্র বিদ্যাসাগরকে বাংলা গদ্যের জনক বলা হয়।",
                    chapter = "বাংলা সাহিত্য"
                ),
                McqQuestion(
                    id = "bn_4",
                    question = "বাংলা বর্ণমালায় মোট মাত্রাহীন বর্ণ কয়টি?",
                    options = listOf("৮টি", "১০টি", "১১টি", "৯টি"),
                    correctIndex = 1,
                    explanation = "স্বরবর্ণে ৪টি (এ, ঐ, ও, ঔ) এবং ব্যঞ্জনবর্ণে ৬টি (ঙ, ঞ, ৎ, ং, ঃ, ঁ) — মোট ১০টি বর্ণ মাত্রাহীন।",
                    chapter = "ধ্বনি ও বর্ণ"
                )
            )
        ),
        McqExamPaper(
            id = "starter_physics_force",
            title = "Laws of Motion — Quick Classroom Quiz",
            subject = "Physics",
            chapter = "Force & Motion",
            description = "Curated starter quiz ready for live TV classroom explanation.",
            durationMinutes = 5,
            timerSeconds = 300,
            isBuiltIn = true,
            questions = listOf(
                McqQuestion(
                    id = "phy_1",
                    question = "A body of mass 4 kg accelerates at 3 m/s². What is the net force acting on it?",
                    options = listOf("7 N", "12 N", "1.33 N", "24 N"),
                    correctIndex = 1,
                    explanation = "By Newton's Second Law, F = m × a = 4 kg × 3 m/s² = 12 N.",
                    chapter = "Force & Motion"
                ),
                McqQuestion(
                    id = "phy_2",
                    question = "Which physical quantity remains conserved when no external net force acts on a system?",
                    options = listOf("Linear momentum", "Acceleration", "Velocity", "Work done"),
                    correctIndex = 0,
                    explanation = "According to the Law of Conservation of Linear Momentum, total momentum stays constant if external net force is zero.",
                    chapter = "Force & Motion"
                ),
                McqQuestion(
                    id = "phy_3",
                    question = "When a rocket launches upward, its motion illustrates which law?",
                    options = listOf("Kepler's First Law", "Newton's Third Law", "Ohm's Law", "Boyle's Law"),
                    correctIndex = 1,
                    explanation = "Exhaust gases are pushed downward (action), and the gases push the rocket upward with an equal and opposite force (reaction).",
                    chapter = "Force & Motion"
                ),
                McqQuestion(
                    id = "phy_4",
                    question = "What happens to the kinetic energy of a car if its speed doubles?",
                    options = listOf("Becomes half", "Doubles", "Becomes four times", "Remains unchanged"),
                    correctIndex = 2,
                    explanation = "Kinetic energy KE = ½mv². Since velocity is squared, doubling v increases KE by 2² = 4 times.",
                    chapter = "Work & Energy"
                )
            )
        ),
        McqExamPaper(
            id = "starter_ict_logic",
            title = "Digital Logic & Number Systems",
            subject = "ICT",
            chapter = "Number System & Logic Gates",
            description = "Starter MCQ bank covering binary conversion and basic logic gates.",
            durationMinutes = 6,
            timerSeconds = 360,
            isBuiltIn = true,
            questions = listOf(
                McqQuestion(
                    id = "ict_1",
                    question = "What is the decimal value of the binary number (10110)₂?",
                    options = listOf("20", "22", "24", "18"),
                    correctIndex = 1,
                    explanation = "1×16 + 0×8 + 1×4 + 1×2 + 0×1 = 16 + 4 + 2 = 22.",
                    chapter = "Number Systems"
                ),
                McqQuestion(
                    id = "ict_2",
                    question = "Which logic gate outputs HIGH (1) only when ALL inputs are HIGH (1)?",
                    options = listOf("OR Gate", "NAND Gate", "AND Gate", "XOR Gate"),
                    correctIndex = 2,
                    explanation = "An AND gate follows multiplication logic (Y = A·B), so output is 1 only when every input is 1.",
                    chapter = "Logic Gates"
                ),
                McqQuestion(
                    id = "ict_3",
                    question = "Which two gates are known as universal gates?",
                    options = listOf("AND & OR", "NAND & NOR", "XOR & XNOR", "NOT & AND"),
                    correctIndex = 1,
                    explanation = "Any boolean function or other basic gate (AND, OR, NOT) can be constructed using only NAND or only NOR gates.",
                    chapter = "Logic Gates"
                )
            )
        )
    )
}
