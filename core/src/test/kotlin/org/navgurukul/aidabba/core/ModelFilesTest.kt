package org.navgurukul.aidabba.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.navgurukul.aidabba.core.ModelFiles.Result
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ModelFilesTest {
    @get:Rule val folder = TemporaryFolder()
    private val files by lazy { ModelFiles(folder.root) }
    private val good = mapOf("model.tzf" to "model", "vad.onnx" to "vad", "LICENSE.txt" to "free")

    private fun zip(entries: Map<String, String>) = ByteArrayOutputStream().also { b ->
        ZipOutputStream(b).use { z -> entries.forEach { (n, t) -> z.putNextEntry(ZipEntry(n)); z.write(t.toByteArray()); z.closeEntry() } }
    }.toByteArray()

    private fun packOf(zip: ByteArray, version: Int = 1, unpacked: Long = 1_000, kind: String = Pack.LISTEN) = pack(
        "m", kind = kind, version = version, bytes = zip.size.toLong(), unpacked = unpacked,
        sha256 = MessageDigest.getInstance("SHA-256").digest(zip).joinToString("") { "%02x".format(it) },
    )

    private fun nothingLeft(p: Pack) {
        assertFalse(files.isInstalled(p))
        assertTrue("temporary files are gone", File(folder.root, ".tmp").listFiles().orEmpty().isEmpty())
    }

    @Test fun aGoodPackIsInstalledAndRemoved() {
        val z = zip(good); val p = packOf(z)
        assertEquals(Result.OK, files.install(p, z.inputStream()))
        assertEquals("model", File(files.dir(p), "model.tzf").readText())
        files.remove(p)
        nothingLeft(p)
    }

    @Test fun aNewVersionReplacesTheOldOne() {
        val z = zip(good); val one = packOf(z); val two = packOf(z, version = 2)
        files.install(one, z.inputStream())
        assertEquals(Result.OK, files.install(two, z.inputStream()))
        assertTrue(files.isInstalled(two))
        assertFalse(files.isInstalled(one))
    }

    @Test fun aChangedShortOrLongFileIsRefused() {
        val z = zip(good); val p = packOf(z)
        val changed = z.copyOf().also { it[z.size / 2] = (it[z.size / 2] + 1).toByte() }
        for (bad in listOf(changed, z.copyOf(z.size - 1), z + 0, ByteArray(0))) {
            assertEquals(Result.WRONG_FILE, files.install(p, bad.inputStream()))
            nothingLeft(p)
        }
    }

    @Test fun aBadUpdateKeepsTheOldVersion() {
        val z = zip(good); val one = packOf(z)
        files.install(one, z.inputStream())
        assertEquals(Result.WRONG_FILE, files.install(packOf(z, version = 2), ByteArray(3).inputStream()))
        assertTrue(files.isInstalled(one))
    }

    @Test fun namesThatLeadOutsideAreRefused() {
        val z = zip(good + ("../../outside.txt" to "x")); val p = packOf(z)
        assertEquals(Result.WRONG_FILE, files.install(p, z.inputStream()))
        nothingLeft(p)
        assertFalse(File(folder.root, "outside.txt").exists())
    }

    @Test fun aPackBiggerInsideThanItSaysIsRefused() {
        val z = zip(good + ("big" to "0".repeat(5_000))); val p = packOf(z)
        assertEquals(Result.WRONG_FILE, files.install(p, z.inputStream()))
        nothingLeft(p)
    }

    @Test fun aPackWithoutItsLicenceOrModelIsRefused() {
        for (name in good.keys) {
            val z = zip(good - name); val p = packOf(z)
            assertEquals(name, Result.WRONG_FILE, files.install(p, z.inputStream()))
        }
    }

    @Test fun aVoiceWithABadTokenFileIsRefused() {
        val voice = mapOf("model.onnx" to "m", "espeak-ng-data/phontab" to "p", "LICENSE.txt" to "l")
        val ok = zip(voice + ("tokens.txt" to "_ 0\n^ 1\n$ 2\n")); val bad = zip(voice + ("tokens.txt" to "_ 0\r\n^ 1\r\n$ 2\r\n"))
        assertEquals(Result.WRONG_FILE, packOf(bad, kind = Pack.SPEAK).let { files.install(it, bad.inputStream()) })
        assertEquals(Result.OK, packOf(ok, kind = Pack.SPEAK).let { files.install(it, ok.inputStream()) })
    }

    @Test fun aBrokenDownloadLeavesNothing() {
        val z = zip(good); val p = packOf(z)
        val broken = object : InputStream() { override fun read(): Int = throw IOException("gone") }
        assertEquals(Result.NO_SPACE_OR_IO, files.install(p, broken))
        nothingLeft(p)
    }
}
