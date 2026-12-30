package org.navgurukul.aidabba.engine

import android.os.Process
import org.navgurukul.aidabba.core.Transcript
import java.io.File

/** TinyASR's C interface, through native/listen_jni.c. Keep the names: the C side is found by them. */
internal object TinyAsr {
    init { System.loadLibrary("tinyasr_jni") }
    external fun load(model: String, vad: String): Long
    external fun useFastCores(): Int
    external fun threads(model: Long, n: Int)
    external fun start(model: Long, lang: String, lowCpu: Boolean): Long
    external fun push(session: Long, samples: FloatArray): ByteArray
    external fun finish(session: Long): ByteArray
    external fun end(session: Long)
    external fun free(model: Long)
}

/** A listening model. Use it from one thread at a time. */
class ListenEngine(dir: File) {
    private val model = TinyAsr.load(File(dir, "model.tzf").path, File(dir, "vad.onnx").path)

    /** Listens to 16 kHz sound in one [language]. [block] pushes the sound; the session ends with it. */
    fun <R> listen(language: String, block: (Session) -> R): R {
        val fast = TinyAsr.useFastCores()
        TinyAsr.threads(model, if (fast == 0) 2 else fast.coerceAtMost(4))
        val s = Session(TinyAsr.start(model, language, !Process.is64Bit()))
        try { return block(s) } finally { TinyAsr.end(s.id) }
    }

    fun free() = TinyAsr.free(model)

    class Session internal constructor(internal val id: Long) {
        val heard = Transcript()
        fun push(samples: FloatArray) = heard.add(TinyAsr.push(id, samples).decodeToString())
        fun finish() = heard.add(TinyAsr.finish(id).decodeToString())
    }
}
