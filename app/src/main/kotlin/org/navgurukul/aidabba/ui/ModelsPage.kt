package org.navgurukul.aidabba.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleStartEffect
import kotlinx.coroutines.delay
import org.navgurukul.aidabba.Links
import org.navgurukul.aidabba.ModelStore
import org.navgurukul.aidabba.Models
import org.navgurukul.aidabba.PackState
import org.navgurukul.aidabba.Prefs
import org.navgurukul.aidabba.core.Languages
import org.navgurukul.aidabba.core.Pack
import java.util.Locale

@Composable
fun ModelsPage(lang: String, prefs: Prefs, models: Models, store: ModelStore, states: Map<String, PackState>, onTry: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    val busy = states.values.any { it is PackState.Downloading || it == PackState.Unpacking }
    LaunchedEffect(busy) { while (busy) { delay(700); store.refresh() } }
    Scroll {
        T(tr(lang, "Download a model once. Then every app on this phone can speak and listen with it, without internet.",
            "मॉडल एक बार डाउनलोड करें। फिर इस फ़ोन का हर ऐप बिना इंटरनेट के उससे बोल और सुन सकता है।"), sans(16.sp))
        if (models.of(Pack.LISTEN).any { states[it.id] == PackState.Ready }) MicrophoneCard(lang)
        RatingCard(lang, prefs)
        for (pack in models.packs) PackCard(lang, pack, states[pack.id] ?: PackState.Absent, store) { onTry(pack.kind == Pack.SPEAK) }
        Card {
            Small(tr(lang, "Your voice and your text stay on this phone. The internet is used only to download a model.",
                "आपकी आवाज़ और आपका लिखा इसी फ़ोन में रहता है। इंटरनेट सिर्फ़ मॉडल डाउनलोड करने के लिए है।"))
            QuietButton(tr(lang, "Share this app", "यह ऐप शेयर करें"), {
                Links.share(ctx, tr(lang, "This free app lets a phone speak and listen without internet:", "यह मुफ़्त ऐप फ़ोन को बिना इंटरनेट के बोलना और सुनना सिखाता है:"),
                    tr(lang, "Share", "शेयर करें"))
            })
            QuietButton(tr(lang, "Source code and licences", "सोर्स कोड और लाइसेंस"), { Links.page(ctx, Links.SOURCE) })
            QuietButton(tr(lang, "Report a problem", "समस्या बताएँ"), { Links.problem(ctx, "AI Dabba") })
        }
    }
}

internal fun languageName(tag: String, lang: String): String =
    Locale(Languages.parts(tag).first).getDisplayLanguage(Locale(lang)).replaceFirstChar { it.uppercase() }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PackCard(lang: String, pack: Pack, state: PackState, store: ModelStore, onTry: () -> Unit) {
    val ctx = LocalContext.current
    var sure by remember(state) { mutableStateOf(false) }
    Card {
        Title(pack.name.getValue(lang))
        T(pack.about.getValue(lang), sans(16.sp))
        Small("${pack.megabytes} MB  ·  " + tr(lang, "by ${pack.maker}", "बनाने वाले: ${pack.maker}"))
        T(tr(lang, "Licence: ${pack.licence}", "लाइसेंस: ${pack.licence}"), sans(14.sp, Ella.purpleDark),
            Modifier.clickable { Links.page(ctx, pack.licenceUrl) }.padding(vertical = 6.dp))
        if (pack.nonCommercial) Small(tr(lang, "Free for everyone to use, but apps and people may not make money with this voice.",
            "सबके लिए मुफ़्त, पर कोई ऐप या व्यक्ति इस आवाज़ से पैसे नहीं कमा सकता।"))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (state) {
                PackState.Soon -> T(tr(lang, "Coming soon", "जल्द आ रहा है"), sans(16.sp, Ella.muted))
                PackState.Absent -> QuietButton(tr(lang, "Download ${pack.megabytes} MB", "डाउनलोड करें (${pack.megabytes} MB)"), { store.download(pack) }, selected = true)
                is PackState.Downloading -> {
                    T(if (state.waiting) tr(lang, "Waiting for the internet", "इंटरनेट का इंतज़ार") else tr(lang, "Downloading: ${state.percent}%", "डाउनलोड हो रहा है: ${state.percent}%"),
                        sans(16.sp), Modifier.padding(vertical = 12.dp))
                    QuietButton(tr(lang, "Cancel", "रद्द करें"), { store.cancel(pack) })
                }
                PackState.Unpacking -> T(tr(lang, "Checking and unpacking…", "जाँच कर खोल रहे हैं…"), sans(16.sp))
                PackState.Ready -> {
                    QuietButton(tr(lang, "Try it", "आज़माएँ"), onTry, selected = true)
                    QuietButton(if (sure) tr(lang, "Tap again to remove", "हटाने के लिए फिर दबाएँ") else tr(lang, "Remove", "हटाएँ"),
                        { if (sure) store.remove(pack) else sure = true })
                }
                is PackState.Failed -> {
                    T(when (state.why) {
                        PackState.Why.DOWNLOAD -> tr(lang, "The download did not finish.", "डाउनलोड पूरा नहीं हुआ।")
                        PackState.Why.SPACE -> tr(lang, "There is not enough space on the phone.", "फ़ोन में जगह कम है।")
                        PackState.Why.WRONG_FILE -> tr(lang, "The file came broken, so it was thrown away.", "फ़ाइल ख़राब मिली, इसलिए हटा दी गई।")
                    }, sans(16.sp, Ella.missText))
                    QuietButton(tr(lang, "Try again", "फिर कोशिश करें"), { store.download(pack) }, selected = true)
                }
            }
        }
    }
}

/** Android lets this app listen for other apps only after the person has allowed it the microphone. */
@Composable
private fun MicrophoneCard(lang: String) {
    val ctx = LocalContext.current
    var allowed by remember { mutableStateOf(mayRecord(ctx)) }
    LifecycleStartEffect(Unit) { allowed = mayRecord(ctx); onStopOrDispose {} } // also when it was allowed in the settings
    val ask = rememberWithMicrophone { Links.ownSettings(ctx) }
    if (allowed) return
    Card(Ella.sunWash) {
        T(tr(lang, "One more step: allow the microphone. Without it, Android does not let other apps listen through this app.",
            "एक कदम और: माइक की अनुमति दें। इसके बिना Android दूसरे ऐप को इस ऐप से सुनने नहीं देता।"), sans(17.sp))
        QuietButton(tr(lang, "Allow the microphone", "माइक की अनुमति दें"), { ask { allowed = true } }, selected = true)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RatingCard(lang: String, prefs: Prefs) {
    val ctx = LocalContext.current
    var show by remember { mutableStateOf(prefs.rating.show) }
    if (!show) return
    Card(Ella.sunWash) {
        T(tr(lang, "Is this app useful to you?", "क्या यह ऐप आपके काम आ रहा है?"), sans(17.sp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuietButton(tr(lang, "Rate it on Play", "Play पर रेट करें"), { prefs.rated(); show = false; Links.rate(ctx) }, selected = true)
            QuietButton(tr(lang, "Not now", "अभी नहीं"), { prefs.closedRating(); show = false })
        }
    }
}
