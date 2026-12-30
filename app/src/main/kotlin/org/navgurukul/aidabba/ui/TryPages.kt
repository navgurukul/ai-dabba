package org.navgurukul.aidabba.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleStartEffect
import org.navgurukul.aidabba.Hearing
import org.navgurukul.aidabba.Links
import org.navgurukul.aidabba.Models
import org.navgurukul.aidabba.PackState
import org.navgurukul.aidabba.Prefs
import org.navgurukul.aidabba.Reader
import org.navgurukul.aidabba.core.Pack

@Composable
private fun NeedsModel(lang: String, words: String, onModels: () -> Unit) = Card(Ella.sunWash) {
    T(words, sans(17.sp))
    QuietButton(tr(lang, "See the models", "मॉडल देखें"), onModels, selected = true)
}

private fun ready(models: Models, states: Map<String, PackState>, kind: String) = models.of(kind).filter { states[it.id] == PackState.Ready }

/** Type or paste, and hear it. */
@Composable
fun ReadPage(lang: String, prefs: Prefs, models: Models, states: Map<String, PackState>, onModels: () -> Unit) {
    val ctx = LocalContext.current
    var text by rememberSaveable { mutableStateOf("") }
    var speaking by remember { mutableStateOf(false) }
    if (ready(models, states, Pack.SPEAK).isEmpty()) return Scroll {
        NeedsModel(lang, tr(lang, "To hear text, download a voice first.", "सुनने के लिए पहले एक आवाज़ डाउनलोड करें।"), onModels)
    }
    val reader = remember { Reader(ctx) { speaking = it } }
    DisposableEffect(reader) { onDispose { reader.close() } }
    Scroll {
        Title(tr(lang, "Type or paste text, and hear it", "लिखें या पेस्ट करें, और सुनें"))
        val label = tr(lang, "Your text", "आपका लिखा")
        BasicTextField(text, { text = it.take(20_000) }, Modifier.fillMaxWidth().heightIn(min = 160.dp).background(Ella.white, RoundedCornerShape(20.dp))
            .border(1.dp, Ella.edge, RoundedCornerShape(20.dp)).padding(16.dp).semantics { contentDescription = label }, textStyle = sans(18.sp))
        if (speaking) MainButton(tr(lang, "Stop", "रोकें"), { reader.stop() }, Modifier.fillMaxWidth(), Ella.pink)
        else MainButton(tr(lang, "Listen", "सुनें"), { if (text.isNotBlank()) { reader.say(text); prefs.finished() } }, Modifier.fillMaxWidth())
        Small(tr(lang, "In other apps: select some text and choose “Read aloud”.", "दूसरे ऐप में: कुछ लिखा हुआ चुनें और “पढ़कर सुनाओ” दबाएँ।"))
    }
}

/** What went wrong, in words a person can act on. */
internal fun errorWords(lang: String, error: Int) = when (error) {
    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> tr(lang, "No words were heard. Please speak a little louder.", "कोई शब्द सुनाई नहीं दिया। थोड़ा ज़ोर से बोलें।")
    SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE, SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED -> tr(lang, "This language is not on the phone yet.", "यह भाषा अभी फ़ोन में नहीं है।")
    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> tr(lang, "Please allow the microphone.", "माइक की अनुमति दें।")
    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> tr(lang, "Another app is listening. Try again in a moment.", "कोई और ऐप सुन रहा है। थोड़ी देर में फिर कोशिश करें।")
    else -> tr(lang, "Listening did not work. Please try again.", "सुनना नहीं हो पाया। फिर कोशिश करें।")
}

internal fun mayRecord(ctx: Context) = ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

/** Runs its argument once the microphone is allowed; [onRefused] when it isn't. */
@Composable
internal fun rememberWithMicrophone(onRefused: () -> Unit): (() -> Unit) -> Unit {
    val ctx = LocalContext.current
    var then by remember { mutableStateOf<(() -> Unit)?>(null) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { yes -> if (yes) then?.invoke() else onRefused() }
    return { action ->
        if (mayRecord(ctx)) action()
        else { then = action; ask.launch(Manifest.permission.RECORD_AUDIO) }
    }
}

/** Speak, read what was written, copy it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpeakPage(lang: String, prefs: Prefs, models: Models, states: Map<String, PackState>, onModels: () -> Unit) {
    val ctx = LocalContext.current
    val languages = ready(models, states, Pack.LISTEN).flatMap { it.languages }
    if (languages.isEmpty()) return Scroll {
        NeedsModel(lang, tr(lang, "To write by speaking, download a listening model first.", "बोलकर लिखने के लिए पहले सुनने वाला मॉडल डाउनलोड करें।"), onModels)
    }
    var spoken by rememberSaveable { mutableStateOf(if (lang in languages) lang else languages.first()) }
    var text by rememberSaveable { mutableStateOf("") }
    var listening by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Int?>(null) }
    val hearing = remember {
        Hearing(ctx, { if (it.isNotEmpty()) text = it }) { e -> listening = false; error = e; if (e == null) prefs.finished() }
    }
    LifecycleStartEffect(hearing) { onStopOrDispose { hearing.close(); listening = false } } // never when nobody sees it
    val withMicrophone = rememberWithMicrophone { error = SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS }
    Scroll {
        Title(tr(lang, "Speak, and it is written down", "बोलें, और यह लिखता जाएगा"))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (l in languages) QuietButton(languageName(l, lang), { if (!listening) spoken = l }, selected = l == spoken)
        }
        Card { T(text.ifEmpty { if (listening) tr(lang, "Listening…", "सुन रहे हैं…") else tr(lang, "Your words will be here.", "आपके शब्द यहाँ आएँगे।") }, sans(20.sp)) }
        error?.let { T(errorWords(lang, it), sans(16.sp, Ella.missText)) }
        if (listening) MainButton(tr(lang, "Done", "हो गया"), { hearing.stop() }, Modifier.fillMaxWidth(), Ella.pink)
        else MainButton(tr(lang, "Speak", "बोलें"), { withMicrophone { text = ""; error = null; listening = true; hearing.start(spoken) } }, Modifier.fillMaxWidth())
        if (text.isNotEmpty() && !listening) QuietButton(tr(lang, "Copy", "कॉपी करें"), {
            (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("text", text))
        })
    }
}

/** How to make the whole phone use these voices. */
@Composable
fun SetupPage(lang: String) {
    val ctx = LocalContext.current
    val ours = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.TTS_DEFAULT_SYNTH) == ctx.packageName
    Scroll {
        Card(if (ours) Ella.doneWash else Ella.white) {
            Title(tr(lang, "The phone's voice", "फ़ोन की आवाज़"))
            T(if (ours) tr(lang, "This app is the phone's voice now. Apps that read aloud use it.", "अब यही ऐप फ़ोन की आवाज़ है। पढ़कर सुनाने वाले ऐप इसी से बोलते हैं।")
            else tr(lang, "Now another app is the phone's voice. To change it: open the settings, tap “Preferred engine” and choose AI Dabba.",
                "अभी फ़ोन की आवाज़ कोई और ऐप है। बदलने के लिए: सेटिंग खोलें, “पसंदीदा इंजन” दबाएँ और “एआई डब्बा” (AI Dabba) चुनें।"), sans(16.sp))
            QuietButton(tr(lang, "Open the phone's settings", "फ़ोन की सेटिंग खोलें"), { Links.voiceSettings(ctx) }, selected = !ours)
        }
        Card {
            Title(tr(lang, "Writing by speaking", "बोलकर लिखना"))
            T(tr(lang, "Nothing to set up. When an app asks which app should listen, choose AI Dabba. Some apps always use their own.",
                "कुछ सेट नहीं करना है। जब कोई ऐप पूछे कि कौन सुने, तो एआई डब्बा चुनें। कुछ ऐप हमेशा अपना ही इस्तेमाल करते हैं।"), sans(16.sp))
        }
    }
}
