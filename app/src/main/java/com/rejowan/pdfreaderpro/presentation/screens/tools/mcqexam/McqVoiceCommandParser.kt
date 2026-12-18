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
        // Option A (0)
        "a" to 0, "alpha" to 0, "alfa" to 0, "eh" to 0, "ay" to 0,
        "1" to 0, "one" to 0, "first" to 0, "1st" to 0,
        "ক" to 0, "এ" to 0, "১" to 0, "এক" to 0, "প্রথম" to 0, "ko" to 0, "ka" to 0,
        // Option B (1)
        "b" to 1, "bravo" to 1, "beta" to 1, "be" to 1, "bee" to 1,
        "2" to 1, "two" to 1, "second" to 1, "2nd" to 1,
        "খ" to 1, "বি" to 1, "২" to 1, "দুই" to 1, "দ্বিতীয়" to 1, "দ্বিতীয়" to 1, "kho" to 1, "kha" to 1,
        // Option C (2)
        "c" to 2, "charlie" to 2, "see" to 2, "sea" to 2, "si" to 2,
        "3" to 2, "three" to 2, "tree" to 2, "third" to 2, "3rd" to 2,
        "গ" to 2, "সি" to 2, "৩" to 2, "তিন" to 2, "তৃতীয়" to 2, "তৃতীয়" to 2, "go" to 2, "ga" to 2,
        // Option D (3)
        "d" to 3, "delta" to 3, "dee" to 3, "di" to 3,
        "4" to 3, "four" to 3, "fourth" to 3, "4th" to 3,
        "ঘ" to 3, "ডি" to 3, "৪" to 3, "চার" to 3, "চতুর্থ" to 3, "gho" to 3, "gha" to 3
    )

    private val optionPrefixedPairMap: Map<String, Int> = mapOf(
        "to" to 1, "too" to 1, "for" to 3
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

        val rawTokens = cleaned.split(' ').filter { it.isNotBlank() }
        if (rawTokens.isEmpty()) return null

        val hadPrefixWord = rawTokens.any {
            it == "option" || it == "answer" || it == "number" ||
                it == "অপশন" || it == "উত্তর" || it == "নম্বর" || it == "নাম্বার"
        }

        // Remove common prefix/filler words except "no" if alone.
        val strippedTokens = rawTokens.filterNot { it in fillerTokens }
        if (strippedTokens.size == 1) {
            val single = strippedTokens.first()
            optionExplicitMap[single]?.let { return it }
            if (hadPrefixWord) {
                optionPrefixedPairMap[single]?.let { return it }
            }
        }

        // Handle short forms like "option b", "a please", "ক নম্বর", "answer c"
        if (rawTokens.size <= 3 && strippedTokens.isNotEmpty()) {
            val first = strippedTokens.first()
            val last = strippedTokens.last()
            if (strippedTokens.size <= 2) {
                optionExplicitMap[first]?.let { return it }
                optionExplicitMap[last]?.let { return it }
            }
        }

        return null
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
                normOption.contains(meaningfulSpoken) && meaningfulSpoken.length >= 4 -> {
                    0.85 + (meaningfulSpoken.length.toDouble() / normOption.length.coerceAtLeast(1)) * 0.1
                }
                else -> {
                    val optTokens = normOption.split(' ').filter { it.isNotBlank() }.toSet()
                    if (optTokens.isEmpty()) 0.0 else {
                        val hits = spokenTokens.count { it in optTokens }
                        hits.toDouble() / maxOf(spokenTokens.size, optTokens.size)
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

        val isConfident = bestIndex >= 0 && bestScore >= 0.65 && (bestScore - secondBestScore) >= 0.15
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
