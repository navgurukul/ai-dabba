package org.navgurukul.aidabba

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.aidabba.core.Pack
import org.navgurukul.aidabba.ui.Ella
import org.navgurukul.aidabba.ui.MainButton
import org.navgurukul.aidabba.ui.Panel
import org.navgurukul.aidabba.ui.QuietButton
import org.navgurukul.aidabba.ui.T
import org.navgurukul.aidabba.ui.Title
import org.navgurukul.aidabba.ui.sans
import org.navgurukul.aidabba.ui.tr

/** "Read aloud" in the menu for selected text, in any app. */
class ReadAloudActivity : ComponentActivity() {
    private var speaking by mutableStateOf(false)
    private var reader: Reader? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty().take(20_000)
        val lang = Prefs(this).lang
        val models = Models.get(this)
        val voice = models.find(Pack.SPEAK, Reader.languageOf(text))?.takeIf { models.installed(it.pack) }
        if (voice != null && text.isNotBlank()) reader = Reader(this) { speaking = it }.also { it.say(text) }
        setContent {
            Panel(::finish) {
                val r = reader
                if (r == null) {
                    Title(tr(lang, "Download a voice first", "पहले एक आवाज़ डाउनलोड करें"))
                    QuietButton(tr(lang, "See the models", "मॉडल देखें"), { startActivity(Intent(this@ReadAloudActivity, MainActivity::class.java)); finish() }, selected = true)
                } else {
                    T(text, sans(18.sp), Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState()))
                    if (speaking) MainButton(tr(lang, "Stop", "रोकें"), { r.stop() }, Modifier.fillMaxWidth(), Ella.pink)
                    else MainButton(tr(lang, "Listen again", "फिर सुनें"), { r.say(text) }, Modifier.fillMaxWidth())
                }
                QuietButton(tr(lang, "Close", "बंद करें"), ::finish)
            }
        }
    }

    override fun onDestroy() {
        reader?.close()
        super.onDestroy()
    }
}
