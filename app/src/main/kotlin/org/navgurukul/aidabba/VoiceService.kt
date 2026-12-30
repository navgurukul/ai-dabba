package org.navgurukul.aidabba

import android.media.AudioFormat
import android.speech.tts.SynthesisCallback
import android.speech.tts.SynthesisRequest
import android.speech.tts.TextToSpeech
import android.speech.tts.TextToSpeechService
import android.speech.tts.Voice
import android.util.Log
import org.navgurukul.aidabba.core.Languages
import org.navgurukul.aidabba.core.Match
import org.navgurukul.aidabba.core.Pack
import org.navgurukul.aidabba.core.Pcm
import org.navgurukul.aidabba.core.Sentences
import org.navgurukul.aidabba.core.SpeechText
import org.navgurukul.aidabba.engine.Held
import org.navgurukul.aidabba.engine.PiperEngine
import java.util.Locale

/** Speaking for every app on the phone: a standard Android text-to-speech engine. */
class VoiceService : TextToSpeechService() {
    private lateinit var models: Models
    @Volatile private var stopped = false
    private var language = "hi-IN"

    override fun onCreate() {
        models = Models.get(this) // before super: it already asks for a language
        super.onCreate()
    }

    private fun tag(lang: String?, country: String?) = listOfNotNull(lang, country).filter { it.isNotEmpty() }.joinToString("-")

    override fun onIsLanguageAvailable(lang: String?, country: String?, variant: String?): Int {
        val found = models.find(Pack.SPEAK, tag(lang, country)) ?: return TextToSpeech.LANG_NOT_SUPPORTED
        return when {
            !models.installed(found.pack) -> if (found.pack.published) TextToSpeech.LANG_MISSING_DATA else TextToSpeech.LANG_NOT_SUPPORTED
            found.match == Match.COUNTRY -> TextToSpeech.LANG_COUNTRY_AVAILABLE
            else -> TextToSpeech.LANG_AVAILABLE
        }
    }

    override fun onLoadLanguage(lang: String?, country: String?, variant: String?): Int {
        val result = onIsLanguageAvailable(lang, country, variant)
        if (result >= TextToSpeech.LANG_AVAILABLE) models.find(Pack.SPEAK, tag(lang, country))?.let { language = it.language; engine.warm(it.pack) }
        return result
    }

    override fun onGetLanguage(): Array<String> {
        val (lang, country) = Languages.parts(language)
        return arrayOf(Languages.iso3(lang), Languages.iso3Country(country), "")
    }

    // One voice for each language of a model: "navgurukul-hi-en:hi-IN".
    private fun voiceName(pack: Pack, language: String) = "${pack.id}:$language"

    private fun byName(name: String?): Pair<Pack, String>? = models.of(Pack.SPEAK).firstNotNullOfOrNull { p ->
        p.languages.firstOrNull { voiceName(p, it) == name }?.let { p to it }
    }

    override fun onGetVoices(): List<Voice> = models.of(Pack.SPEAK).filter { it.published || models.installed(it) }.flatMap { p ->
        val features = if (models.installed(p)) emptySet() else setOf(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
        p.languages.map { Voice(voiceName(p, it), Locale.forLanguageTag(it), Voice.QUALITY_HIGH, Voice.LATENCY_NORMAL, false, features) }
    }

    override fun onIsValidVoiceName(name: String?): Int =
        if (byName(name)?.let { models.installed(it.first) } == true) TextToSpeech.SUCCESS else TextToSpeech.ERROR

    override fun onLoadVoice(name: String?): Int {
        if (onIsValidVoiceName(name) != TextToSpeech.SUCCESS) return TextToSpeech.ERROR
        byName(name)?.let { language = it.second; engine.warm(it.first) }
        return TextToSpeech.SUCCESS
    }

    override fun onGetDefaultVoiceNameFor(lang: String?, country: String?, variant: String?): String? =
        models.find(Pack.SPEAK, tag(lang, country))?.takeIf { models.installed(it.pack) }?.let { voiceName(it.pack, it.language) }

    override fun onStop() { stopped = true }

    override fun onSynthesizeText(request: SynthesisRequest, callback: SynthesisCallback) {
        stopped = false
        val pack = byName(request.voiceName)?.first?.takeIf(models::installed)
            ?: models.find(Pack.SPEAK, tag(request.language, request.country))?.pack
        if (pack == null || !models.installed(pack)) return callback.error(TextToSpeech.ERROR_NOT_INSTALLED_YET)
        // Android already refuses longer text; a caller that finds a way round that is cut here.
        val text = request.charSequenceText?.toString().orEmpty().take(TextToSpeech.getMaxSpeechInputLength())
        val speed = (request.speechRate / 100f).coerceIn(0.4f, 3f)
        try {
            engine.use(pack) { e ->
                if (callback.start(e.sampleRate, AudioFormat.ENCODING_PCM_16BIT, 1) != TextToSpeech.SUCCESS) return@use
                for (sentence in Sentences.split(text)) {
                    if (stopped || !play(e.say(SpeechText.forVoice(sentence), speed), callback)) return@use
                }
                callback.done()
            }
        } catch (e: Exception) { // a model that can't be opened must not end the process for the other apps
            Log.e("VoiceService", "Could not speak", e)
            callback.error(TextToSpeech.ERROR_SYNTHESIS)
        }
    }

    private fun play(samples: FloatArray, callback: SynthesisCallback): Boolean {
        val bytes = Pcm.toBytes(samples)
        val step = callback.maxBufferSize and 1.inv()
        for (from in bytes.indices step step) {
            if (stopped || callback.audioAvailable(bytes, from, minOf(step, bytes.size - from)) != TextToSpeech.SUCCESS) return false
        }
        return true
    }

    private val engine: Held<PiperEngine> get() = Companion.engine ?: synchronized(Companion) {
        Companion.engine ?: Held({ PiperEngine(models.files.dir(it)) }, PiperEngine::free).also { Companion.engine = it }
    }

    // Kept over service restarts: the engine is let go after a minute, not when one app disconnects.
    private companion object { @Volatile var engine: Held<PiperEngine>? = null }
}
