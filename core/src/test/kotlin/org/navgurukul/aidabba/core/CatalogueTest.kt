package org.navgurukul.aidabba.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Checks the catalogue the app ships with. */
class CatalogueTest {
    private val packs = Catalogue.parse(File(System.getProperty("assets"), "catalogue.json").readText())

    @Test fun everyModelKeepsThePromises() {
        assertTrue(packs.isNotEmpty())
        assertEquals("ids are used once", packs.size, packs.map { it.id }.toSet().size)
        for (p in packs) {
            assertTrue("${p.id}: under 100 MB", p.bytes in 1..Pack.MAX_BYTES)
            assertTrue("${p.id}: unpacked", p.unpacked >= p.bytes)
            assertTrue("${p.id}: hash", Regex("[0-9a-f]{64}").matches(p.sha256))
            assertTrue("${p.id}: https", p.url.startsWith("https://") && p.licenceUrl.startsWith("https://"))
            assertTrue("${p.id}: a new version is a new file", p.url.endsWith("/${p.id}-${p.version}.zip"))
            assertTrue("${p.id}: says who made it", p.maker.isNotBlank() && p.licence.isNotBlank())
            assertTrue("${p.id}: languages", p.languages.isNotEmpty())
            assertTrue("${p.id}: both languages of the app", (p.name.values + p.about.values).none { it.isBlank() })
        }
    }

    @Test fun kindsFromALaterVersionAreLeftOut() {
        val one = """{"id":"x","version":1,"kind":"text","name":{"en":"a","hi":"b"},"about":{"en":"a","hi":"b"},
            "languages":["en"],"maker":"m","licence":"l","licenceUrl":"u","url":"u","bytes":1,"unpacked":1,"sha256":"s"}"""
        assertEquals(0, Catalogue.parse("""{"packs":[$one]}""").size)
        assertEquals(1, Catalogue.parse("""{"packs":[${one.replace("\"text\"", "\"speak\"")}]}""").size)
    }
}
