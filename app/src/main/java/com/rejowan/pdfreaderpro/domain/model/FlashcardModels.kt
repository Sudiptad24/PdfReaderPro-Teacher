package com.rejowan.pdfreaderpro.domain.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.util.UUID

enum class FlashcardType(val jsonKey: String, val labelBn: String) {
    SHORT_QA("short_qa", "সংক্ষিপ্ত প্রশ্ন"),
    COMPREHENSION("comprehension", "অনুধাবন প্রশ্ন"),
    CREATIVE_CQ("creative_cq", "সৃজনশীল (CQ)")
}

enum class CqAnswerViewMode(val labelBn: String) {
    AUTO("অটো ভিউ"),
    SINGLE("১ পেজ"),
    SPLIT("২ পেজ স্প্লিট")
}

@Serializable
data class CqPart(
    val label: String,
    val marks: Int = 1,
    val question: String,
    val answer: String
)

@Serializable
data class FlashcardItem(
    val id: String = UUID.randomUUID().toString(),
    val type: FlashcardType = FlashcardType.SHORT_QA,
    val chapter: String = "",
    val question: String = "",
    val answer: String = "",
    val stimulus: String = "",
    val cqParts: List<CqPart> = emptyList()
)

@Serializable
data class FlashcardDeck(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val subject: String,
    val chapter: String = "",
    val description: String = "",
    val items: List<FlashcardItem>,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isBuiltIn: Boolean = false
) {
    val shortCount: Int get() = items.count { it.type == FlashcardType.SHORT_QA }
    val comprehensionCount: Int get() = items.count { it.type == FlashcardType.COMPREHENSION }
    val cqCount: Int get() = items.count { it.type == FlashcardType.CREATIVE_CQ }
}

/**
 * Validated, human-friendly JSON codec for Flashcard & Creative Question (CQ / সৃজনশীল প্রশ্ন) decks.
 * Supports single-deck objects, arrays of decks, and {"decks": [...]} wrappers.
 */
object FlashcardJsonCodec {
    private val defaultCqLabels = listOf("ক", "খ", "গ", "ঘ")
    private val defaultCqMarks = listOf(1, 2, 3, 4)

    private val prettyJson = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun encode(deck: FlashcardDeck): String {
        return prettyJson.encodeToString(JsonElement.serializer(), deckToJsonObject(deck))
    }

    fun encodeAll(decks: List<FlashcardDeck>): String {
        val wrapper = buildJsonObject {
            put("format", "pdfreaderpro_flashcard_cq_v1")
            put("decks", buildJsonArray {
                decks.forEach { add(deckToJsonObject(it)) }
            })
        }
        return prettyJson.encodeToString(JsonElement.serializer(), wrapper)
    }

    private fun deckToJsonObject(deck: FlashcardDeck): JsonObject = buildJsonObject {
        put("id", deck.id)
        put("title", deck.title.trim())
        put("subject", deck.subject.trim())
        if (deck.chapter.isNotBlank()) put("chapter", deck.chapter.trim())
        if (deck.description.isNotBlank()) put("description", deck.description.trim())
        put("items", buildJsonArray {
            deck.items.forEach { item ->
                add(buildJsonObject {
                    put("id", item.id)
                    put("type", item.type.jsonKey)
                    if (item.chapter.isNotBlank()) put("chapter", item.chapter.trim())
                    if (item.type == FlashcardType.CREATIVE_CQ) {
                        put("stimulus", item.stimulus.trim())
                        put("parts", buildJsonArray {
                            item.cqParts.forEachIndexed { idx, part ->
                                add(buildJsonObject {
                                    put("label", part.label.ifBlank { defaultCqLabels.getOrElse(idx) { "${idx + 1}" } })
                                    put("marks", part.marks.coerceIn(1, 10))
                                    put("question", part.question.trim())
                                    put("answer", part.answer.trim())
                                })
                            }
                        })
                    } else {
                        put("question", item.question.trim())
                        put("answer", item.answer.trim())
                    }
                })
            }
        })
    }

    fun parseSingle(raw: String): Result<FlashcardDeck> = parseAll(raw).mapCatching { list ->
        list.firstOrNull() ?: throw IllegalArgumentException("JSON-এ কোনো বৈধ ফ্ল্যাশকার্ড ডেক পাওয়া যায়নি।")
    }

    fun parseAll(raw: String): Result<List<FlashcardDeck>> = runCatching {
        val trimmed = raw.trim()
        require(trimmed.isNotEmpty()) { "JSON ইনপুট খালি।" }
        val root = prettyJson.parseToJsonElement(trimmed)
        val deckObjects: List<JsonObject> = when (root) {
            is JsonObject -> {
                val nested = root["decks"] ?: root["flashcardDecks"] ?: root["sets"]
                if (nested is JsonArray) {
                    nested.map { it.jsonObject }
                } else {
                    listOf(root)
                }
            }
            is JsonArray -> root.map { it.jsonObject }
            else -> throw IllegalArgumentException("JSON রুট অবশ্যই অবজেক্ট বা অ্যারে হতে হবে।")
        }
        require(deckObjects.isNotEmpty()) { "JSON-এ কোনো ডেক অবজেক্ট পাওয়া যায়নি।" }
        deckObjects.map { parseDeckObject(it) }
    }

    private fun parseDeckObject(obj: JsonObject): FlashcardDeck {
        val id = obj.str("id").ifBlank { UUID.randomUUID().toString() }
        val title = obj.str("title", "name", "শিরোনাম")
        require(title.isNotBlank()) { "প্রতিটি ডেকের জন্য 'title' থাকা আবশ্যক।" }
        val subject = obj.str("subject", "বিষয়").ifBlank { "সাধারণ" }
        val chapter = obj.str("chapter", "অধ্যায়")
        val description = obj.str("description", "desc", "বিবরণ")

        val rawItems = (obj["items"] ?: obj["cards"] ?: obj["questions"] ?: obj["flashcards"])
            ?.takeIf { it is JsonArray }
            ?.jsonArray
            ?: throw IllegalArgumentException("'$title' ডেকের মধ্যে 'items' (বা 'cards') তালিকা পাওয়া যায়নি।")

        require(rawItems.isNotEmpty()) { "'$title' ডেকের মধ্যে অন্তত একটি প্রশ্ন থাকতে হবে।" }

        val parsedItems = rawItems.mapIndexed { idx, el ->
            require(el is JsonObject) { "'$title'-এর আইটেম #${idx + 1} একটি JSON অবজেক্ট হতে হবে।" }
            parseItemObject(el, deckTitle = title, index = idx)
        }

        return FlashcardDeck(
            id = id,
            title = title,
            subject = subject,
            chapter = chapter,
            description = description,
            items = parsedItems
        )
    }

    private fun parseItemObject(obj: JsonObject, deckTitle: String, index: Int): FlashcardItem {
        val id = obj.str("id").ifBlank { UUID.randomUUID().toString() }
        val itemChapter = obj.str("chapter", "অধ্যায়")
        val rawType = obj.str("type", "category", "ধরন").lowercase().trim()
        val stimulus = obj.str("stimulus", "stem", "passage", "উদ্দীপক")
        val partsArray = (obj["parts"] ?: obj["cqParts"] ?: obj["subQuestions"] ?: obj["অংশ"])
            ?.takeIf { it is JsonArray }
            ?.jsonArray

        val resolvedType = when {
            rawType in setOf("cq", "creative", "creative_cq", "সৃজনশীল") -> FlashcardType.CREATIVE_CQ
            rawType in setOf("comprehension", "conceptual", "অনুধাবন") -> FlashcardType.COMPREHENSION
            rawType in setOf("short", "short_qa", "qa", "সংক্ষিপ্ত") -> FlashcardType.SHORT_QA
            stimulus.isNotBlank() || partsArray != null -> FlashcardType.CREATIVE_CQ
            else -> FlashcardType.SHORT_QA
        }

        if (resolvedType == FlashcardType.CREATIVE_CQ) {
            require(stimulus.isNotBlank()) {
                "'$deckTitle' সৃজনশীল প্রশ্ন #${index + 1}-এ 'stimulus' (উদ্দীপক) থাকা আবশ্যক।"
            }
            require(partsArray != null && partsArray.isNotEmpty()) {
                "'$deckTitle' সৃজনশীল প্রশ্ন #${index + 1}-এ 'parts' (ক, খ, গ, ঘ) তালিকা থাকা আবশ্যক।"
            }
            val parsedParts = partsArray.mapIndexed { pIdx, pEl ->
                require(pEl is JsonObject) {
                    "'$deckTitle' CQ #${index + 1}-এর অংশ #${pIdx + 1} একটি অবজেক্ট হতে হবে।"
                }
                val label = pEl.str("label", "part", "letter", "অংশ")
                    .ifBlank { defaultCqLabels.getOrElse(pIdx) { "${pIdx + 1}" } }
                val marks = pEl.int("marks", "mark", "নম্বর")
                    ?: defaultCqMarks.getOrElse(pIdx) { 1 }
                val q = pEl.str("question", "q", "প্রশ্ন")
                val a = pEl.str("answer", "a", "উত্তর")
                require(q.isNotBlank() && a.isNotBlank()) {
                    "'$deckTitle' CQ #${index + 1} ($label)-এ প্রশ্ন ও উত্তর দুটোই থাকতে হবে।"
                }
                CqPart(label = label, marks = marks.coerceIn(1, 10), question = q, answer = a)
            }
            return FlashcardItem(
                id = id,
                type = FlashcardType.CREATIVE_CQ,
                chapter = itemChapter,
                stimulus = stimulus,
                cqParts = parsedParts
            )
        } else {
            val question = obj.str("question", "q", "front", "প্রশ্ন")
            val answer = obj.str("answer", "a", "back", "উত্তর")
            require(question.isNotBlank()) {
                "'$deckTitle' প্রশ্ন #${index + 1}-এ 'question' খালি রাখা যাবে না।"
            }
            require(answer.isNotBlank()) {
                "'$deckTitle' প্রশ্ন #${index + 1}-এ 'answer' খালি রাখা যাবে না।"
            }
            return FlashcardItem(
                id = id,
                type = resolvedType,
                chapter = itemChapter,
                question = question,
                answer = answer
            )
        }
    }

    private fun JsonObject.str(vararg keys: String): String {
        for (k in keys) {
            val v = this[k]?.jsonPrimitive?.contentOrNull?.trim()
            if (!v.isNullOrEmpty()) return v
        }
        return ""
    }

    private fun JsonObject.int(vararg keys: String): Int? {
        for (k in keys) {
            val v = this[k]?.jsonPrimitive?.intOrNull
            if (v != null) return v
        }
        return null
    }

    fun sampleJsonTemplate(): String {
        val sample = FlashcardDeck(
            id = "sample_mixed_deck",
            title = "নমুনা ফ্ল্যাশকার্ড ও সৃজনশীল ডেক",
            subject = "বাংলা ও বিজ্ঞান",
            chapter = "অধ্যায় ১",
            description = "সংক্ষিপ্ত, অনুধাবন ও উদ্দীপকসহ সৃজনশীল (CQ) প্রশ্নের স্ট্যান্ডার্ড JSON ফরম্যাট।",
            items = listOf(
                FlashcardItem(
                    id = "s1",
                    type = FlashcardType.SHORT_QA,
                    chapter = "ধ্বনি ও বর্ণ",
                    question = "বাংলা বর্ণমালায় মোট মাত্রাহীন বর্ণ কয়টি?",
                    answer = "১০টি। (স্বরবর্ণ ৪টি: এ, ঐ, ও, ঔ এবং ব্যঞ্জনবর্ণ ৬টি: ঙ, ঞ, ৎ, ং, ঃ, ঁ)"
                ),
                FlashcardItem(
                    id = "c1",
                    type = FlashcardType.COMPREHENSION,
                    chapter = "ভাষা আন্দোলন",
                    question = "একুশে ফেব্রুয়ারিকে আন্তর্জাতিক মাতৃভাষা দিবস হিসেবে ঘোষণা করা হয়েছে কেন?",
                    answer = "১৯৫২ সালের ২১ ফেব্রুয়ারি মাতৃভাষা বাংলার মর্যাদা রক্ষায় ঢাকার রাজপথে ছাত্র-জনতা জীবন উৎসর্গ করেন। ভাষার প্রতি এই অনন্য আত্মত্যাগকে স্মরণ করে ১৯৯৯ সালে ইউনেস্কো দিনটিকে আন্তর্জাতিক মাতৃভাষা দিবস ঘোষণা করে।"
                ),
                FlashcardItem(
                    id = "cq1",
                    type = FlashcardType.CREATIVE_CQ,
                    chapter = "গতি ও বল",
                    stimulus = "একটি ১০ কেজি ভরের স্থির বস্তুর ওপর ২০ নিউটন বল ৫ সেকেন্ড ধরে প্রয়োগ করা হলো। ঘর্ষণ বল নগণ্য ধরা হয়েছে।",
                    cqParts = listOf(
                        CqPart(
                            label = "ক",
                            marks = 1,
                            question = "বলের একক কী?",
                            answer = "বলের এসআই (SI) একক হলো নিউটন (N)।"
                        ),
                        CqPart(
                            label = "খ",
                            marks = 2,
                            question = "জড়তা বলতে কী বোঝায়? ব্যাখ্যা করো।",
                            answer = "পদার্থ যে অবস্থায় আছে চিরকাল সেই অবস্থায় থাকতে চাওয়ার যে প্রবণতা বা ধর্ম, তাকে জড়তা বলে। যেমন: চলন্ত বাস হঠাৎ থামলে যাত্রীরা সামনের দিকে ঝুঁকে পড়ে — এটি গতিজড়তার উদাহরণ।"
                        ),
                        CqPart(
                            label = "গ",
                            marks = 3,
                            question = "বস্তুটির ত্বরণ নির্ণয় করো।",
                            answer = "দেওয়া আছে,\nভর, m = 10 kg\nবল, F = 20 N\n\nআমরা জানি, F = ma\n⇒ a = F / m\n⇒ a = 20 / 10\n⇒ a = 2 m/s²\n\nসুতরাং, বস্তুটির ত্বরণ ২ মি/সে²।"
                        ),
                        CqPart(
                            label = "ঘ",
                            marks = 4,
                            question = "৫ সেকেন্ড শেষে বস্তুটির বেগ ও অতিক্রান্ত দূরত্ব বিশ্লেষণ করো।",
                            answer = "আদিবেগ, u = 0 m/s, ত্বরণ, a = 2 m/s², সময়, t = 5 s।\n\nশেষবেগ: v = u + at = 0 + (2 × 5) = 10 m/s।\nঅতিক্রান্ত দূরত্ব: s = ut + ½at² = 0 + ½ × 2 × 5² = 25 m।\n\nঅতএব, ৫ সেকেন্ড পর বস্তুটি ১০ মি/সে বেগে গতিশীল থাকবে এবং ২৫ মিটার দূরত্ব অতিক্রম করবে।"
                        )
                    )
                )
            )
        )
        return encode(sample)
    }

    fun builtInStarterDecks(): List<FlashcardDeck> = listOf(
        FlashcardDeck(
            id = "builtin_fc_bn_qa",
            title = "বাংলা ব্যাকরণ ও সাহিত্য (সংক্ষিপ্ত ও অনুধাবন)",
            subject = "বাংলা",
            chapter = "ধ্বনি, সন্ধি ও সাহিত্য",
            description = "দ্রুত রিভিশনের জন্য সংক্ষিপ্ত ও অনুধাবন প্রশ্নোত্তর ফ্ল্যাশকার্ড। কার্ডে ট্যাপ করে উত্তর দেখুন।",
            isBuiltIn = true,
            items = listOf(
                FlashcardItem(
                    id = "bn_q1",
                    type = FlashcardType.SHORT_QA,
                    chapter = "ধ্বনি ও বর্ণ",
                    question = "বাংলা বর্ণমালায় মোট বর্ণ কয়টি এবং স্বরবর্ণ ও ব্যঞ্জনবর্ণ কয়টি?",
                    answer = "বাংলা বর্ণমালায় মোট বর্ণ ৫০টি — স্বরবর্ণ ১১টি এবং ব্যঞ্জনবর্ণ ৩৯টি।"
                ),
                FlashcardItem(
                    id = "bn_q2",
                    type = FlashcardType.SHORT_QA,
                    chapter = "সাহিত্য",
                    question = "বাংলা গদ্যের জনক কাকে বলা হয়?",
                    answer = "ঈশ্বরচন্দ্র বিদ্যাসাগরকে বাংলা গদ্যের জনক বলা হয়।"
                ),
                FlashcardItem(
                    id = "bn_q3",
                    type = FlashcardType.COMPREHENSION,
                    chapter = "সমাস",
                    question = "সমাস শব্দের অর্থ কী এবং এটি কেন ব্যবহৃত হয়?",
                    answer = "সমাস শব্দের অর্থ 'সংক্ষেপণ' বা 'একাধিক পদের একপদীকরণ'। বাক্যে শব্দের ব্যবহার সুন্দর, প্রাঞ্জল ও সংক্ষিপ্ত করার জন্য সমাস ব্যবহৃত হয়। যেমন: 'সিংহ চিহ্নিত আসন' না বলে 'সিংহাসন' বলা।"
                ),
                FlashcardItem(
                    id = "bn_q4",
                    type = FlashcardType.SHORT_QA,
                    chapter = "সন্ধি",
                    question = "‘বিদ্যালয়’ শব্দটির সন্ধি বিচ্ছেদ কী?",
                    answer = "বিদ্যা + আলয় = বিদ্যালয় (স্বরসন্ধি: আ + আ = আ)।"
                ),
                FlashcardItem(
                    id = "bn_q5",
                    type = FlashcardType.COMPREHENSION,
                    chapter = "ভাষা",
                    question = "সাধু ও চলিত রীতির দুটি মূল পার্থক্য লেখো।",
                    answer = "১) সাধু রীতিতে ক্রিয়াপদ ও সর্বনাম পদের পূর্ণরূপ ব্যবহৃত হয় (যেমন: করিয়াছেন, তাহারা), কিন্তু চলিত রীতিতে সংক্ষিপ্ত রূপ ব্যবহৃত হয় (করেছেন, তারা)।\n২) সাধু রীতি গুরুগম্ভীর ও অপরিবর্তনীয়, কিন্তু চলিত রীতি সহজবোধ্য ও জীবন্ত।"
                )
            )
        ),
        FlashcardDeck(
            id = "builtin_fc_cq_bank",
            title = "সৃজনশীল প্রশ্ন ব্যাংক (CQ • ক, খ, গ, ঘ)",
            subject = "বিজ্ঞান ও বাংলা",
            chapter = "গতি, বল ও মূল্যবোধ",
            description = "উদ্দীপকসহ পূর্ণাঙ্গ সৃজনশীল প্রশ্ন। ক, খ, গ অথবা ঘ-তে ট্যাপ করলে ফুলস্ক্রিনে ফ্লিপ হয়ে উত্তর দেখাবে।",
            isBuiltIn = true,
            items = listOf(
                FlashcardItem(
                    id = "cq_phy_1",
                    type = FlashcardType.CREATIVE_CQ,
                    chapter = "গতি ও বল",
                    stimulus = "একজন শিক্ষার্থী ৫ কেজি ভরের একটি স্কুলব্যাগ নিয়ে স্থির অবস্থা থেকে যাত্রা শুরু করে ৪ সেকেন্ডে ৮ মি/সে বেগে পৌঁছালো। এরপর সে সমবেগে ১০ সেকেন্ড হেঁটে বিদ্যালয়ে পৌঁছালো।",
                    cqParts = listOf(
                        CqPart(
                            label = "ক",
                            marks = 1,
                            question = "ত্বরণ কাকে বলে?",
                            answer = "সময়ের সাথে বস্তুর অসম বেগের পরিবর্তনের হারকে ত্বরণ বলে। এর একক মি/সে² (m/s²)।"
                        ),
                        CqPart(
                            label = "খ",
                            marks = 2,
                            question = "সমবেগে চলমান বস্তুর ত্বরণ শূন্য হয় কেন?",
                            answer = "সমবেগে চলার অর্থ হলো সময়ের সাথে বস্তুর বেগের কোনো পরিবর্তন হচ্ছে না। অর্থাৎ শেষবেগ ও আদিবেগ সমান (v = u)। ফলে a = (v - u)/t = 0। তাই সমবেগে চলমান বস্তুর ত্বরণ শূন্য।"
                        ),
                        CqPart(
                            label = "গ",
                            marks = 3,
                            question = "প্রথম ৪ সেকেন্ডে শিক্ষার্থীটির ত্বরণ ও প্রযুক্ত বলের মান নির্ণয় করো।",
                            answer = "দেওয়া আছে,\nআদিবেগ u = 0 m/s\nশেষবেগ v = 8 m/s\nসময় t = 4 s\nভর m = 5 kg\n\nত্বরণ a = (v - u) / t = (8 - 0) / 4 = 2 m/s²।\nব্যাগের ওপর প্রযুক্ত বল F = ma = 5 × 2 = 10 N।\n\nউত্তর: ত্বরণ ২ মি/সে² এবং বল ১০ নিউটন।"
                        ),
                        CqPart(
                            label = "ঘ",
                            marks = 4,
                            question = "মোট ১৪ সেকেন্ডে শিক্ষার্থীটি মোট কত দূরত্ব অতিক্রম করেছে? গাণিতিকভাবে বিশ্লেষণ করো।",
                            answer = "১ম অংশ (ত্বরণে ৪ সেকেন্ড):\ns₁ = ((u + v) / 2) × t₁ = ((0 + 8) / 2) × 4 = 16 m।\n\n২য় অংশ (সমবেগে ১০ সেকেন্ড):\ns₂ = v × t₂ = 8 × 10 = 80 m।\n\nমোট দূরত্ব s = s₁ + s₂ = 16 + 80 = 96 m।\n\nসিদ্ধান্ত: শিক্ষার্থীটি ১৪ সেকেন্ডে মোট ৯৬ মিটার পথ অতিক্রম করেছে, যার অধিকাংশ (৮০ মিটার) সমবেগে অতিক্রম করেছে।"
                        )
                    )
                ),
                FlashcardItem(
                    id = "cq_bn_1",
                    type = FlashcardType.CREATIVE_CQ,
                    chapter = "সাহিত্য ও মানবতা",
                    stimulus = "বন্যার্ত মানুষের জন্য গ্রামের তরুণরা নিজেরাই তহবিল সংগ্রহ করে শুকনো খাবার ও বিশুদ্ধ পানি পৌঁছে দিল। কেউ নৌকা দিল, কেউ স্বেচ্ছাশ্রম দিল। এলাকার সবাই তাদের এই উদ্যোগকে প্রশংসা করলো এবং পরবর্তীতে সবাই মিলে গ্রামের ভাঙা রাস্তাটিও মেরামত করলো।",
                    cqParts = listOf(
                        CqPart(
                            label = "ক",
                            marks = 1,
                            question = "পরার্থপরতা শব্দের অর্থ কী?",
                            answer = "পরার্থপরতা শব্দের অর্থ হলো অন্যের কল্যাণ বা উপকারের জন্য কাজ করা।"
                        ),
                        CqPart(
                            label = "খ",
                            marks = 2,
                            question = "“সকলের তরে সকলে আমরা” — উক্তিটি ব্যাখ্যা করো।",
                            answer = "মানুষ সামাজিক জীব। একাকী কোনো মানুষ তার সব প্রয়োজন পূরণ করতে পারে না। পরস্পরের সহযোগিতা, সহমর্মিতা ও ভালোবাসার মাধ্যমেই একটি সুন্দর ও নিরাপদ সমাজ গড়ে ওঠে।"
                        ),
                        CqPart(
                            label = "গ",
                            marks = 3,
                            question = "উদ্দীপকের তরুণদের কাজে কোন মানবিক মূল্যবোধের প্রকাশ ঘটেছে? ব্যাখ্যা করো।",
                            answer = "উদ্দীপকের তরুণদের কাজে সহমর্মিতা, ঐক্যবদ্ধতা, সামাজিক দায়িত্ববোধ ও পরার্থপরতার উজ্জ্বল প্রকাশ ঘটেছে। বন্যার্তদের দুঃসময়ে তারা নিজের স্বার্থ না দেখে সম্মিলিতভাবে সাহায্যের হাত বাড়িয়ে দিয়েছে, যা আদর্শ নাগরিকত্বের পরিচয়।"
                        ),
                        CqPart(
                            label = "ঘ",
                            marks = 4,
                            question = "তরুণদের এই সম্মিলিত উদ্যোগ একটি সমৃদ্ধ সমাজ গঠনে কী ভূমিকা রাখে? বিশ্লেষণ করো।",
                            answer = "উদ্দীপকের তরুণদের উদ্যোগ প্রমাণ করে যে, কোনো দুর্যোগ বা সমস্যা মোকাবিলায় শুধু ওপরের সাহায্যের অপেক্ষায় বসে না থেকে সম্মিলিত চেষ্টা করলে বড় পরিবর্তন সম্ভব।\n\n১) এতে সমাজে পারস্পরিক আস্থা ও ভ্রাতৃত্ব বাড়ে।\n২) ইতিবাচক কাজ অন্যদেরও অনুপ্রাণিত করে (যেমন পরে সবাই মিলে রাস্তা মেরামত করেছে)।\n৩) তরুণ সমাজের নেতৃত্বগুণ ও দায়িত্বশীলতা বিকশিত হয়।\n\nঅতএব, এ ধরনের স্বেচ্ছাসেবী ও ঐক্যবদ্ধ উদ্যোগ একটি উন্নত, মানবিক ও স্বাবলম্বী সমাজ গঠনের মূল চালিকাশক্তি।"
                        )
                    )
                )
            )
        )
    )
}
