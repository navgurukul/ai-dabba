package org.navgurukul.aidabba

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContextParams
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.os.RemoteException
import android.os.SystemClock
import android.speech.RecognitionService
import android.speech.RecognitionSupport
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.system.Os
import android.system.OsConstants
import android.system.StructPollfd
import android.util.Log
import androidx.annotation.RequiresApi
import org.navgurukul.aidabba.core.Languages
import org.navgurukul.aidabba.core.Pack
import org.navgurukul.aidabba.core.Pcm
import org.navgurukul.aidabba.core.Resampler
import org.navgurukul.aidabba.core.SampleReader
import org.navgurukul.aidabba.engine.Held
import org.navgurukul.aidabba.engine.ListenEngine
import java.io.IOException
import java.util.Locale
import kotlin.math.log10

/**
 * Listening for every app on the phone: a standard Android speech recogniser. It writes down the sound the calling app
 * sends (EXTRA_AUDIO_SOURCE) or, without that, opens the microphone in the calling app's name.
 */
class ListenService : RecognitionService() {
    /** One recognition. Android gives us one at a time; a second caller gets "busy" from Android itself. */
    private inner class Job(val callback: Callback, val sound: Sound, val pack: Pack, val language: String, intent: Intent) : Thread("listen") {
        @Volatile var stop = false
        @Volatile var cancel = false
        private val partials = intent.getBooleanExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        // A caller's own recording is written down to its end; the microphone stops when the speaker does.
        private val stopAtPause = intent.getBooleanExtra(EXTRA_STOP_AT_PAUSE, sound is Microphone)

        override fun run() {
            try {
                sound.use { engine.use(pack) { it.listen(Languages.parts(language).first, ::listen) } }
            } catch (_: RemoteException) { // the calling app is gone
            } catch (e: Exception) {
                Log.e(TAG, "Could not listen", e)
                over()
                tell { callback.error(if (e is IOException) SpeechRecognizer.ERROR_AUDIO else SpeechRecognizer.ERROR_SERVER) }
            } finally {
                over()
            }
        }

        /** Lets the next caller in. Before the last answer goes out: many apps start again as soon as they have it. */
        private fun over() = synchronized(this@ListenService) { if (job === this) job = null }

        private fun listen(s: ListenEngine.Session) {
            callback.readyForSpeech(Bundle())
            val to16k = Resampler(sound.rate)
            val reader = SampleReader()
            val buf = ByteArray(sound.rate / 10 * 2) // a tenth of a second
            var left = sound.rate * 2L * MAX_SECONDS
            var before = ""
            val end = SystemClock.elapsedRealtime() + 2 * MAX_SECONDS * 1000L // for a caller that sends sound very slowly
            while (!stop && !cancel && left > 0 && SystemClock.elapsedRealtime() < end) {
                val n = sound.read(buf)
                if (n < 0) break
                if (n == 0) continue
                left -= n
                val x = reader.floats(buf, n)
                callback.rmsChanged(20 * log10(Pcm.level(x).coerceAtLeast(1e-4f)) + 60)
                s.push(to16k.push(x))
                val text = s.heard.text
                if (text != before) {
                    if (before.isEmpty()) callback.beginningOfSpeech()
                    if (partials) callback.partialResults(result(text))
                    before = text
                } else if (text.isEmpty() && stopAtPause && sound.rate * 2L * MAX_SECONDS - left > sound.rate * 2L * QUIET_SECONDS) break
                if (stopAtPause && s.heard.ended && text.isNotEmpty()) break
            }
            if (cancel) return
            sound.close() // the microphone goes off before the last words are worked out
            callback.endOfSpeech()
            s.push(to16k.finish())
            s.finish()
            if (cancel) return
            val text = s.heard.text
            over()
            if (text.isEmpty()) callback.error(SpeechRecognizer.ERROR_NO_MATCH) else callback.results(result(text))
        }

        private fun result(text: String) = Bundle().apply {
            putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION, arrayListOf(text))
        }
    }

    private var job: Job? = null

    override fun onStartListening(intent: Intent, callback: Callback) = try {
        start(intent, callback)
    } catch (e: RuntimeException) { // extras of the wrong kind must not end the process for the other apps
        Log.e(TAG, "A call that can't be read", e)
        tell { callback.error(SpeechRecognizer.ERROR_CLIENT) }
    }

    private fun start(intent: Intent, callback: Callback) {
        val wanted = intent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE)?.takeIf { it.isNotBlank() } ?: Locale.getDefault().toLanguageTag()
        val found = Models.get(this).find(Pack.LISTEN, wanted)?.takeIf { it.pack.published }
        @Suppress("DEPRECATION")
        val given: ParcelFileDescriptor? = intent.getParcelableExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE)
        fun refuse(error: Int) {
            given?.close()
            tell { callback.error(error) }
        }
        if (found == null) return refuse(SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED)
        if (!Models.get(this).installed(found.pack)) return refuse(SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE)
        synchronized(this) {
            if (job != null) return refuse(SpeechRecognizer.ERROR_RECOGNIZER_BUSY)
            val sound = try {
                if (given != null) recording(intent, given) else microphone(callback)
            } catch (e: Exception) {
                Log.e(TAG, "No sound", e)
                null
            } ?: return refuse(if (given == null && !mayRecord()) SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS else SpeechRecognizer.ERROR_AUDIO)
            job = Job(callback, sound, found.pack, found.language, intent).also { it.start() }
        }
    }

    override fun onStopListening(callback: Callback) { synchronized(this) { job?.stop = true } }

    override fun onCancel(callback: Callback) { synchronized(this) { job?.cancel = true; job = null } }

    override fun onDestroy() {
        synchronized(this) { job?.cancel = true }
        super.onDestroy()
    }

    /** Tells an app which languages are here and which can be downloaded. */
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    override fun onCheckRecognitionSupport(recognizerIntent: Intent, supportCallback: SupportCallback) {
        val models = Models.get(this)
        val (here, missing) = models.of(Pack.LISTEN).filter { it.published }.partition(models::installed)
        supportCallback.onSupportResult(RecognitionSupport.Builder()
            .setInstalledOnDeviceLanguages(here.flatMap { it.languages })
            .setSupportedOnDeviceLanguages(missing.flatMap { it.languages }).build())
    }

    private fun mayRecord() = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    /** Sound the calling app sends. Only 16-bit mono at 8 to 48 kHz is taken. */
    private fun recording(intent: Intent, pipe: ParcelFileDescriptor): Sound? {
        val rate = intent.getIntExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, 16_000)
        val encoding = intent.getIntExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
        val channels = intent.getIntExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1)
        if (rate !in Pcm.MIN_RATE..Pcm.MAX_RATE || encoding != AudioFormat.ENCODING_PCM_16BIT || channels != 1) return null
        return Pipe(pipe, rate)
    }

    @SuppressLint("MissingPermission") // asked for by the caller's check: see mayRecord
    private fun microphone(callback: Callback): Sound? {
        if (!mayRecord()) return null
        val format = AudioFormat.Builder().setSampleRate(16_000).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_IN_MONO).build()
        val builder = AudioRecord.Builder().setAudioSource(MediaRecorder.AudioSource.VOICE_RECOGNITION).setAudioFormat(format)
            .setBufferSizeInBytes(16_000 * 2)
        if (Build.VERSION.SDK_INT >= 31) {
            // Recorded for the calling app: Android shows and checks its name too.
            builder.setContext(createContext(ContextParams.Builder().setNextAttributionSource(callback.callingAttributionSource).build()))
        }
        val record = builder.build()
        if (record.state != AudioRecord.STATE_INITIALIZED) { record.release(); return null }
        try { record.startRecording() } catch (e: RuntimeException) { record.release(); throw e }
        return Microphone(record)
    }

    private interface Sound : AutoCloseable {
        val rate: Int
        /** How many bytes were read: 0 when there are none yet, -1 at the end. */
        fun read(buf: ByteArray): Int
        override fun close()
    }

    private class Pipe(private val pipe: ParcelFileDescriptor, override val rate: Int) : Sound {
        private var empty = 0

        /** An app that stops sending without closing its end counts as finished after a few seconds. */
        override fun read(buf: ByteArray): Int {
            val ready = StructPollfd().apply { fd = pipe.fileDescriptor; events = OsConstants.POLLIN.toShort() }
            if (Os.poll(arrayOf(ready), PIPE_LOOK_MS) == 0) return if (++empty * PIPE_LOOK_MS >= PIPE_WAIT_MS) -1 else 0
            empty = 0
            return Os.read(pipe.fileDescriptor, buf, 0, buf.size).let { if (it == 0) -1 else it }
        }
        override fun close() = pipe.close()
    }

    private class Microphone(private val record: AudioRecord) : Sound {
        private var open = true
        override val rate = 16_000
        override fun read(buf: ByteArray): Int = record.read(buf, 0, buf.size).also { if (it < 0) throw IOException("microphone: $it") }
        override fun close() {
            if (!open) return
            open = false
            try { record.stop() } finally { record.release() }
        }
    }

    private val engine: Held<ListenEngine> get() = Companion.engine ?: synchronized(Companion) {
        Companion.engine ?: Held({ ListenEngine(Models.get(this).files.dir(it)) }, ListenEngine::free).also { Companion.engine = it }
    }

    private inline fun tell(block: () -> Unit) { try { block() } catch (_: RemoteException) {} }

    companion object {
        private const val TAG = "ListenService"
        private const val MAX_SECONDS = 60
        private const val QUIET_SECONDS = 8
        private const val PIPE_WAIT_MS = 5_000
        private const val PIPE_LOOK_MS = 200
        /** True: stop at the first long pause, also in sound the caller sends. For apps that send live sound. */
        const val EXTRA_STOP_AT_PAUSE = "org.navgurukul.aidabba.extra.STOP_AT_PAUSE"
        @Volatile private var engine: Held<ListenEngine>? = null
    }
}
