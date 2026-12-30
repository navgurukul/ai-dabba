package org.navgurukul.aidabba.core

/** Cuts long text into pieces the voice makes one at a time, so the sound starts after the first one. */
object Sentences {
    private const val ENDS = ".?!\u0964\u0965"
    private const val CLOSERS = "\"'\u201D\u2019)]"

    fun split(text: String, max: Int = 240): List<String> {
        val out = ArrayList<String>()
        var from = 0
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (c == '\n') {
                out += text.substring(from, i); from = i + 1
            } else if (c in ENDS) {
                var end = i + 1
                while (end < text.length && (text[end] in ENDS || text[end] in CLOSERS)) end++
                // "3.5" and "navgurukul.org" are not sentence ends; the Hindi full stop always is.
                if (end == text.length || text[end].isWhitespace() || c == '\u0964' || c == '\u0965') {
                    out += text.substring(from, end); from = end
                }
                i = end - 1
            }
            i++
        }
        out += text.substring(from)
        return out.flatMap { shorten(it.trim(), max) }.filter { s -> s.any { it.isLetterOrDigit() } }
    }

    /** A sentence that is too long is cut at a comma, else at a space, else where it must be. */
    private fun shorten(s: String, max: Int): List<String> {
        if (s.length <= max) return listOf(s)
        val head = s.substring(0, max)
        var cut = head.lastIndexOfAny(charArrayOf(',', ';', ':')) + 1
        if (cut < max / 3) cut = head.lastIndexOf(' ')
        if (cut <= 0) cut = if (head.last().isHighSurrogate()) max - 1 else max
        return listOf(s.substring(0, cut).trim()) + shorten(s.substring(cut).trim(), max)
    }
}
