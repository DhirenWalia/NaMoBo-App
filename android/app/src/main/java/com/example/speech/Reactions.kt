package com.example.speech

import android.content.Context
import org.json.JSONObject

/** What Tara says after an answer, from assets/content/reactions.json. Each line has a recording. */
class Reactions(private val context: Context) {
    enum class Moment { FIRST, KEPT, ALMOST, LEARN, RAPID, DRAWING }

    val lines: Map<Moment, List<String>> by lazy {
        val json = JSONObject(context.assets.open("content/reactions.json").bufferedReader().use { it.readText() })
        Moment.entries.associateWith { m -> json.getJSONArray(m.name.lowercase()).let { a -> List(a.length()) { a.getString(it) } } }
    }
    private val last = mutableMapOf<Moment, String>()

    /** A line for this moment, never the same one twice in a row. */
    fun pick(moment: Moment): String {
        val all = lines.getValue(moment)
        return (all - setOfNotNull(last[moment])).ifEmpty { all }.random().also { last[moment] = it }
    }
}
