package com.rejowan.pdfreaderpro.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FlashcardJsonCodecTest {

    @Test
    fun sampleTemplate_parsesShortComprehensionAndCq() {
        val sample = FlashcardJsonCodec.sampleJsonTemplate()
        val parsed = FlashcardJsonCodec.parseSingle(sample).getOrThrow()

        assertEquals(1, parsed.shortCount)
        assertEquals(1, parsed.comprehensionCount)
        assertEquals(1, parsed.cqCount)

        val cq = parsed.items.first { it.type == FlashcardType.CREATIVE_CQ }
        assertTrue(cq.stimulus.isNotBlank())
        assertEquals(4, cq.cqParts.size)
        assertEquals(listOf("ক", "খ", "গ", "ঘ"), cq.cqParts.map { it.label })
        assertEquals(listOf(1, 2, 3, 4), cq.cqParts.map { it.marks })
    }

    @Test
    fun encodeAll_andParseAll_roundTripsBuiltInDecks() {
        val starters = FlashcardJsonCodec.builtInStarterDecks()
        val json = FlashcardJsonCodec.encodeAll(starters)
        val decoded = FlashcardJsonCodec.parseAll(json).getOrThrow()

        assertEquals(starters.size, decoded.size)
        assertEquals(starters.map { it.title }, decoded.map { it.title })
        assertEquals(
            starters.sumOf { it.items.size },
            decoded.sumOf { it.items.size }
        )
    }

    @Test
    fun parseSingle_acceptsBengaliKeysAndAutoDetectsCq() {
        val raw = """
            {
              "শিরোনাম": "বাংলা টেস্ট ডেক",
              "বিষয়": "বাংলা",
              "items": [
                {
                  "প্রশ্ন": "সন্ধি শব্দের অর্থ কী?",
                  "উত্তর": "মিলন।"
                },
                {
                  "উদ্দীপক": "একটি ছোট্ট উদ্দীপক।",
                  "অংশ": [
                    { "অংশ": "ক", "নম্বর": 1, "প্রশ্ন": "প্রশ্ন ক", "উত্তর": "উত্তর ক" },
                    { "অংশ": "খ", "নম্বর": 2, "প্রশ্ন": "প্রশ্ন খ", "উত্তর": "উত্তর খ" }
                  ]
                }
              ]
            }
        """.trimIndent()

        val deck = FlashcardJsonCodec.parseSingle(raw).getOrThrow()
        assertEquals("বাংলা টেস্ট ডেক", deck.title)
        assertEquals(1, deck.shortCount)
        assertEquals(1, deck.cqCount)
        assertEquals(2, deck.items[1].cqParts.size)
    }

    @Test
    fun parseSingle_rejectsMissingStimulusOnCq() {
        val invalid = """
            {
              "title": "Broken CQ",
              "items": [
                {
                  "type": "creative_cq",
                  "parts": [
                    { "label": "ক", "marks": 1, "question": "Q", "answer": "A" }
                  ]
                }
              ]
            }
        """.trimIndent()

        assertTrue(FlashcardJsonCodec.parseSingle(invalid).isFailure)
    }

    @Test
    fun parseSingle_rejectsEmptyJson() {
        assertTrue(FlashcardJsonCodec.parseAll("   ").isFailure)
    }
}
