package org.navgurukul.aidabba

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import org.navgurukul.aidabba.ui.App

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = Prefs(this)
        if (savedInstanceState == null) prefs.opened()
        setContent { App(prefs, Models.get(this), ModelStore.get(this)) }
    }

    override fun onResume() {
        super.onResume()
        ModelStore.get(this).refresh() // a download may have ended while the app was away
    }
}
