package org.navgurukul.aidabba.core

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipException
import java.util.zip.ZipInputStream

/**
 * The models on the phone: `<root>/<id>/<version>/`. A model is there or it isn't: it is unpacked beside its place and
 * moved in one step, so an engine in another process never sees half of one.
 */
class ModelFiles(private val root: File) {
    enum class Result { OK, WRONG_FILE, NO_SPACE_OR_IO }

    private val temp = File(root, ".tmp")

    fun dir(pack: Pack) = File(File(root, pack.id), pack.version.toString())
    fun isInstalled(pack: Pack) = dir(pack).isDirectory

    /**
     * Checks and unpacks a downloaded pack. The hash is taken from the copy in the app's own storage while it is
     * written, so the file that was checked is the file that is used, even if the download is changed meanwhile.
     */
    fun install(pack: Pack, download: InputStream): Result {
        val zip = File(temp, "${pack.id}.zip")
        val part = File(temp, pack.id)
        try {
            temp.deleteRecursively() // also what an earlier, interrupted try left
            temp.mkdirs()
            if (copyAndHash(download, zip, pack.bytes) != pack.sha256.lowercase()) return Result.WRONG_FILE
            if (!unzip(zip, part, pack.unpacked) || !usable(pack, part)) return Result.WRONG_FILE
            val place = dir(pack)
            place.parentFile?.mkdirs()
            discard(place)
            if (!part.renameTo(place)) return Result.NO_SPACE_OR_IO
            place.parentFile?.listFiles()?.filter { it != place }?.forEach { discard(it) }
            return Result.OK
        } catch (_: ZipException) {
            return Result.WRONG_FILE
        } catch (_: IOException) {
            return Result.NO_SPACE_OR_IO
        } finally {
            zip.delete()
            part.deleteRecursively()
        }
    }

    fun remove(pack: Pack) = discard(File(root, pack.id))

    /** Moves a folder away first, so it is gone in one step, then deletes it. */
    private fun discard(place: File) {
        if (!place.exists()) return
        temp.mkdirs()
        val away = File(temp, "old-${System.nanoTime()}")
        if (place.renameTo(away)) away.deleteRecursively() else place.deleteRecursively()
    }

    /** The SHA-256 of what was copied, or "" when it is longer than [size]. */
    private fun copyAndHash(from: InputStream, to: File, size: Long): String {
        val sum = MessageDigest.getInstance("SHA-256")
        var left = size
        to.outputStream().use { out ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = from.read(buf)
                if (n < 0) break
                left -= n
                if (left < 0) return ""
                sum.update(buf, 0, n)
                out.write(buf, 0, n)
            }
        }
        return sum.digest().joinToString("") { "%02x".format(it) }
    }

    /** False when a name leads outside [to] or the files are bigger than the catalogue says. */
    private fun unzip(zip: File, to: File, size: Long): Boolean {
        var left = size
        val inside = to.canonicalPath + File.separator
        ZipInputStream(zip.inputStream().buffered()).use { z ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val e = z.nextEntry ?: break
                val f = File(to, e.name)
                if (!f.canonicalPath.startsWith(inside)) return false
                if (e.isDirectory) { f.mkdirs(); continue }
                f.parentFile?.mkdirs()
                f.outputStream().use { out ->
                    while (true) {
                        val n = z.read(buf)
                        if (n < 0) break
                        left -= n
                        if (left < 0) return false
                        out.write(buf, 0, n)
                    }
                }
            }
        }
        return true
    }

    private fun usable(pack: Pack, dir: File): Boolean =
        pack.files.all { File(dir, it).exists() } &&
            (pack.kind != Pack.SPEAK || VoiceTokens.valid(File(dir, "tokens.txt").readText()))
}
