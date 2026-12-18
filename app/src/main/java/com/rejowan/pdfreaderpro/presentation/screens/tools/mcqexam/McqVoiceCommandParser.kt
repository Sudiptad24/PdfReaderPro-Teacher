package com.rejowan.pdfreaderpro.presentation.screens.tools.mcqexam

import com.rejowan.pdfreaderpro.domain.model.McqQuestion
import java.util.Locale

enum class VoiceLanguageMode {
    AUTO,
    ENGLISH,
    BENGALI
}

enum class VoiceListenStatus {
    IDLE,
    LISTENING,
    PAUSED_FOR_TTS,
    MUTED,
    UNAVAILABLE,
    ERROR
}

sealed interface McqVoiceCommand {
    data class SelectOption(val optionIndex: Int) : McqVoiceCommand
    data object NextQuestion : McqVoiceCommand
    data object PreviousQuestion : McqVoiceCommand
    data object ClearAnswer : McqVoiceCommand
    data object SubmitExam : McqVoiceCommand
    data object ConfirmSubmit : McqVoiceCommand
    data object CancelSubmit : McqVoiceCommand
    data object RepeatQuestion : McqVoiceCommand
}

sealed interface McqResultVoiceCommand {
    data object RetryMistakes : McqResultVoiceCommand
    data object RetakeFullExam : McqResultVoiceCommand
    data object ToggleFullscreenReview : McqResultVoiceCommand
    data object ExpandFullscreenReview : McqResultVoiceCommand
    data object ExitFullscreenReview : McqResultVoiceCommand
    data object BackToHub : McqResultVoiceCommand
}

data class ParsedVoiceMatch(
    val command: McqVoiceCommand,
    val matchedTranscript: String
)

object McqVoiceCommandParser {

    private val fillerTokens = setOf(
        "please", "pls", "hey", "the", "choose", "pick", "select", "mark", "answer", "option",
        "number", "no", "letter",
        "দয়া", "করে", "দয়া", "অপশন", "উত্তর", "নম্বর", "নাম্বার", "বাছাই", "করো", "দাও"
    )

    private val confirmPhrases = setOf(
        "yes", "yeah", "yep", "confirm", "confirmed", "ok", "okay", "sure", "submit", "finish",
        "হ্যাঁ", "হ্যা", "জি", "জ্বি", "ঠিক আছে", "কনফার্ম", "জমা দাও", "সাবমিট", "নিশ্চিত"
    )

    private val cancelPhrases = setOf(
        "no", "nope", "cancel", "stop", "wait", "back", "nevermind", "never mind",
        "না", "বাতিল", "থাক", "ক্যানসেল", "থামো"
    )

    private val submitPhrases = setOf(
        "submit", "submit exam", "submit test", "finish", "finish exam", "finish test",
        "end exam", "end test", "complete exam", "complete", "done",
        "জমা", "জমা দাও", "সাবমিট", "সাবমিট করো", "পরীক্ষা শেষ", "শেষ করো", "ফিনিশ"
    )

    private val clearPhrases = setOf(
        "clear", "clear answer", "clear option", "clear selection", "reset", "reset answer",
        "unselect", "deselect", "remove", "remove answer", "erase", "undo",
        "মুছে", "মুছে ফেলো", "মুছো", "ক্লিয়ার", "ক্লিয়ার", "বাদ দাও", "রিসেট"
    )

    private val previousPhrases = setOf(
        "previous", "prev", "previous question", "last question", "go back", "back", "before",
        "আগের", "আগের প্রশ্ন", "পূর্বের", "পূর্বের প্রশ্ন", "পেছনে", "পিছনে", "প্রিভিয়াস", "প্রিভিয়াস", "ব্যাক"
    )

    private val nextPhrases = setOf(
        "next", "next question", "go next", "move next", "forward", "skip", "skip question",
        "পরের", "পরের প্রশ্ন", "পরবর্তী", "পরবর্তী প্রশ্ন", "নেক্সট", "আগে যাও", "সামনে যাও"
    )

    private val repeatPhrases = setOf(
        "repeat", "repeat question", "read", "read again", "read aloud", "read question", "speak",
        "আবার পড়ো", "আবার পড়ো", "পড়ো", "পড়ো", "আবার বলো", "রিপিট", "শোনাও"
    )

    private val retryMistakesPhrases = setOf(
        "retry", "retry mistake", "retry mistakes", "mistakes again", "try mistakes",
        "wrong again", "fix mistakes", "practice mistakes", "repeat mistakes",
        "ভুলগুলো আবার", "ভুল আবার", "ভুলগুলো", "আবার ভুল", "ভুল প্রশ্ন আবার", "ভুলগুলো দাও", "রিট্রাই"
    )

    private val retakeFullPhrases = setOf(
        "retake", "retake full", "retake full exam", "retake exam", "retake quiz",
        "full exam", "full quiz", "start again", "try again", "new exam", "take again",
        "আবার পরীক্ষা নাও", "আবার পরীক্ষা দাও", "আবার পরীক্ষা", "সম্পূর্ণ আবার",
        "পুরো পরীক্ষা আবার", "আবার শুরু", "আবার দাও", "রিটেক"
    )

    private val expandFullscreenPhrases = setOf(
        "fullscreen", "full screen", "expand", "expand review", "zoom", "zoom in", "big",
        "make bigger", "maximize", "open fullscreen",
        "ফুলস্ক্রিন", "ফুল স্ক্রিন", "বড় করো", "বড় করো", "বড়", "বড়", "পুরো স্ক্রিন"
    )

    private val exitFullscreenPhrases = setOf(
        "exit fullscreen", "exit full screen", "close fullscreen", "minimize", "normal",
        "shrink", "small", "show score", "scorecard", "unzoom", "restore",
        "ছোট করো", "স্বাভাবিক", "স্কোর দেখাও", "ফুলস্ক্রিন বন্ধ", "কমাও"
    )

    private val backToHubPhrases = setOf(
        "hub", "exam hub", "home", "setup", "exit", "back to hub", "back to setup", "menu", "leave",
        "এক্সাম হাব", "হাব", "হোম", "ফিরে যাও", "বের হও", "সেটআপ", "মেনু"
    )

    private val optionExplicitMap: Map<String, Int> = mapOf(
        // Option A (0) — English, Bengali, numerals, slurred STT homophones
        "a" to 0, "alpha" to 0, "alfa" to 0, "eh" to 0, "ay" to 0, "ey" to 0, "ei" to 0, "ae" to 0, "aa" to 0, "ah" to 0,
        "1" to 0, "one" to 0, "won" to 0, "wan" to 0, "first" to 0, "1st" to 0, "ek" to 0, "ak" to 0, "eck" to 0,
        "ক" to 0, "কা" to 0, "কো" to 0, "কে" to 0, "এ" to 0, "এই" to 0, "অ্যা" to 0, "আই" to 0, "আ" to 0,
        "১" to 0, "এক" to 0, "ইক" to 0, "এএক" to 0, "প্রথম" to 0, "ওয়ান" to 0, "ওয়ান" to 0,
        "ko" to 0, "ka" to 0, "k" to 0, "ke" to 0,
        // Option B (1)
        "b" to 1, "bravo" to 1, "beta" to 1, "be" to 1, "bee" to 1, "bi" to 1, "beee" to 1, "bii" to 1,
        "v" to 1, "vi" to 1, "vee" to 1, "we" to 1, "pea" to 1, "bay" to 1,
        "2" to 1, "two" to 1, "second" to 1, "2nd" to 1, "dui" to 1, "doo" to 1, "tu" to 1, "tue" to 1,
        "খ" to 1, "খা" to 1, "খো" to 1, "খে" to 1, "বি" to 1, "বী" to 1, "বে" to 1, "ভি" to 1, "ভী" to 1,
        "২" to 1, "দুই" to 1, "দু" to 1, "দুয়ে" to 1, "দ্বিতীয়" to 1, "দ্বিতীয়" to 1, "টু" to 1,
        "kho" to 1, "kha" to 1, "kh" to 1,
        // Option C (2)
        "c" to 2, "charlie" to 2, "see" to 2, "sea" to 2, "si" to 2, "cee" to 2, "she" to 2, "ci" to 2,
        "3" to 2, "three" to 2, "tree" to 2, "free" to 2, "third" to 2, "3rd" to 2, "tin" to 2, "teen" to 2, "theen" to 2,
        "গ" to 2, "গা" to 2, "গো" to 2, "গে" to 2, "সি" to 2, "সী" to 2, "ছি" to 2, "ছী" to 2, "শি" to 2, "সে" to 2, "স" to 2,
        "৩" to 2, "তিন" to 2, "তীণ" to 2, "তিনন" to 2, "তৃতীয়" to 2, "তৃতীয়" to 2, "থ্রি" to 2, "থ্রী" to 2, "ট্রি" to 2,
        "go" to 2, "ga" to 2, "g" to 2,
        // Option D (3)
        "d" to 3, "delta" to 3, "dee" to 3, "di" to 3, "day" to 3, "de" to 3, "tea" to 3, "tee" to 3, "ti" to 3,
        "4" to 3, "four" to 3, "fourth" to 3, "4th" to 3, "char" to 3, "chaar" to 3, "car" to 3, "far" to 3, "fore" to 3,
        "ঘ" to 3, "ঘা" to 3, "ঘো" to 3, "ঘে" to 3, "ডি" to 3, "ডী" to 3, "দে" to 3, "টি" to 3, "টী" to 3, "দি" to 3, "দী" to 3, "ধি" to 3, "ধী" to 3, "দ" to 3,
        "৪" to 3, "চার" to 3, "চাৰ" to 3, "চারি" to 3, "চতুর্থ" to 3, "ফোর" to 3, "ফর" to 3,
        "gho" to 3, "gha" to 3, "gh" to 3
    )

    private val optionPrefixedPairMap: Map<String, Int> = mapOf(
        "to" to 1, "too" to 1, "the" to 3, "for" to 3, "an" to 0, "hey" to 0, "ই" to 0, "অ" to 0
    )

    // Short fuzzy phonetic anchors used only when exact map didn't match (prevents noise misfires)
    private val fuzzyOptionAnchors: List<Pair<String, Int>> = listOf(
        "alpha" to 0, "alfa" to 0, "first" to 0, "prathom" to 0, "প্রথম" to 0,
        "bravo" to 1, "beta" to 1, "second" to 1, "dwitio" to 1, "দ্বিতীয়" to 1, "দ্বিতীয়" to 1,
        "charlie" to 2, "three" to 2, "third" to 2, "তৃতীয়" to 2, "তৃতীয়" to 2,
        "delta" to 3, "four" to 3, "fourth" to 3, "চতুর্থ" to 3,
        "ফোর" to 3, "থ্রি" to 2, "ওয়ান" to 0, "ওয়ান" to 0
    )

    fun parseHypotheses(
        hypotheses: List<String>,
        currentQuestion: McqQuestion?,
        isPendingSubmitConfirm: Boolean
    ): ParsedVoiceMatch? {
        for (raw in hypotheses) {
            val cmd = parseSingle(raw, currentQuestion, isPendingSubmitConfirm)
            if (cmd != null) {
                return ParsedVoiceMatch(command = cmd, matchedTranscript = raw.trim())
            }
        }
        return null
    }

    fun parseSingle(
        rawTranscript: String,
        currentQuestion: McqQuestion?,
        isPendingSubmitConfirm: Boolean
    ): McqVoiceCommand? {
        val cleaned = normalizeText(rawTranscript)
        if (cleaned.isBlank()) return null

        // 1. Handle confirmation state first so "Yes/No" works cleanly.
        if (isPendingSubmitConfirm) {
            if (cleaned in confirmPhrases || containsAnyPhrase(cleaned, confirmPhrases)) {
                return McqVoiceCommand.ConfirmSubmit
            }
            if (cleaned in cancelPhrases || containsAnyPhrase(cleaned, cancelPhrases)) {
                return McqVoiceCommand.CancelSubmit
            }
        }

        // 2. Navigation & control commands
        if (matchesCommandSet(cleaned, submitPhrases)) return McqVoiceCommand.SubmitExam
        if (matchesCommandSet(cleaned, clearPhrases)) return McqVoiceCommand.ClearAnswer
        if (matchesCommandSet(cleaned, previousPhrases)) return McqVoiceCommand.PreviousQuestion
        if (matchesCommandSet(cleaned, nextPhrases)) return McqVoiceCommand.NextQuestion
        if (matchesCommandSet(cleaned, repeatPhrases)) return McqVoiceCommand.RepeatQuestion

        // 3. Explicit Option A/B/C/D or ক/খ/গ/ঘ or 1/2/3/4
        parseExplicitOption(cleaned)?.let { idx ->
            val maxOptions = currentQuestion?.options?.count { it.isNotBlank() } ?: 4
            if (idx in 0 until maxOptions) {
                return McqVoiceCommand.SelectOption(idx)
            }
        }

        // 4. Spoken option text match (when the speaker speaks the actual answer words)
        if (currentQuestion != null) {
            matchSpokenOptionText(cleaned, currentQuestion)?.let { idx ->
                return McqVoiceCommand.SelectOption(idx)
            }
        }

        return null
    }

    fun parseResultHypotheses(hypotheses: List<String>): McqResultVoiceCommand? {
        for (raw in hypotheses) {
            val cmd = parseResultSingle(raw)
            if (cmd != null) return cmd
        }
        return null
    }

    fun parseResultSingle(rawTranscript: String): McqResultVoiceCommand? {
        val cleaned = normalizeText(rawTranscript)
        if (cleaned.isBlank()) return null

        // Check exit-fullscreen before expand-fullscreen so "exit fullscreen" matches properly.
        if (matchesCommandSet(cleaned, exitFullscreenPhrases) ||
            containsAnyPhrase(cleaned, setOf("exit fullscreen", "exit full screen", "ছোট করো", "ফুলস্ক্রিন বন্ধ", "স্কোর দেখাও"))
        ) {
            return McqResultVoiceCommand.ExitFullscreenReview
        }
        if (matchesCommandSet(cleaned, expandFullscreenPhrases) ||
            containsAnyPhrase(cleaned, setOf("fullscreen", "full screen", "ফুলস্ক্রিন", "ফুল স্ক্রিন", "বড় করো", "বড় করো"))
        ) {
            return McqResultVoiceCommand.ExpandFullscreenReview
        }
        if (matchesCommandSet(cleaned, retryMistakesPhrases) ||
            containsAnyPhrase(cleaned, setOf("retry mistake", "retry mistakes", "ভুলগুলো আবার", "ভুল আবার", "ভুলগুলো", "আবার ভুল"))
        ) {
            return McqResultVoiceCommand.RetryMistakes
        }
        if (matchesCommandSet(cleaned, retakeFullPhrases) ||
            containsAnyPhrase(cleaned, setOf("retake", "full exam", "আবার পরীক্ষা নাও", "আবার পরীক্ষা দাও", "আবার পরীক্ষা", "আবার দাও", "রিটেক"))
        ) {
            return McqResultVoiceCommand.RetakeFullExam
        }
        if (matchesCommandSet(cleaned, backToHubPhrases) ||
            containsAnyPhrase(cleaned, setOf("exam hub", "এক্সাম হাব", "ফিরে যাও", "বের হও"))
        ) {
            return McqResultVoiceCommand.BackToHub
        }
        return null
    }

    fun buildQuestionSpeechText(
        question: McqQuestion,
        questionNumber: Int,
        preferredMode: VoiceLanguageMode
    ): String {
        val useBengali = when (preferredMode) {
            VoiceLanguageMode.BENGALI -> true
            VoiceLanguageMode.ENGLISH -> false
            VoiceLanguageMode.AUTO -> hasBengaliScript(question.question) ||
                question.options.any { hasBengaliScript(it) }
        }

        val letters = if (useBengali) listOf("ক", "খ", "গ", "ঘ") else listOf("A", "B", "C", "D")
        return buildString {
            if (useBengali) {
                append("প্রশ্ন $questionNumber। ")
                append(question.question)
                append("। ")
                question.options.forEachIndexed { idx, opt ->
                    if (opt.isNotBlank() && idx < letters.size) {
                        append("অপশন ${letters[idx]}: $opt। ")
                    }
                }
            } else {
                append("Question $questionNumber. ")
                append(question.question)
                append(". ")
                question.options.forEachIndexed { idx, opt ->
                    if (opt.isNotBlank() && idx < letters.size) {
                        append("Option ${letters[idx]}: $opt. ")
                    }
                }
            }
        }.trim()
    }

    fun hasBengaliScript(text: String): Boolean = text.any { it in '\u0980'..'\u09FF' }

    private fun parseExplicitOption(cleaned: String): Int? {
        optionExplicitMap[cleaned]?.let { return it }

        // Handle ultra-short casual single-character/two-character pronunciations directly
        // even when spoken with surrounding vowel noise or trailing Bengali hosonto/chandrabindu.
        val compacted = cleaned.replace("ঁ", "").replace("্", "").trim()
        optionExplicitMap[compacted]?.let { return it }

        val rawTokens = cleaned.split(' ').filter { it.isNotBlank() }
        if (rawTokens.isEmpty()) return null

        val hadPrefixWord = rawTokens.any {
            it == "option" || it == "answer" || it == "number" || it == "no" ||
                it == "অপশন" || it == "উত্তর" || it == "নম্বর" || it == "নাম্বার" || it == "নং"
        }

        // Remove common prefix/filler words except "no" if alone.
        val strippedTokens = rawTokens.filterNot { it in fillerTokens || it == "নং" || it == "টা" || it == "টি" }
        if (strippedTokens.size == 1) {
            val single = strippedTokens.first()
            optionExplicitMap[single]?.let { return it }
            val singleClean = single.replace("ঁ", "").replace("্", "")
            optionExplicitMap[singleClean]?.let { return it }
            if (hadPrefixWord || single in setOf("to", "too", "for")) {
                optionPrefixedPairMap[single]?.let { return it }
                optionPrefixedPairMap[singleClean]?.let { return it }
            }
            // Mildly slurred phonetic fallback for single token (distance <= 1 for 4+ char words)
            fuzzyMatchOptionToken(singleClean)?.let { return it }
        }

        // Handle short forms like "option b", "a please", "ক নম্বর", "answer c", "এ হবে", "দুই দাও"
        if (rawTokens.size <= 4 && strippedTokens.isNotEmpty()) {
            val candidateTokens = strippedTokens.filterNot { it == "হবে" || it == "হচ্ছে" || it == "নাকি" || it == "না" || it == "is" || it == "it" }
            if (candidateTokens.size in 1..2) {
                for (tok in candidateTokens) {
                    optionExplicitMap[tok]?.let { return it }
                    val tClean = tok.replace("ঁ", "").replace("্", "")
                    optionExplicitMap[tClean]?.let { return it }
                    if (hadPrefixWord) {
                        optionPrefixedPairMap[tok]?.let { return it }
                    }
                }
                if (candidateTokens.size == 1) {
                    fuzzyMatchOptionToken(candidateTokens.first())?.let { return it }
                }
            }
        }

        return null
    }

    private fun fuzzyMatchOptionToken(token: String): Int? {
        if (token.length < 3) return null
        var bestIdx = -1
        var bestDist = Int.MAX_VALUE
        for ((anchor, idx) in fuzzyOptionAnchors) {
            val maxAllowed = if (anchor.length >= 5) 2 else 1
            val dist = levenshteinDistance(token, anchor)
            if (dist <= maxAllowed && dist < bestDist) {
                bestDist = dist
                bestIdx = idx
            }
        }
        return if (bestIdx >= 0) bestIdx else null
    }

    private fun levenshteinDistance(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(
                    curr[j - 1] + 1,
                    prev[j] + 1,
                    prev[j - 1] + cost
                )
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }

    private fun matchSpokenOptionText(cleaned: String, question: McqQuestion): Int? {
        val spokenTokens = cleaned.split(' ')
            .filter { it.isNotBlank() && it !in fillerTokens }
        if (spokenTokens.isEmpty()) return null
        val meaningfulSpoken = spokenTokens.joinToString(" ")
        if (meaningfulSpoken.length < 3) return null

        var bestIndex = -1
        var bestScore = 0.0
        var secondBestScore = 0.0

        question.options.forEachIndexed { idx, rawOption ->
            if (rawOption.isBlank()) return@forEachIndexed
            val normOption = normalizeText(rawOption)
            if (normOption.isBlank()) return@forEachIndexed

            val score = when {
                normOption == meaningfulSpoken || normOption == cleaned -> 1.0
                normOption.contains(meaningfulSpoken) && meaningfulSpoken.length >= 3 -> {
                    0.82 + (meaningfulSpoken.length.toDouble() / normOption.length.coerceAtLeast(1)) * 0.14
                }
                else -> {
                    val optTokens = normOption.split(' ').filter { it.isNotBlank() }.toSet()
                    if (optTokens.isEmpty()) 0.0 else {
                        val tokenScore = spokenTokens.sumOf { st ->
                            when {
                                st in optTokens -> 1.0
                                st.length >= 3 && optTokens.any { ot ->
                                    val maxEdits = if (maxOf(st.length, ot.length) >= 6) 2 else 1
                                    levenshteinDistance(st, ot) <= maxEdits
                                } -> 0.82
                                else -> 0.0
                            }
                        }
                        tokenScore / maxOf(spokenTokens.size, optTokens.size)
                    }
                }
            }

            if (score > bestScore) {
                secondBestScore = bestScore
                bestScore = score
                bestIndex = idx
            } else if (score > secondBestScore) {
                secondBestScore = score
            }
        }

        val isConfident = bestIndex >= 0 && bestScore >= 0.60 && (bestScore - secondBestScore) >= 0.12
        return if (isConfident) bestIndex else null
    }

    private fun matchesCommandSet(cleaned: String, phrases: Set<String>): Boolean {
        if (cleaned in phrases) return true
        val stripped = cleaned.split(' ')
            .filter { it.isNotBlank() && it != "please" && it != "দয়া" && it != "দয়া" && it != "করে" }
            .joinToString(" ")
        if (stripped in phrases) return true

        val tokens = stripped.split(' ').filter { it.isNotBlank() }
        if (tokens.size <= 3) {
            for (p in phrases) {
                if (' ' !in p && p in tokens) {
                    return true
                }
            }
        }
        return false
    }

    private fun containsAnyPhrase(cleaned: String, phrases: Set<String>): Boolean {
        val tokens = cleaned.split(' ').filter { it.isNotBlank() }
        return phrases.any { phrase ->
            if (' ' in phrase) cleaned.contains(phrase) else phrase in tokens
        }
    }

    internal fun normalizeText(raw: String): String {
        return raw.lowercase(Locale.ROOT)
            .replace(Regex("[।,.;:!?\"'`~()\\[\\]{}/\\\\\\-–—_+*=<>]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
