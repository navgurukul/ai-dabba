package org.navgurukul.models

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import org.navgurukul.models.core.Csv
import org.navgurukul.models.ui.Home

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val items = Csv.records(assets.open("content/items.csv").bufferedReader().use { it.readText() })
        setContent { Home(items) }
    }
}
