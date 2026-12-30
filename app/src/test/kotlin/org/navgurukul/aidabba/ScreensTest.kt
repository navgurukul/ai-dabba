package org.navgurukul.aidabba

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.navgurukul.aidabba.core.Pack
import org.navgurukul.aidabba.ui.ModelsPage
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The screens before any model is on the phone. No emulator. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w400dp-h2000dp")
class ScreensTest {
    @get:Rule val screen = createEmptyComposeRule()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Test fun nothingIsDownloadedUntilThePersonTaps() {
        ActivityScenario.launch(MainActivity::class.java).use {
            screen.onNodeWithText("NavGurukul voice").assertIsDisplayed()
            screen.onNodeWithText("Coming soon").assertIsDisplayed()
            assertEquals(0, shadowOf(ctx.getSystemService(DownloadManager::class.java)).requestCount)
            screen.onNodeWithText("Listen").performClick()
            screen.onNodeWithText("To hear text, download a voice first.").assertIsDisplayed()
            screen.onNodeWithText("Speak").performClick()
            screen.onNodeWithText("To write by speaking, download a listening model first.").assertIsDisplayed()
            screen.onNodeWithText("Set up").performClick()
            screen.onNodeWithText("Open the phone's settings").assertIsDisplayed()
            screen.onNodeWithText("हिंदी").performClick()
            screen.onNodeWithText("फ़ोन की सेटिंग खोलें").assertIsDisplayed()
        }
    }

    @Test fun otherAppsAreToldThatNoVoiceIsHere() {
        val check = Robolectric.buildActivity(CheckVoicesActivity::class.java, Intent(TextToSpeech.Engine.ACTION_CHECK_TTS_DATA)).create().get()
        assertEquals(TextToSpeech.Engine.CHECK_VOICE_DATA_FAIL, shadowOf(check).resultCode)
    }
}

/** The models page in each state a model can be in. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w400dp-h2000dp")
class ModelStatesTest {
    @get:Rule val screen = createComposeRule()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Test fun everyStateHasItsWords() {
        val models = Models.get(ctx)
        val pack = models.of(Pack.LISTEN).first()
        val states = mutableStateOf<Map<String, PackState>>(emptyMap())
        screen.setContent { ModelsPage("en", Prefs(ctx), models, ModelStore.get(ctx), states.value) {} }
        screen.mainClock.autoAdvance = false // the page looks again and again while something is on its way
        for ((state, words) in listOf(
            PackState.Downloading(41, false) to "Downloading: 41%",
            PackState.Downloading(41, true) to "Waiting for the internet",
            PackState.Unpacking to "Checking and unpacking…",
            PackState.Ready to "Try it",
            PackState.Soon to "Coming soon",
            PackState.Failed(PackState.Why.DOWNLOAD) to "The download did not finish.",
            PackState.Failed(PackState.Why.SPACE) to "There is not enough space on the phone.",
            PackState.Failed(PackState.Why.WRONG_FILE) to "The file came broken, so it was thrown away.",
        )) {
            screen.runOnUiThread { states.value = mapOf(pack.id to state) }
            screen.mainClock.advanceTimeBy(200)
            screen.onNodeWithText(words).assertIsDisplayed()
        }
    }
}
