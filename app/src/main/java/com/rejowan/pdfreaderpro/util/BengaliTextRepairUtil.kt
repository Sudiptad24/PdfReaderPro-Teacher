package com.rejowan.pdfreaderpro.util

/**
 * Utility for detecting and auto-repairing Bengali text corrupted by legacy PDF
 * annotation encoding (e.g., truncated high-byte Latin-1 characters like "¾²Ë",
 * UTF-8 misinterpreted as ISO-8859-1 / Windows-1252 like "à¦¬à¦¾à¦‚à¦²à¦¾", or
 * UTF-16BE byte pairs read as Latin-1 starting with "\u00fe\u00ff").
 */
object BengaliTextRepairUtil {

    private val WINDOWS_1252_TO_BYTE = mapOf(
        '€' to 0x80, '‚' to 0x82, 'ƒ' to 0x83, '„' to 0x84, '…' to 0x85,
        '†' to 0x86, '‡' to 0x87, 'ˆ' to 0x88, '‰' to 0x89, 'Š' to 0x8A,
        '‹' to 0x8B, 'Œ' to 0x8C, 'Ž' to 0x8E, '‘' to 0x91, '’' to 0x92,
        '“' to 0x93, '”' to 0x94, '•' to 0x95, '–' to 0x96, '—' to 0x97,
        '˜' to 0x98, '™' to 0x99, 'š' to 0x9A, '›' to 0x9B, 'œ' to 0x9C,
        'ž' to 0x9E, 'Ÿ' to 0x9F
    )

    /**
     * Checks if the given text has corrupt/mojibake Bengali text and returns
     * the repaired Unicode Bengali string. If no corruption is detected,
     * returns the original text untouched.
     */
    fun repairBengaliMojibake(rawText: String): String {
        if (rawText.isBlank()) return rawText

        var text = rawText

        // 1. Check for UTF-16BE read as ISO-8859-1 (starts with BOM \u00fe\u00ff or þÿ)
        if (text.startsWith("\u00fe\u00ff") || text.startsWith("þÿ")) {
            val repaired = tryRepairUtf16BeAsIso(text)
            if (repaired != null && repaired.isNotBlank()) {
                text = repaired
            }
        }

        // 2. Check for UTF-8 read as ISO-8859-1 or Windows-1252 (contains à¦ or à§)
        if (text.contains("à¦") || text.contains("à§") || text.contains("\u00e0\u00a6") || text.contains("\u00e0\u00a7")) {
            val repaired = tryRepairUtf8AsIso(text)
            if (repaired != null && repaired.isNotBlank()) {
                text = repaired
            }
        }

        // 3. Check for truncated high-byte Latin-1 / Windows-1252 representation (e.g. ¾²Ë)
        val repairedTruncated = tryRepairTruncatedBengaliBytes(text)
        if (repairedTruncated != text) {
            return repairedTruncated
        }

        return text
    }

    private fun tryRepairUtf16BeAsIso(input: String): String? {
        return runCatching {
            val clean = if (input.startsWith("\u00fe\u00ff") || input.startsWith("þÿ")) {
                input.substring(2)
            } else input
            val bytes = ByteArray(clean.length) { clean[it].code.toByte() }
            String(bytes, Charsets.UTF_16BE).trim()
        }.getOrNull()
    }

    private fun tryRepairUtf8AsIso(input: String): String? {
        return runCatching {
            val bytes = ByteArray(input.length) { input[it].code.toByte() }
            val decoded = String(bytes, Charsets.UTF_8).trim()
            if (decoded.any { isBengaliChar(it) }) decoded else null
        }.getOrNull()
    }

    private fun tryRepairTruncatedBengaliBytes(input: String): String {
        val result = StringBuilder()
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            val byteVal = toByteVal(ch)

            if (byteVal != null && isBengaliLowerByte(byteVal)) {
                // Collect contiguous segment of potential Bengali truncated bytes
                val segment = StringBuilder()
                var j = i
                while (j < input.length) {
                    val nextCh = input[j]
                    val nextByte = toByteVal(nextCh)
                    if (nextByte != null && isBengaliLowerByte(nextByte)) {
                        segment.append((0x0900 or nextByte).toChar())
                        j++
                    } else {
                        break
                    }
                }
                if (segment.isNotEmpty()) {
                    result.append(segment)
                    i = j
                    continue
                }
            }

            result.append(ch)
            i++
        }
        return result.toString()
    }

    private fun toByteVal(ch: Char): Int? {
        val code = ch.code
        if (code in 0x80..0xFF) return code
        return WINDOWS_1252_TO_BYTE[ch]
    }

    private fun isBengaliLowerByte(byteVal: Int): Boolean {
        // Valid Bengali Unicode codepoints are 0x0981 to 0x09FA
        // Exclude unassigned holes in the 0x09xx block
        val reconstructed = 0x0900 or byteVal
        return isBengaliChar(reconstructed.toChar())
    }

    private fun isBengaliChar(ch: Char): Boolean {
        val code = ch.code
        if (code !in 0x0981..0x09FA) return false
        // Skip unassigned gaps in Bengali Unicode block
        if (code in 0x098D..0x098E) return false
        if (code in 0x0991..0x0992) return false
        if (code == 0x09A9) return false
        if (code in 0x09B3..0x09B5) return false
        if (code in 0x09BA..0x09BD) return false
        if (code in 0x09C5..0x09C6) return false
        if (code in 0x09C9..0x09CA) return false
        if (code in 0x09CE..0x09D6) return false
        if (code in 0x09D8..0x09DB) return false
        if (code == 0x09DE) return false
        if (code in 0x09E4..0x09E5) return false
        return true
    }
}
