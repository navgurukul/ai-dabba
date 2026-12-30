package org.navgurukul.aidabba.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TranscriptTest {
    private fun w(vararg t: String) = t.joinToString(",", "[", "]") { """{"text":"$it","start":0.1,"end":0.2}""" }

    @Test fun openWordsAreReplacedAndFinishedWordsStay() {
        val t = Transcript()
        t.add("[]")
        assertEquals("", t.text)
        t.add("""[{"type":"partial","open":${w("एक")},"tail":${w("आद")}}]""")
        assertEquals("एक आद", t.text)
        t.add("""[{"type":"commit","words":${w("एक", "आदमी")}},{"type":"partial","open":[],"tail":${w("पूरी")}}]""")
        assertEquals("एक आदमी पूरी", t.text)
        t.add("""[{"type":"commit","words":${w("पूरी", "रात")}}]""")
        assertEquals("एक आदमी पूरी रात", t.text)
        t.add("""[{"type":"replace","words":${w("नया")}}]""")
        assertEquals("नया", t.text)
    }

    @Test fun joinedPiecesGetNoSpace() {
        val joined = """{"text":"ing","join":true}"""
        val t = Transcript()
        t.add("""[{"type":"commit","words":${w("sing")}},{"type":"partial","open":[$joined],"tail":[]}]""")
        assertEquals("singing", t.text)
        t.add("""[{"type":"commit","words":[$joined]}]""")
        assertEquals("singing", t.text)
    }

    @Test fun onlyASurePauseEndsTheTurn() {
        val t = Transcript()
        t.add("""[{"type":"eou","at":0.5,"p":0.9}]""")
        assertFalse("nothing was said yet", t.ended)
        t.add("""[{"type":"commit","words":${w("हाँ")}},{"type":"eou","at":1.0,"p":0.4}]""")
        assertFalse(t.ended)
        t.add("""[{"type":"eou","at":3.1,"p":0.93}]""")
        assertTrue(t.ended)
    }

    @Test fun theRatingCardIsQuiet() {
        val r = RatingRule(opens = 3, finished = 2, rated = false, closed = 0, opensWhenClosed = 0)
        assertTrue(r.show)
        assertFalse(r.copy(opens = 2).show)
        assertFalse(r.copy(finished = 1).show)
        assertFalse(r.copy(rated = true).show)
        assertFalse(r.copy(opens = 5, closed = 1, opensWhenClosed = 3).show)
        assertTrue(r.copy(opens = 8, closed = 1, opensWhenClosed = 3).show)
        assertFalse(r.copy(opens = 99, closed = 2, opensWhenClosed = 3).show)
    }
}
