package org.navgurukul.aidabba

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import org.navgurukul.aidabba.core.Pack
import org.navgurukul.aidabba.ui.Ella
import org.navgurukul.aidabba.ui.MainButton
import org.navgurukul.aidabba.ui.Panel
import org.navgurukul.aidabba.ui.QuietButton
import org.navgurukul.aidabba.ui.T
import org.navgurukul.aidabba.ui.Title
import org.navgurukul.aidabba.ui.errorWords
import org.navgurukul.aidabba.ui.languageName
import org.navgurukul.aidabba.ui.rememberWithMicrophone
import org.navgurukul.aidabba.ui.sans
import org.navgurukul.aidabba.ui.tr
import java.util.Locale

/** The speech screen another app opens with RECOGNIZE_SPEECH: the person speaks and the words go back to that app. */
class ListenActivity : ComponentActivity() {
    private var text by mutableStateOf("")
    private var error by mutableStateOf<Int?>(null)
    private var listening by mutableStateOf(false)
    private val hearing by lazy { Hearing(this, { if (it.isNotEmpty()) text = it }, ::ended) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val lang = Prefs(this).lang
        val wanted = intent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE)?.takeIf { it.isNotBlank() } ?: Locale.getDefault().toLanguageTag()
        val models = Models.get(this)
        val found = models.find(Pack.LISTEN, wanted)?.takeIf { models.installed(it.pack) }
        setContent {
            val withMicrophone = rememberWithMicrophone { error = SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS }
            val listen = { withMicrophone { text = ""; error = null; listening = true; hearing.start(wanted) } }
            var asked by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { if (found != null && !asked) { asked = true; listen() } }
            Panel(::finish) {
                if (found == null) {
                    Title(tr(lang, "${languageName(wanted, lang)} is not on this phone yet", "${languageName(wanted, lang)} अभी इस फ़ोन में नहीं है"))
                    QuietButton(tr(lang, "See the models", "मॉडल देखें"), { startActivity(Intent(this@ListenActivity, MainActivity::class.java)); finish() }, selected = true)
                } else {
                    Title(intent.getStringExtra(RecognizerIntent.EXTRA_PROMPT)?.take(200) ?: tr(lang, "Speak now", "अब बोलें"))
                    T(text.ifEmpty { languageName(wanted, lang) }, sans(20.sp))
                    error?.let { T(errorWords(lang, it), sans(16.sp, Ella.missText)) }
                    if (listening) MainButton(tr(lang, "Done", "हो गया"), { hearing.stop() }, Modifier.fillMaxWidth(), Ella.pink)
                    else MainButton(tr(lang, "Speak", "बोलें"), { listen() }, Modifier.fillMaxWidth())
                }
                QuietButton(tr(lang, "Close", "बंद करें"), ::finish)
            }
        }
    }

    private fun ended(e: Int?) {
        listening = false
        error = e
        if (e != null || text.isEmpty()) return
        Prefs(this).finished()
        setResult(Activity.RESULT_OK, Intent().putStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS, arrayListOf(text)))
        finish()
    }

    override fun onStop() {
        super.onStop()
        hearing.close() // never listen when the person can't see it
        listening = false
    }
}
