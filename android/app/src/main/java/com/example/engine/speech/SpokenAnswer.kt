package com.example.engine.speech

import java.text.Normalizer

/** Works out which answer a child said. It would rather ask again than guess, because a wrong guess costs the child a try. */
object SpokenAnswer {
    private val units = listOf(
        "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve",
        "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen"
    ).withIndex().associate { it.value to it.index }
    private val tens = listOf("twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety")
        .withIndex().associate { it.value to (it.index + 2) * 10 }

    /** Words that sound like a number. Only used when the answers are numbers. */
    private val soundsLike = mapOf("won" to "one", "to" to "two", "too" to "two", "for" to "four", "ate" to "eight", "tan" to "ten", "sex" to "six")

    /** [heard] is what the phone thinks was said, best guess first. */
    fun match(heard: List<String>, options: List<String>): String? {
        val opts = options.map { it to words(it, false) }.filter { it.second.isNotEmpty() }
        val numbers = opts.isNotEmpty() && opts.all { (_, w) -> w.all { it.toIntOrNull() != null } }
        for (h in heard) {
            val said = words(h, numbers)
            opts.filter { it.second == said }.singleOrNull()?.let { return it.first }
            val named = opts.filter { contains(said, it.second) }
            // "Red" is inside "dark red", so the longer answer wins.
            val longest = named.filter { a -> named.none { b -> b !== a && b.second.size > a.second.size && contains(b.second, a.second) } }
            if (longest.size == 1) return longest[0].first
            if (longest.size > 1) return null
        }
        if (numbers) return null
        // A near miss counts only if it is close to one answer and clearly further from the rest.
        for (h in heard) {
            val said = words(h, false).joinToString(" ")
            val byDistance = opts.map { it.first to distance(said, it.second.joinToString(" ")) }.sortedBy { it.second }
            val (best, d) = byDistance.first()
            val next = byDistance.getOrNull(1)?.second ?: Int.MAX_VALUE
            val length = words(best, false).joinToString(" ").length
            if (words(best, false).none { w -> w.any(Char::isDigit) } && length >= 5 && d <= length / 4 && next - d >= 2) return best
        }
        return null
    }

    /** The one number that was said, or null if there was none or more than one. */
    fun number(heard: List<String>): Int? {
        for (h in heard) {
            val found = words(h, true).mapNotNull { it.toIntOrNull() }.distinct()
            if (found.size == 1) return found[0].takeIf { it in 0..9999 }
            if (found.size > 1) return null
        }
        return null
    }

    /** Plain lower-case words, with number words turned into digits. */
    private fun words(text: String, numbers: Boolean): List<String> {
        val plain = Normalizer.normalize(text, Normalizer.Form.NFC).lowercase()
            .replace(Regex("(\\d),(\\d{3})\\b"), "$1$2")
            .replace(Regex("(^|\\s)[-−](?=\\d)"), "$1minus ").replace("°c", " degrees celsius").replace("°", " degrees ")
            .replace(Regex("(?<=[a-z])[.'’](?=[a-z])"), "").replace(Regex("[^\\p{L}\\p{M}\\p{N}]+"), " ").trim()
        val raw = plain.split(" ").filter { it.isNotEmpty() }.map { if (numbers) soundsLike[it] ?: it else it }
        val out = mutableListOf<String>()
        var i = 0
        while (i < raw.size) {
            var total = 0; var part = 0; var last = -1; val start = i
            while (i < raw.size) {
                val w = raw[i]
                val u = units[w]; val t = tens[w]
                if (u != null && (last == -1 || last >= 100 || (last in 20..90 && u in 1..9))) { part += u; last = if (u == 0) 0 else 1 }
                else if (t != null && (last == -1 || last >= 100)) { part += t; last = t }
                else if (w == "hundred" && part in 1..9) { part *= 100; last = 100 }
                else if (w == "thousand" && part > 0 && total == 0) { total = part * 1000; part = 0; last = 1000 }
                else if (w == "and" && last >= 100 && i + 1 < raw.size && (raw[i + 1] in units || raw[i + 1] in tens)) { /* one hundred and five */ }
                else break
                i++
            }
            if (i > start) out += (total + part).toString() else { out += raw[i].toIntOrNull()?.toString() ?: raw[i]; i++ }
        }
        // "Minus 3" is one thing.
        return out.fold(mutableListOf()) { a, w -> if (a.lastOrNull() in setOf("minus", "negative") && w.toIntOrNull() != null) a[a.lastIndex] = "-$w" else a += w; a }
    }

    private fun contains(said: List<String>, option: List<String>) = said.windowed(option.size).any { it == option }

    private fun distance(a: String, b: String): Int {
        var row = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val next = IntArray(b.length + 1); next[0] = i
            for (j in 1..b.length) next[j] = minOf(next[j - 1] + 1, row[j] + 1, row[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            row = next
        }
        return row[b.length]
    }
}
