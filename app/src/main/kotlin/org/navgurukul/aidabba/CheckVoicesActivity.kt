package org.navgurukul.aidabba

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import org.navgurukul.aidabba.core.Languages
import org.navgurukul.aidabba.core.Pack

/** Answers the phone's settings, without a screen: which voices are here, and a sentence to try one with. */
class CheckVoicesActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val models = Models.get(this)
        if (intent.action == TextToSpeech.Engine.ACTION_GET_SAMPLE_TEXT) {
            val lang = Languages.parts(intent.getStringExtra("language").orEmpty()).first
            val known = models.find(Pack.SPEAK, lang)?.let { models.installed(it.pack) } == true
            val text = if (lang == "hi") "नमस्ते! मैं आपके फ़ोन में बिना इंटरनेट के बोलती हूँ।" else "Hello! I speak on your phone, without internet."
            setResult(if (known) TextToSpeech.LANG_AVAILABLE else TextToSpeech.LANG_NOT_SUPPORTED,
                Intent().putExtra(TextToSpeech.Engine.EXTRA_SAMPLE_TEXT, text))
        } else {
            val (here, missing) = models.of(Pack.SPEAK).filter { it.published || models.installed(it) }.partition(models::installed)
            setResult(
                if (here.isEmpty()) TextToSpeech.Engine.CHECK_VOICE_DATA_FAIL else TextToSpeech.Engine.CHECK_VOICE_DATA_PASS,
                Intent().putStringArrayListExtra(TextToSpeech.Engine.EXTRA_AVAILABLE_VOICES, names(here))
                    .putStringArrayListExtra(TextToSpeech.Engine.EXTRA_UNAVAILABLE_VOICES, names(missing)),
            )
        }
        finish()
    }

    private fun names(packs: List<Pack>) = ArrayList(packs.flatMap { it.languages }.map { tag ->
        val (lang, country) = Languages.parts(tag)
        listOf(Languages.iso3(lang), Languages.iso3Country(country)).filter { it.isNotEmpty() }.joinToString("-")
    }.distinct())
}
