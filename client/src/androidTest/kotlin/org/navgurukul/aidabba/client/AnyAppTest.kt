package org.navgurukul.aidabba.client

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.math.sqrt

/** Runs in another app, with another key, on the build people get. The order matters: the models are downloaded once. */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class AnyAppTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val ctx: Context = inst.targetContext
    private val device = UiDevice.getInstance(inst)
    private val listener = ComponentName(APP, "$APP.ListenService")

    private fun say(line: String) { Log.i("AiDabbaCheck", line) }

    private fun picture(name: String) {
        val folder = File(ctx.getExternalFilesDir(null), "screens").apply { mkdirs() }
        device.takeScreenshot(File(folder, "$name.png"))
    }

    @Test fun a1_theTwoAppsHaveDifferentKeys() {
        assertNotEquals(PackageManager.SIGNATURE_MATCH, ctx.packageManager.checkSignatures(ctx.packageName, APP))
    }

    @Test fun a2_aMissingModelIsSaidInTheStandardWay() {
        assertEquals(SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE, listen("hi-IN", clip("hi.wav")).error)
        withVoice { tts ->
            assertEquals(TextToSpeech.LANG_MISSING_DATA, tts.isLanguageAvailable(Locale("hi", "IN")))
            assertEquals(TextToSpeech.LANG_NOT_SUPPORTED, tts.isLanguageAvailable(Locale("ta", "IN")))
        }
    }

    @Test fun b_modelsAreDownloadedOnTheModelsPage() {
        val start = SystemClock.elapsedRealtime()
        // The page a voice app opens when a voice is missing.
        ctx.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).setPackage(APP).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        assertTrue("the models page opens", device.wait(Until.hasObject(By.pkg(APP).textStartsWith("Download ")), 30_000))
        picture("1-models")
        var ready = 0
        while (ready < 3) {
            assertTrue("3 models in 8 minutes, got $ready", SystemClock.elapsedRealtime() - start < 480_000)
            val seen = HashSet<String>()
            toTop()
            for (page in 0..5) try {
                device.findObjects(By.pkg(APP).textStartsWith("Download ")).firstOrNull { it.text.endsWith("MB") }?.click()
                device.waitForIdle()
                // Every card has its own title: the nearest one above a "Remove" is the model that is here.
                for (o in device.findObjects(By.pkg(APP).text("Remove"))) {
                    val y = o.visibleBounds.top
                    TITLES.flatMap { device.findObjects(By.pkg(APP).text(it)) }.filter { it.visibleBounds.top < y }
                        .maxByOrNull { it.visibleBounds.top }?.let { seen += it.text }
                }
                scroll(Direction.DOWN)
            } catch (_: StaleObjectException) { // the page changes while a download runs: look again
            }
            ready = seen.size
        }
        toTop()
        picture("2-models-ready")
        say("3 models downloaded, checked and unpacked in ${(SystemClock.elapsedRealtime() - start) / 1000} s")

        // Android itself refuses until the person has allowed AI Dabba the microphone, also for a recording.
        // Firebase Test Lab gives every app the microphone when it installs it: nothing to ask there.
        if (ctx.packageManager.checkPermission(Manifest.permission.RECORD_AUDIO, APP) == PackageManager.PERMISSION_GRANTED) return
        assertEquals(SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS, listen("en-US", clip("en.wav")).error)
        device.wait(Until.findObject(By.pkg(APP).text("Allow the microphone")), 5_000).click()
        device.wait(Until.findObject(By.textStartsWith("While using")), 20_000).click()
        assertTrue(device.wait(Until.gone(By.pkg(APP).text("Allow the microphone")), 10_000))
    }

    private fun scroll(d: Direction) {
        val w = device.displayWidth / 2
        val h = device.displayHeight
        if (d == Direction.DOWN) device.swipe(w, h * 65 / 100, w, h * 40 / 100, 25) else device.swipe(w, h * 35 / 100, w, h * 75 / 100, 10)
        device.waitForIdle()
    }

    private fun toTop() = repeat(6) { scroll(Direction.UP) }

    @Test fun c_ourVoiceSpeaksForAnotherApp() = withVoice { tts ->
        assertEquals(TextToSpeech.LANG_COUNTRY_AVAILABLE, tts.isLanguageAvailable(Locale("en", "IN")))
        assertEquals(TextToSpeech.LANG_AVAILABLE, tts.isLanguageAvailable(Locale.US))
        assertEquals(TextToSpeech.LANG_NOT_SUPPORTED, tts.isLanguageAvailable(Locale("ta", "IN")))
        assertTrue(tts.voices.any { it.name == "navgurukul-hi-en:hi-IN" })
        assertTrue(tts.setLanguage(Locale.US) >= TextToSpeech.LANG_AVAILABLE)
        val cold = spoken(tts, SENTENCE, "cold")
        val warm = spoken(tts, SENTENCE, "warm")
        val sound = Wav.read(warm.file.readBytes())
        say("speaking: first sound after ${cold.first} ms with the voice not in memory, ${warm.first} ms with it; " +
            "%.1f s of sound made in %.1f s; loudness %.3f".format(sound.seconds(), warm.all / 1000.0, sound.level()))
        assertTrue("not silent: ${sound.level()}", sound.level() > 0.01)
        // Our own recogniser understands our own voice.
        val heard = listen("en-US", sound)
        say("the voice, heard by the recogniser: \"${heard.text}\"")
        assertTrue("understood: ${heard.text}", share(SENTENCE, heard.text) >= 0.7)
        assertTrue(tts.setLanguage(Locale("hi", "IN")) >= TextToSpeech.LANG_AVAILABLE)
        val hindi = listen("hi-IN", Wav.read(spoken(tts, HINDI, "hindi").file.readBytes()))
        say("the voice in Hindi, heard by the recogniser: \"${hindi.text}\"")
        assertTrue("understood: ${hindi.text}", share(HINDI, hindi.text) >= 0.6)
        // Long text comes in pieces and can be stopped.
        val done = CountDownLatch(1)
        tts.setOnUtteranceProgressListener(object : Progress() { override fun onStop(id: String?, interrupted: Boolean) = done.countDown() })
        tts.speak((SENTENCE + " ").repeat(40), TextToSpeech.QUEUE_FLUSH, null, "long")
        SystemClock.sleep(3_000)
        tts.stop()
        assertTrue("stops", done.await(10, TimeUnit.SECONDS))
    }

    @Test fun d1_ourRecogniserWritesDownAnotherAppsRecording() {
        for ((file, language, words) in listOf(
            Triple("en.wav", "en-US", "And so my fellow Americans ask not what your country can do for you ask what you can do for your country"),
            Triple("hi.wav", "hi-IN", "कुतूहल गाँव में आधे घंटे टहलना समय की हानि नहीं है"),
        )) {
            val sound = clip(file)
            for (state in listOf("not in memory", "in memory")) {
                val heard = listen(language, sound)
                val share = share(words, heard.text)
                say("$language, model $state: %.0f%% of the words right, %.1f s of sound written down in %.1f s, ${heard.partials} partial results: "
                    .format(share * 100, sound.seconds(), heard.millis / 1000.0) + "\"${heard.text}\"")
                assertEquals(null, heard.error)
                assertTrue("$language: ${heard.text}", share >= 0.7)
                assertTrue("partial results", heard.partials > 0)
            }
        }
        // As a person speaks: the sound comes no faster than it is spoken.
        for ((file, language) in listOf("en.wav" to "en-US", "hi.wav" to "hi-IN")) {
            val sound = clip(file)
            val live = listen(language, sound, live = true)
            say("$language, live: the text was ready %.1f s after the last word".format(live.millis / 1000.0 - sound.seconds()))
            assertEquals(null, live.error)
        }
        // The same words when the caller records at another rate.
        val at44 = listen("en", clip("en.wav").at(44_100))
        assertTrue(at44.text, share("ask not what your country can do for you", at44.text) >= 0.8)
        val memory = Regex("TOTAL PSS:\\s+(\\d+)").find(device.executeShellCommand("dumpsys meminfo $APP:speech"))?.groupValues?.get(1)?.toInt()
        say("memory of the engines' process with a voice and a listening model: ${memory?.div(1024)} MB")
    }

    @Test fun d2_wrongCallsGetTheStandardErrors() {
        val good = clip("en.wav")
        assertEquals("no such language", SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, listen("ta-IN", good).error)
        assertEquals("stereo", SpeechRecognizer.ERROR_AUDIO, listen("en-US", good, channels = 2).error)
        assertEquals("float samples", SpeechRecognizer.ERROR_AUDIO, listen("en-US", good, encoding = AudioFormat.ENCODING_PCM_FLOAT).error)
        assertEquals("96 kHz", SpeechRecognizer.ERROR_AUDIO, listen("en-US", good, rate = 96_000).error)
        assertEquals("silence", SpeechRecognizer.ERROR_NO_MATCH, listen("en-US", Wav(16_000, ShortArray(32_000))).error)
        assertEquals("nothing", SpeechRecognizer.ERROR_NO_MATCH, listen("en-US", Wav(16_000, ShortArray(0))).error)
        assertEquals("still works after them", null, listen("en-US", good).error)
        val twice = listen("en-US", good, again = true)
        assertEquals("a caller may start again as soon as it has its answer", null, twice.error)
        assertTrue(twice.text, share("ask not what your country can do for you", twice.text) >= 0.8)
    }

    @Test fun d3_languagesAreListed() {
        val done = CountDownLatch(1)
        var support: RecognitionSupport? = null
        inst.runOnMainSync {
            val r = SpeechRecognizer.createSpeechRecognizer(ctx, listener)
            r.checkRecognitionSupport(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH), ctx.mainExecutor, object : RecognitionSupportCallback {
                override fun onSupportResult(s: RecognitionSupport) { support = s; done.countDown() }
                override fun onError(error: Int) = done.countDown()
            })
        }
        assertTrue(done.await(20, TimeUnit.SECONDS))
        assertEquals(setOf("hi", "mr", "ur", "en", "es", "it", "pt"), support?.installedOnDeviceLanguages?.toSet())
    }

    @Test fun e_ourScreensOpenFromAnotherApp() {
        ctx.startActivity(Intent(Intent.ACTION_PROCESS_TEXT).setType("text/plain").setPackage(APP)
            .putExtra(Intent.EXTRA_PROCESS_TEXT, SENTENCE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        assertTrue("it is being read", device.wait(Until.hasObject(By.pkg(APP).text("Stop")), 20_000))
        picture("3-read-aloud")
        assertTrue("it ends", device.wait(Until.hasObject(By.pkg(APP).text("Listen again")), 60_000))
        device.pressBack()

        val speech = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).setPackage(APP).putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
        assertNotNull(speech.resolveActivity(ctx.packageManager))
        ctx.startActivity(speech.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        assertTrue("listens", device.wait(Until.hasObject(By.pkg(APP).text("Done")), 20_000))
        picture("4-speech-screen")
        device.findObject(By.pkg(APP).text("Done"))?.click()
        // The emulator's microphone is silent, so the screen must say that it heard nothing.
        assertTrue("says so", device.wait(Until.hasObject(By.pkg(APP).textStartsWith("No words were heard")), 30_000))
        picture("5-heard-nothing")
        device.pressBack()
    }

    @Test fun f_removingAModelTakesItAway() {
        ctx.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).setPackage(APP).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        assertTrue(device.wait(Until.hasObject(By.pkg(APP)), 20_000))
        toTop()
        device.wait(Until.findObject(By.pkg(APP).text("Remove")), 5_000).click() // the voice is the first card
        device.wait(Until.findObject(By.pkg(APP).text("Tap again to remove")), 5_000).click()
        assertTrue(device.wait(Until.hasObject(By.pkg(APP).textStartsWith("Download ")), 20_000))
        SystemClock.sleep(3_000)
        withVoice { assertEquals(TextToSpeech.LANG_MISSING_DATA, it.isLanguageAvailable(Locale("hi", "IN"))) }
        assertEquals("listening still works", null, listen("en-US", clip("en.wav")).error)
    }

    // Speaking

    private abstract class Progress : UtteranceProgressListener() {
        override fun onStart(id: String?) = Unit
        override fun onDone(id: String?) = Unit
        @Deprecated("Deprecated in Java") override fun onError(id: String?) = Unit
    }

    private fun withVoice(block: (TextToSpeech) -> Unit) {
        val ready = CountDownLatch(1)
        var status = TextToSpeech.ERROR
        val tts = TextToSpeech(ctx, { status = it; ready.countDown() }, APP)
        try {
            assertTrue(ready.await(30, TimeUnit.SECONDS))
            assertEquals("our engine answers another app", TextToSpeech.SUCCESS, status)
            block(tts)
        } finally { tts.shutdown() }
    }

    private class Spoken(val file: File, val first: Long, val all: Long)

    private fun spoken(tts: TextToSpeech, text: String, name: String): Spoken {
        val file = File(ctx.cacheDir, "$name.wav")
        val done = CountDownLatch(1)
        var first = -1L
        var error: Int? = null
        val start = SystemClock.elapsedRealtime()
        tts.setOnUtteranceProgressListener(object : Progress() {
            override fun onAudioAvailable(id: String?, audio: ByteArray?) { if (first < 0) first = SystemClock.elapsedRealtime() - start }
            override fun onDone(id: String?) = done.countDown()
            override fun onError(id: String?, code: Int) { error = code; done.countDown() }
        })
        assertEquals(TextToSpeech.SUCCESS, tts.synthesizeToFile(text, null, file, name))
        assertTrue("speaks within a minute", done.await(60, TimeUnit.SECONDS))
        assertEquals(null, error)
        return Spoken(file, first, SystemClock.elapsedRealtime() - start)
    }

    // Listening

    private class Heard(val text: String, val error: Int?, val partials: Int, val millis: Long)

    private fun clip(name: String) = Wav.read(inst.context.assets.open(name).use { it.readBytes() })

    private fun listen(language: String, sound: Wav, rate: Int = sound.rate, channels: Int = 1, encoding: Int = AudioFormat.ENCODING_PCM_16BIT, again: Boolean = false, live: Boolean = false): Heard {
        val pipes = ArrayList<ParcelFileDescriptor>()
        val done = CountDownLatch(1)
        var text = ""
        var error: Int? = null
        var partials = 0
        lateinit var r: SpeechRecognizer
        var more = again
        val start = SystemClock.elapsedRealtime()
        fun begin() {
            val (read, write) = ParcelFileDescriptor.createPipe()
            r.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, read)
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, rate)
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, channels)
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, encoding))
            pipes += read
            thread { try { ParcelFileDescriptor.AutoCloseOutputStream(write).use { out ->
                val bytes = sound.bytes()
                val step = if (live) sound.rate / 10 * 2 else bytes.size.coerceAtLeast(1)
                for (from in bytes.indices step step) {
                    if (live) SystemClock.sleep((from / 2 * 1000L / sound.rate - (SystemClock.elapsedRealtime() - start)).coerceAtLeast(0))
                    out.write(bytes, from, minOf(step, bytes.size - from))
                }
            } } catch (_: IOException) {} }
        }
        inst.runOnMainSync {
            r = SpeechRecognizer.createSpeechRecognizer(ctx, listener)
            r.setRecognitionListener(object : RecognitionListener {
                fun words(b: Bundle?) = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                override fun onResults(b: Bundle?) {
                    text = words(b)
                    if (more) { more = false; text = ""; begin() } else done.countDown()
                }
                override fun onPartialResults(b: Bundle?) { partials++ }
                override fun onError(e: Int) { if (done.count > 0) error = e; done.countDown() } // the first answer counts
                override fun onReadyForSpeech(b: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(v: Float) = Unit
                override fun onBufferReceived(b: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onEvent(t: Int, b: Bundle?) = Unit
            })
            begin()
        }
        val ended = done.await(120, TimeUnit.SECONDS)
        val millis = SystemClock.elapsedRealtime() - start
        inst.runOnMainSync { r.destroy() }
        pipes.forEach { it.close() }
        assertTrue("an answer within two minutes", ended)
        SystemClock.sleep(300) // the recogniser takes one caller at a time
        return Heard(text, error, partials, millis)
    }

    /** How many of the wanted words were heard, in order (longest common part). */
    private fun share(wanted: String, heard: String): Double {
        fun words(s: String) = s.lowercase().split(Regex("[^\\p{L}\\p{M}\\p{N}]+")).filter { it.isNotEmpty() }
        val a = words(wanted)
        val b = words(heard)
        val best = Array(a.size + 1) { IntArray(b.size + 1) }
        for (i in a.indices) for (j in b.indices)
            best[i + 1][j + 1] = if (a[i] == b[j]) best[i][j] + 1 else maxOf(best[i][j + 1], best[i + 1][j])
        return best[a.size][b.size].toDouble() / a.size
    }

    private class Wav(val rate: Int, val samples: ShortArray) {
        fun seconds() = samples.size.toDouble() / rate
        fun level() = sqrt(samples.sumOf { (it / 32768.0) * (it / 32768.0) } / samples.size.coerceAtLeast(1))
        fun bytes() = ByteArray(samples.size * 2) { (samples[it / 2].toInt() shr (8 * (it % 2))).toByte() }
        fun at(to: Int) = Wav(to, ShortArray((samples.size.toLong() * to / rate).toInt()) { i ->
            val p = i.toDouble() * rate / to
            val k = p.toInt().coerceAtMost(samples.size - 2)
            (samples[k] + (samples[k + 1] - samples[k]) * (p - k)).toInt().toShort()
        })

        companion object {
            fun read(b: ByteArray): Wav {
                fun int(at: Int) = (0..3).sumOf { (b[at + it].toInt() and 0xff) shl (8 * it) }
                var at = 12
                var rate = 0
                while (true) {
                    val name = String(b, at, 4, Charsets.US_ASCII)
                    val size = int(at + 4)
                    if (name == "fmt ") rate = int(at + 12)
                    if (name == "data") {
                        val n = minOf(size, b.size - at - 8) / 2
                        return Wav(rate, ShortArray(n) { ((b[at + 9 + 2 * it].toInt() shl 8) or (b[at + 8 + 2 * it].toInt() and 0xff)).toShort() })
                    }
                    at += 8 + size + size % 2
                }
            }
        }
    }

    private companion object {
        const val APP = "org.navgurukul.aidabba"
        const val SENTENCE = "The children walked to the river and counted seven boats."
        const val HINDI = "बच्चे नदी के किनारे गए और बहुत देर तक पानी में खेलते रहे।"
        val TITLES = listOf("NavGurukul voice", "Listening: Hindi, Marathi, Urdu", "Listening: English, Spanish, Italian, Portuguese")
    }
}
