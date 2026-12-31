package org.navgurukul.aidabba.client

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.regex.Pattern

/** Pictures of the real app for its store page. Only when asked (tools/emulator_check.sh), after AnyAppTest. */
@RunWith(AndroidJUnit4::class)
class StorePictures {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val ctx: Context = inst.targetContext
    private val device = UiDevice.getInstance(inst)

    private fun tap(words: String) {
        val o = device.wait(Until.findObject(By.pkg(APP).text(words)), 15_000)
        assertTrue("\"$words\" is on the screen", o != null)
        o.click()
        device.waitForIdle()
    }

    private fun picture(name: String) {
        device.waitForIdle()
        Thread.sleep(1_500)
        assertTrue(device.takeScreenshot(File(File(ctx.getExternalFilesDir(null), "store").apply { mkdirs() }, "$name.png")))
    }

    private fun bothHere(): Boolean {
        repeat(240) {
            if (device.findObjects(By.pkg(APP).text("Remove")).size >= 2) return true
            Thread.sleep(1_000)
        }
        return false
    }

    private fun open(intent: Intent) = ctx.startActivity(intent.setPackage(APP).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    @Test fun takeThem() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("pictures") == "yes")
        open(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA))
        assertTrue(device.wait(Until.hasObject(By.pkg(APP).text("NavGurukul voice")), 30_000))
        // AnyAppTest removed the voice, which is the first card.
        device.wait(Until.findObject(By.pkg(APP).text(Pattern.compile("Download \\d+ MB"))), 5_000).click()
        // Two cards fit on the screen, and the second one's model is already here.
        val here = bothHere()
        if (!here) picture("0-no-voice")
        assertTrue("the voice is here", here)
        picture("1-models")

        tap("Listen")
        val field = device.wait(Until.findObject(By.pkg(APP).clazz("android.widget.EditText")), 10_000)
        field.text = "नमस्ते! आज हम नदी के किनारे घूमने जाएँगे।\n\nHello! Today we will go for a walk by the river."
        device.waitForIdle()
        picture("2-listen")

        tap("Speak")
        assertTrue(device.wait(Until.hasObject(By.pkg(APP).text("Your words will be here.")), 10_000))
        picture("3-speak")

        tap("Set up")
        picture("4-set-up")

        open(Intent(Intent.ACTION_PROCESS_TEXT).setType("text/plain").putExtra(Intent.EXTRA_PROCESS_TEXT, "The children walked to the river and counted seven boats."))
        assertTrue(device.wait(Until.hasObject(By.pkg(APP).text("Stop")), 30_000))
        picture("5-read-aloud")
        device.pressBack()

        tap("Models")
        tap("हिंदी")
        picture("6-hindi")
    }

    private companion object { const val APP = "org.navgurukul.aidabba" }
}
