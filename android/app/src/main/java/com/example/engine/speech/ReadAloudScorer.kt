package com.example.engine.speech

import com.example.engine.config.EngineConfig
import com.example.engine.config.Lang
import java.text.Normalizer
import kotlin.math.max
import kotlin.math.min

data class WordFeedback(
    val word: String,
    val matched: Boolean
)

data class ReadAloudScore(
    val accuracy: Double,
    val matchedWords: List<String>,
    val missedWords: List<String>,
    val feedback: List<WordFeedback>,
    val tipWords: List<String>
)

class ReadAloudScorer(private val cfg: EngineConfig) {

    fun score(target: String, heardAlternatives: List<String>, lang: Lang): ReadAloudScore {
        val targetOriginalWords = splitOriginalWords(target)
        val targetNormWords = targetOriginalWords.map { normalizeWord(it, lang) }.filter { it.isNotEmpty() }
        if (targetNormWords.isEmpty()) {
            return ReadAloudScore(0.0, emptyList(), emptyList(), emptyList(), emptyList())
        }
        val cleanAlts = heardAlternatives.filter { it.isNotBlank() }
        if (cleanAlts.isEmpty()) {
            return ReadAloudScore(
                accuracy = 0.0,
                matchedWords = emptyList(),
                missedWords = targetOriginalWords,
                feedback = targetOriginalWords.map { WordFeedback(it, false) },
                tipWords = targetOriginalWords.take(cfg.readAloud.maxTipsPerItem)
            )
        }

        var best: ReadAloudScore? = null
        for (alt in cleanAlts) {
            val candidate = scoreSingle(targetOriginalWords, targetNormWords, alt, lang)
            if (best == null || candidate.accuracy > best.accuracy) {
                best = candidate
            }
        }
        return best!!
    }

    fun scoreSingle(target: String, heard: String, lang: Lang): ReadAloudScore {
        return score(target, listOf(heard), lang)
    }

    private fun scoreSingle(
        originalWords: List<String>,
        targetNorm: List<String>,
        heard: String,
        lang: Lang
    ): ReadAloudScore {
        val heardNorm = normalizeText(heard, lang).split(" ").filter { it.isNotEmpty() }
        val n = targetNorm.size
        val m = heardNorm.size
        if (m == 0) {
            return ReadAloudScore(
                accuracy = 0.0,
                matchedWords = emptyList(),
                missedWords = originalWords,
                feedback = originalWords.map { WordFeedback(it, false) },
                tipWords = originalWords.take(cfg.readAloud.maxTipsPerItem)
            )
        }

        // LCS alignment table
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in 1..n) {
            for (j in 1..m) {
                dp[i][j] = if (wordsMatch(targetNorm[i - 1], heardNorm[j - 1])) {
                    dp[i - 1][j - 1] + 1
                } else {
                    max(dp[i - 1][j], dp[i][j - 1])
                }
            }
        }

        // Backtrack matched target indices
        val matchedFlags = BooleanArray(n)
        var i = n
        var j = m
        while (i > 0 && j > 0) {
            if (wordsMatch(targetNorm[i - 1], heardNorm[j - 1])) {
                matchedFlags[i - 1] = true
                i--
                j--
            } else if (dp[i - 1][j] >= dp[i][j - 1]) {
                i--
            } else {
                j--
            }
        }

        val matched = mutableListOf<String>()
        val missed = mutableListOf<String>()
        val feedback = mutableListOf<WordFeedback>()
        for (idx in originalWords.indices) {
            val orig = originalWords[idx]
            val cleanOrig = stripEdgePunctuation(orig)
            val isMatched = if (idx < matchedFlags.size) matchedFlags[idx] else false
            feedback.add(WordFeedback(cleanOrig.ifEmpty { orig }, isMatched))
            if (isMatched) {
                matched.add(cleanOrig.ifEmpty { orig })
            } else {
                missed.add(cleanOrig.ifEmpty { orig })
            }
        }

        val accuracy = matched.size.toDouble() / n.toDouble()
        return ReadAloudScore(
            accuracy = accuracy,
            matchedWords = matched,
            missedWords = missed,
            feedback = feedback,
            tipWords = missed.take(cfg.readAloud.maxTipsPerItem)
        )
    }

    fun matchBestOption(heardAlternatives: List<String>, options: List<String>, lang: Lang): String? {
        if (options.isEmpty() || heardAlternatives.isEmpty()) return null
        val scored = options.map { option ->
            val bestScore = heardAlternatives.maxOfOrNull { alt ->
                val normOpt = normalizeText(option, lang)
                val normAlt = normalizeText(alt, lang)
                if (normOpt.isEmpty() || normAlt.isEmpty()) 0.0
                else if (normOpt == normAlt) 1.0
                else {
                    val optWords = normOpt.split(" ").filter { it.isNotEmpty() }
                    val altWords = normAlt.split(" ").filter { it.isNotEmpty() }
                    val matched = optWords.count { ow -> altWords.any { aw -> wordsMatch(ow, aw) } }
                    matched.toDouble() / optWords.size.toDouble()
                }
            } ?: 0.0
            option to bestScore
        }.sortedByDescending { it.second }

        val top = scored.first()
        val second = scored.getOrNull(1)?.second ?: 0.0
        return if (top.second >= 0.7 && top.second - second >= 0.25) top.first else null
    }

    fun wordsMatch(a: String, b: String): Boolean {
        if (a == b) return true
        if (a.isEmpty() || b.isEmpty()) return false
        val dist = editDistance(a, b)
        if (dist <= 1 && a.length >= 3) return true
        val longer = max(a.length, b.length)
        val similarity = 1.0 - dist.toDouble() / longer.toDouble()
        return similarity >= cfg.readAloud.wordMatchSimilarity
    }

    private fun editDistance(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        val prev = IntArray(n + 1) { it }
        val curr = IntArray(n + 1)
        for (i in 1..m) {
            curr[0] = i
            for (j in 1..n) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            System.arraycopy(curr, 0, prev, 0, n + 1)
        }
        return prev[n]
    }

    private fun splitOriginalWords(text: String): List<String> {
        return Normalizer.normalize(text, Normalizer.Form.NFC)
            .trim()
            .split(Regex("\\s+"))
            .filter { stripEdgePunctuation(it).isNotEmpty() }
    }

    private fun stripEdgePunctuation(word: String): String {
        return word.trim { ch ->
            ch.isWhitespace() || ch in ".,!?;:\"'()[]{}।॥-–—…"
        }
    }

    private fun normalizeWord(word: String, lang: Lang): String {
        return normalizeText(word, lang)
    }

    fun normalizeText(raw: String, lang: Lang): String {
        var s = Normalizer.normalize(raw, Normalizer.Form.NFC).lowercase()
        // Remove nukta (U+093C) and map chandrabindu (U+0901) to anusvara (U+0902)
        s = s.replace("\u093C", "").replace("\u0901", "\u0902")
        // Strip punctuation including Devanagari danda (।) and double danda (॥)
        s = s.replace(Regex("[.,!?;:\"'()\\[\\]{}।॥\\-–—…/]+"), " ")
        // Keep letters, combining marks (Devanagari matras!), digits, and spaces
        s = s.replace(Regex("[^\\p{L}\\p{M}\\p{N}\\s]"), "")
        s = s.trim().replace(Regex("\\s+"), " ")
        if (lang == Lang.EN && s.any { it.isDigit() }) {
            s = s.split(" ").joinToString(" ") { token ->
                val num = token.toIntOrNull()
                if (num != null && num in 0..20) englishSmallNumber(num) else token
            }
        }
        return s
    }

    private fun englishSmallNumber(n: Int): String = when (n) {
        0 -> "zero"; 1 -> "one"; 2 -> "two"; 3 -> "three"; 4 -> "four"; 5 -> "five"
        6 -> "six"; 7 -> "seven"; 8 -> "eight"; 9 -> "nine"; 10 -> "ten"; 11 -> "eleven"
        12 -> "twelve"; 13 -> "thirteen"; 14 -> "fourteen"; 15 -> "fifteen"; 16 -> "sixteen"
        17 -> "seventeen"; 18 -> "eighteen"; 19 -> "nineteen"; 20 -> "twenty"
        else -> n.toString()
    }
}
