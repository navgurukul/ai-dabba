package org.navgurukul.aidabba.core

import org.json.JSONArray

/**
 * What the listening engine has heard so far. It sends JSON events: "commit" adds words that stay, "partial" replaces
 * the words that may still change, "replace" replaces everything, "eou" is a pause that may be the end.
 */
class Transcript {
    private val done = StringBuilder()
    private var open = ""

    /** True once the engine is more sure than not that the speaker has finished a sentence. */
    var ended = false
        private set

    fun add(events: String) {
        val all = JSONArray(events)
        for (i in 0 until all.length()) {
            val e = all.getJSONObject(i)
            when (e.optString("type")) {
                "commit" -> { append(done, e.optJSONArray("words")); open = "" }
                "replace" -> { done.clear(); append(done, e.optJSONArray("words")); open = "" }
                "partial" -> open = StringBuilder().also { append(it, e.optJSONArray("open")); append(it, e.optJSONArray("tail")) }.toString()
                "eou" -> if (e.optDouble("p", 0.0) > 0.5 && text.isNotEmpty()) ended = true // not a pause before the first word
            }
        }
    }

    val text: String get() = StringBuilder(done).also { b ->
        if (b.isNotEmpty() && open.isNotEmpty() && !open.startsWith(JOIN)) b.append(' ')
        b.append(open.removePrefix(JOIN))
    }.toString().trim()

    private fun append(b: StringBuilder, words: JSONArray?) {
        for (i in 0 until (words?.length() ?: 0)) {
            val w = words!!.getJSONObject(i)
            val join = w.optBoolean("join", false)
            if (b.isNotEmpty() && !join) b.append(' ')
            if (b.isEmpty() && join && b !== done) b.append(JOIN)
            b.append(w.optString("text"))
        }
    }

    // Marks an open part whose first word belongs to the last finished one.
    private companion object { const val JOIN = "\u2060" }
}
