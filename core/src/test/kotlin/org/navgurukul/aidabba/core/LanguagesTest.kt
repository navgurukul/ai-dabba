package org.navgurukul.aidabba.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LanguagesTest {
    @Test fun oneLanguageHasManyNames() {
        for (tag in listOf("hi-IN", "hin-IND", "hi_IN", "HI-in", "hi-Deva-IN", "hin_IND")) assertEquals(tag, "hi" to "IN", Languages.parts(tag))
        assertEquals("hi" to "", Languages.parts("hin"))
        assertEquals("" to "", Languages.parts(""))
    }

    @Test fun closenessOfAMatch() {
        assertEquals(Match.COUNTRY, Languages.match("eng-IND", "en-IN"))
        assertEquals(Match.LANGUAGE, Languages.match("en-US", "en-IN"))
        assertEquals(Match.LANGUAGE, Languages.match("en-US", "en"))
        assertEquals(Match.LANGUAGE, Languages.match("en", "en-IN"))
        assertEquals(Match.NONE, Languages.match("ta-IN", "hi-IN"))
        assertEquals(Match.NONE, Languages.match("", "hi-IN"))
    }

    @Test fun aModelOnThePhoneWinsOverACloserOneThatIsNot() {
        val near = pack("near", listOf("en-IN"))
        val far = pack("far", listOf("en-US"))
        assertEquals("near", Languages.find("en-IN", listOf(far, near)) { false }?.pack?.id)
        assertEquals("far", Languages.find("en-IN", listOf(far, near)) { it.id == "far" }?.pack?.id)
        assertNull(Languages.find("ta", listOf(far, near)) { true })
    }
}

internal fun pack(id: String, languages: List<String> = listOf("en"), kind: String = Pack.LISTEN, version: Int = 1,
                  bytes: Long = 0, unpacked: Long = 1_000, sha256: String = "") = Pack(
    id, version, kind, mapOf("en" to id, "hi" to id), mapOf("en" to "", "hi" to ""), languages, "m", "l", "u", false, "u",
    bytes, unpacked, sha256, true,
)
