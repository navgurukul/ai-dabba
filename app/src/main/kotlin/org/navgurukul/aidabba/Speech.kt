package org.navgurukul.aidabba

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.io.IOException
import java.util.Locale
import kotlin.concurrent.thread

// The app's own screens use its voices and listeners the way any other app does.

/** Reads text aloud with this app's voice. [onChange] gets true when it starts and false when it ends. */
class Reader(ctx: Context, private val onChange: (Boolean) -> Unit) {
    private var waiting: String? = null
    private var ready = false
    @Volatile private var turn = 0 // what was stopped for a newer text must not look like its end
    private val tts: TextToSpeech = TextToSpeech(ctx, ::started, ctx.packageName)

    private fun started(status: Int) {
        if (status != TextToSpeech.SUCCESS) return onChange(false)
        ready = true
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) = Unit
            override fun onDone(id: String?) { if (id == "$turn last") onChange(false) }
            @Deprecated("Deprecated in Java") override fun onError(id: String?) = ended(id)
            override fun onStop(id: String?, interrupted: Boolean) = ended(id)
            private fun ended(id: String?) { if (id?.startsWith("$turn ") == true) onChange(false) }
        })
        waiting?.let(::say)
        waiting = null
    }

    fun say(text: String) {
        turn++
        onChange(true)
        if (!ready) { waiting = text; return }
        tts.language = Locale.forLanguageTag(languageOf(text))
        tts.stop()
        val pieces = text.chunked(TextToSpeech.getMaxSpeechInputLength())
        pieces.forEachIndexed { i, piece ->
            val sent = tts.speak(piece, TextToSpeech.QUEUE_ADD, null, if (i == pieces.lastIndex) "$turn last" else "$turn more")
            if (sent != TextToSpeech.SUCCESS) return onChange(false)
        }
    }

    fun stop() { waiting = null; tts.stop(); onChange(false) }
    fun close() { tts.stop(); tts.shutdown() }

    companion object {
        fun languageOf(text: String) = if (text.any { it in '\u0900'..'\u097F' }) "hi-IN" else "en-IN"
    }
}

/**
 * Writes down speech. This app's own screen records and sends the sound to [ListenService]: the microphone is surely
 * allowed for an app the person is looking at, but not always for a service.
 */
class Hearing(private val ctx: Context, private val onText: (String) -> Unit, private val onEnd: (Int?) -> Unit) : RecognitionListener {
    private var recognizer: SpeechRecognizer? = null
    private var ear: ParcelFileDescriptor? = null
    @Volatile private var recording = false

    /** Ask for RECORD_AUDIO first. */
    fun start(language: String) {
        close()
        val (read, write) = ParcelFileDescriptor.createPipe()
        ear = read
        recognizer = SpeechRecognizer.createSpeechRecognizer(ctx, ComponentName(ctx, ListenService::class.java)).also {
            it.setRecognitionListener(this)
            it.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, read)
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, RATE)
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1)
                .putExtra(ListenService.EXTRA_STOP_AT_PAUSE, true))
        }
        recording = true
        record(write)
    }

    @SuppressLint("MissingPermission")
    private fun record(to: ParcelFileDescriptor) = thread(name = "record") {
        ParcelFileDescriptor.AutoCloseOutputStream(to).use { out ->
            val size = maxOf(AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT), RATE)
            val mic = AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, size)
            try {
                if (mic.state != AudioRecord.STATE_INITIALIZED) return@use // the recogniser sees the end and says so
                mic.startRecording()
                val buf = ByteArray(RATE / 10 * 2)
                while (recording) {
                    val n = mic.read(buf, 0, buf.size)
                    if (n <= 0) break
                    out.write(buf, 0, n)
                }
            } catch (_: IOException) { // the recogniser has heard enough and closed its end
            } finally {
                mic.release()
            }
        }
    }

    /** The person is done: the words come right after. */
    fun stop() { recording = false }

    fun close() {
        recording = false
        ear?.close()
        ear = null
        recognizer?.destroy()
        recognizer = null
    }

    private fun words(b: Bundle?) = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()

    override fun onReadyForSpeech(params: Bundle?) { ear?.close(); ear = null } // the service has its own copy by now
    override fun onPartialResults(partialResults: Bundle?) = onText(words(partialResults))
    override fun onEndOfSpeech() { recording = false }
    override fun onResults(results: Bundle?) { onText(words(results)); recording = false; onEnd(null) }
    override fun onError(error: Int) { recording = false; ear?.close(); ear = null; onEnd(error) }
    override fun onBeginningOfSpeech() = Unit
    override fun onRmsChanged(rmsdB: Float) = Unit
    override fun onBufferReceived(buffer: ByteArray?) = Unit
    override fun onEvent(eventType: Int, params: Bundle?) = Unit

    private companion object { const val RATE = 16_000 }
}
