package com.example.engine.speech

import com.example.engine.config.Lang
import java.text.Normalizer

object NumberParser {

    private val enUnits = mapOf(
        "zero" to 0, "oh" to 0, "one" to 1, "two" to 2, "three" to 3, "four" to 4,
        "five" to 5, "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9,
        "ten" to 10, "eleven" to 11, "twelve" to 12, "thirteen" to 13, "fourteen" to 14,
        "fifteen" to 15, "sixteen" to 16, "seventeen" to 17, "eighteen" to 18, "nineteen" to 19
    )

    private val enTens = mapOf(
        "twenty" to 20, "thirty" to 30, "forty" to 40, "fifty" to 50,
        "sixty" to 60, "seventy" to 70, "eighty" to 80, "ninety" to 90
    )

    // Complete Hindi Devanagari 0..100 table (normalized: no nukta, chandrabindu -> anusvara)
    val hindi0To100: Map<String, Int> = mapOf(
        "शून्य" to 0, "जीरो" to 0, "सिफर" to 0,
        "एक" to 1,
        "दो" to 2,
        "तीन" to 3,
        "चार" to 4,
        "पांच" to 5, "पाँच" to 5,
        "छह" to 6, "छः" to 6, "छे" to 6,
        "सात" to 7,
        "आठ" to 8,
        "नौ" to 9,
        "दस" to 10,
        "ग्यारह" to 11,
        "बारह" to 12,
        "तेरह" to 13,
        "चौदह" to 14,
        "पंद्रह" to 15, "पन्द्रह" to 15,
        "सोलह" to 16,
        "सत्रह" to 17,
        "अठारह" to 18,
        "उन्नीस" to 19,
        "बीस" to 20,
        "इक्कीस" to 21,
        "बाईस" to 22, "बाइस" to 22,
        "तेईस" to 23, "तेइस" to 23,
        "चौबीस" to 24,
        "पच्चीस" to 25,
        "छब्बीस" to 26,
        "सत्ताईस" to 27, "सत्ताइस" to 27,
        "अट्ठाईस" to 28, "अठाइस" to 28, "अठाईस" to 28,
        "उनतीस" to 29, "उन्तीस" to 29,
        "तीस" to 30,
        "इकतीस" to 31, "इकत्तीस" to 31,
        "बत्तीस" to 32,
        "तैंतीस" to 33, "तैतीस" to 33,
        "चौंतीस" to 34, "चोतीस" to 34,
        "पैंतीस" to 35, "पैतीस" to 35,
        "छत्तीस" to 36,
        "सैंतीस" to 37, "सैतीस" to 37,
        "अड़तीस" to 38, "अडतीस" to 38,
        "उनतालीस" to 39, "उन्तालीस" to 39,
        "चालीस" to 40,
        "इकतालीस" to 41, "एकतालीस" to 41,
        "बयालीस" to 42,
        "तैंतालीस" to 43, "तितालीस" to 43,
        "चवालीस" to 44, "चौवालीस" to 44,
        "पैंतालीस" to 45, "पैतालीस" to 45,
        "छियालीस" to 46,
        "सैंतालीस" to 47, "सैतालीस" to 47,
        "अड़तालीस" to 48, "अडतालीस" to 48,
        "उनचास" to 49,
        "पचास" to 50,
        "इक्यावन" to 51, "एकावन" to 51,
        "बावन" to 52,
        "तिरपन" to 53, "तिरेपन" to 53,
        "चौवन" to 54, "चउवन" to 54,
        "पचपन" to 55,
        "छप्पन" to 56,
        "सत्तावन" to 57,
        "अट्ठावन" to 58, "अठावन" to 58,
        "उनसठ" to 59,
        "साठ" to 60,
        "इकसठ" to 61,
        "बासठ" to 62,
        "तिरसठ" to 63, "तिरेसठ" to 63,
        "चौंसठ" to 64, "चोसठ" to 64,
        "पैंसठ" to 65, "पैसठ" to 65,
        "छियासठ" to 66,
        "सड़सठ" to 67, "सडसठ" to 67,
        "अड़सठ" to 68, "अडसठ" to 68,
        "उनहत्तर" to 69,
        "सत्तर" to 70,
        "इकहत्तर" to 71,
        "बहत्तर" to 72,
        "तिहत्तर" to 73,
        "चौहत्तर" to 74,
        "पचहत्तर" to 75,
        "छिहत्तर" to 76,
        "सतहत्तर" to 77,
        "अठहत्तर" to 78,
        "उनासी" to 79, "उन्यासी" to 79,
        "अस्सी" to 80,
        "इक्यासी" to 81, "एकासी" to 81,
        "बयासी" to 82,
        "तिरासी" to 83,
        "चौरासी" to 84,
        "पचासी" to 85,
        "छियासी" to 86,
        "सतासी" to 87, "सत्तासी" to 87,
        "अठासी" to 88, "अट्ठासी" to 88,
        "नवासी" to 89,
        "नब्बे" to 90,
        "इक्यानवे" to 91, "एकानवे" to 91, "इक्यानबे" to 91,
        "बानवे" to 92, "बयानवे" to 92, "बानबे" to 92,
        "तिरानवे" to 93, "तिरानबे" to 93,
        "चौरानवे" to 94, "चौरानबे" to 94,
        "पचानवे" to 95, "पचानबे" to 95,
        "छियानवे" to 96, "छियानबे" to 96,
        "सत्तानवे" to 97, "सतानवे" to 97, "सत्तानबे" to 97,
        "अट्ठानवे" to 98, "अठानवे" to 98, "अट्ठानबे" to 98,
        "निन्यानवे" to 99, "निन्यानबे" to 99,
        "सौ" to 100
    )

    private val canonicalHindiMap: Map<String, Int> by lazy {
        hindi0To100.entries.associate { (k, v) -> normalizeHindi(k) to v }
    }

    fun parse(text: String, lang: Lang): Int? {
        val cleaned = normalizeCommon(text)
        if (cleaned.isEmpty()) return null

        // Convert Devanagari digits to ASCII digits
        val asciiDigits = cleaned.map { ch ->
            if (ch in '०'..'९') ('0' + (ch - '०')) else ch
        }.joinToString("")

        // Direct integer digits
        val compact = asciiDigits.replace(Regex("[,\\s]"), "")
        compact.toIntOrNull()?.let { value ->
            if (value in 0..9999) return value
        }

        // Extract standalone digits if embedded in short phrase
        val digitMatch = Regex("\\b\\d{1,4}\\b").find(asciiDigits)
        if (digitMatch != null) {
            digitMatch.value.toIntOrNull()?.let { if (it in 0..9999) return it }
        }

        return if (lang == Lang.HI) {
            parseHindi(asciiDigits) ?: parseEnglish(asciiDigits)
        } else {
            parseEnglish(asciiDigits) ?: parseHindi(asciiDigits)
        }
    }

    private fun parseEnglish(raw: String): Int? {
        val tokens = raw.replace("-", " ")
            .replace(" and ", " ")
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return null

        var total = 0
        var current = 0
        var sawAny = false
        for (token in tokens) {
            when {
                enUnits.containsKey(token) -> {
                    current += enUnits[token]!!
                    sawAny = true
                }
                enTens.containsKey(token) -> {
                    current += enTens[token]!!
                    sawAny = true
                }
                token == "hundred" -> {
                    current = (if (current == 0) 1 else current) * 100
                    sawAny = true
                }
                token == "thousand" -> {
                    total += (if (current == 0) 1 else current) * 1000
                    current = 0
                    sawAny = true
                }
                else -> return null
            }
        }
        val result = total + current
        return if (sawAny && result in 0..9999) result else null
    }

    private fun parseHindi(raw: String): Int? {
        val norm = normalizeHindi(raw)
        val tokens = norm.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return null

        if (tokens.size == 1) {
            canonicalHindiMap[tokens[0]]?.let { return it }
        }

        var total = 0
        var current = 0
        var sawAny = false
        for (token in tokens) {
            when {
                token == normalizeHindi("हजार") || token == normalizeHindi("हज़ार") -> {
                    total += (if (current == 0) 1 else current) * 1000
                    current = 0
                    sawAny = true
                }
                token == normalizeHindi("सौ") -> {
                    current = (if (current == 0) 1 else current) * 100
                    sawAny = true
                }
                canonicalHindiMap.containsKey(token) -> {
                    current += canonicalHindiMap[token]!!
                    sawAny = true
                }
                else -> return null
            }
        }
        val result = total + current
        return if (sawAny && result in 0..9999) result else null
    }

    private fun normalizeCommon(s: String): String {
        return Normalizer.normalize(s, Normalizer.Form.NFC)
            .lowercase()
            .replace(Regex("[.,!?;:\"'()\\[\\]{}।॥]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")
    }

    private fun normalizeHindi(s: String): String {
        return Normalizer.normalize(s, Normalizer.Form.NFC)
            .replace("\u093C", "")
            .replace("\u0901", "\u0902")
            .trim()
    }
}
