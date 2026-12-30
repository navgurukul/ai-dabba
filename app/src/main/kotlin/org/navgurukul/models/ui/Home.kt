package org.navgurukul.models.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.models.Card
import org.navgurukul.models.R
import org.navgurukul.models.ShareCard

/** A sample screen: content from CSV, the language switch and the share card. Replace it with the app's own. */
@Composable
fun Home(items: List<Map<String, String>>) {
    var lang by rememberSaveable { mutableStateOf("hi") }
    val ctx = LocalContext.current
    val name = stringResource(R.string.app_name)
    val lines = items.map { it[lang].orEmpty() }
    Column(
        Modifier.fillMaxSize().background(Ella.bg).safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        T(name, display(34.sp, Ella.purpleDark))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuietButton("हिंदी", { lang = "hi" }, selected = lang == "hi")
            QuietButton("English", { lang = "en" }, selected = lang == "en")
        }
        lines.forEach { line ->
            Press({}, Modifier.fillMaxWidth(), enabled = false) { T(line, display(24.sp), Modifier.padding(16.dp)) }
        }
        MainButton(tr(lang, "Share", "शेयर करें"), {
            ShareCard.share(ctx, Card(tr(lang, "Table of 2", "2 का पहाड़ा"), lines, name), tr(lang, "Learn with me", "मेरे साथ सीखो"))
        })
    }
}
