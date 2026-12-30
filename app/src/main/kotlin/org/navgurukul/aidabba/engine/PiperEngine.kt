package org.navgurukul.aidabba.engine

import android.os.Process
import com.k2fsa.sherpa.onnx.GenerationConfig
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import org.navgurukul.aidabba.core.VoiceTokens
import java.io.File

/** A Piper voice, read by sherpa-onnx 1.13.8. */
class PiperEngine(dir: File) {
    private val tts: OfflineTts

    init {
        val tokens = File(dir, "tokens.txt")
        check(VoiceTokens.valid(tokens.readText())) { "tokens.txt can't be read" }
        val espeak = File(dir, "espeak-ng-data").path
        // The pronunciation part is set up once per process, for the first voice. Another voice needs a new process:
        // Android starts it again at once for the app that is speaking.
        val first = espeakDir
        if (first != null && first != espeak) Process.killProcess(Process.myPid())
        espeakDir = espeak
        val vits = OfflineTtsVitsModelConfig(
            model = File(dir, "model.onnx").path, tokens = tokens.path, dataDir = espeak, lexicon = "",
            noiseScale = 0.667f, noiseScaleW = 0.8f, lengthScale = 1.0f,
        )
        tts = OfflineTts(config = OfflineTtsConfig(
            model = OfflineTtsModelConfig(vits = vits, numThreads = 2, debug = false, provider = "cpu"), maxNumSentences = 1,
        ))
    }

    val sampleRate: Int get() = tts.sampleRate()

    // Not generateWithConfigAndCallback: the engine looks for invoke(float[]) on the callback, which Kotlin 2's lambdas
    // don't have, and the process ends. Only this silenceScale counts; the default 0.2 cuts every pause.
    fun say(text: String, speed: Float): FloatArray =
        tts.generateWithConfig(text, GenerationConfig(silenceScale = 1.0f, speed = speed, sid = 0)).samples

    fun free() = tts.release()

    private companion object { var espeakDir: String? = null }
}
