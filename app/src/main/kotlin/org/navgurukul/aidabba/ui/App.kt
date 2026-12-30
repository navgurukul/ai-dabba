package org.navgurukul.aidabba.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.aidabba.ModelStore
import org.navgurukul.aidabba.Models
import org.navgurukul.aidabba.Prefs
import org.navgurukul.aidabba.R

enum class Page { MODELS, READ, SPEAK, SETUP }

@Composable
fun App(prefs: Prefs, models: Models, store: ModelStore) {
    var lang by remember { mutableStateOf(prefs.lang) }
    var page by rememberSaveable { mutableStateOf(Page.MODELS) }
    val states by store.states.collectAsState()
    BackHandler(page != Page.MODELS) { page = Page.MODELS }
    Column(Modifier.fillMaxSize().background(Ella.bg).safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            T(stringResource(R.string.app_name), display(26.sp, Ella.purpleDark))
            QuietButton(if (lang == "hi") "English" else "हिंदी", { lang = if (lang == "hi") "en" else "hi"; prefs.lang = lang })
        }
        Box(Modifier.weight(1f)) {
            when (page) {
                Page.MODELS -> ModelsPage(lang, prefs, models, store, states) { page = if (it) Page.READ else Page.SPEAK }
                Page.READ -> ReadPage(lang, prefs, models, states) { page = Page.MODELS }
                Page.SPEAK -> SpeakPage(lang, prefs, models, states) { page = Page.MODELS }
                Page.SETUP -> SetupPage(lang)
            }
        }
        Row(Modifier.fillMaxWidth().background(Ella.white).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val tabs = listOf(Page.MODELS to tr(lang, "Models", "मॉडल"), Page.READ to tr(lang, "Listen", "सुनें"),
                Page.SPEAK to tr(lang, "Speak", "बोलें"), Page.SETUP to tr(lang, "Set up", "सेटिंग"))
            for ((p, name) in tabs) {
                Press({ page = p }, Modifier.weight(1f), color = if (p == page) Ella.lilac else Ella.white, shape = RoundedCornerShape(18.dp), border = null) {
                    T(name, sans(15.sp, if (p == page) Ella.purpleDark else Ella.muted, FontWeight.SemiBold, TextAlign.Center), Modifier.padding(vertical = 12.dp))
                }
            }
        }
    }
}

@Composable
internal fun Scroll(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp), content = content,
)

/** A white card with words and buttons under each other. */
@Composable
internal fun Card(color: Color = Ella.white, content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().background(color, RoundedCornerShape(24.dp)).padding(18.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp), content = content,
)

@Composable
internal fun Title(text: String) = T(text, display(24.sp).copy(textAlign = TextAlign.Start))

@Composable
internal fun Small(text: String) = T(text, sans(14.sp, Ella.muted))

/** A card at the bottom, over the app the person came from. A tap outside closes it. */
@Composable
internal fun Panel(onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) = Box(
    Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClose).safeDrawingPadding().padding(12.dp),
    contentAlignment = Alignment.BottomCenter,
) {
    Column(
        Modifier.fillMaxWidth().clickable(remember { MutableInteractionSource() }, indication = null) {}
            .background(Ella.bg, RoundedCornerShape(28.dp)).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), content = content,
    )
}
