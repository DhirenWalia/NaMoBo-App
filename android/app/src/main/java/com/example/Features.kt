package com.example

/** Parts of the app that are finished but hidden for this release. */
object Features {
    /** Hindi and Hinglish wording, the Hindi subject and Hindi questions. Also see `localeFilters` in build.gradle.kts. */
    const val HINDI = false

    /** Reading Lab and spoken answers. These need the microphone permission back in AndroidManifest.xml. */
    const val MICROPHONE = false

    /** The subjects a parent or child can pick. */
    fun <T> subjects(all: List<Pair<String, T>>): List<Pair<String, T>> = if (HINDI) all else all.filter { it.first != "HINDI" }

    /** True if a question from the pack belongs in this release. */
    fun shows(kind: String, lang: String): Boolean = (HINDI || lang != "hi") && (MICROPHONE || kind != "READ_ALOUD")
}
