package org.navgurukul.aidabba.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class SoundAndTextTest {
    @Test fun samplesSurviveTheTripThroughBytes() {
        val x = floatArrayOf(0f, 0.5f, -0.5f, 1f, -1f, 3f)
        assertArrayEquals(floatArrayOf(0f, 0.5f, -0.5f, 1f, -1f, 1f), Pcm.toFloats(Pcm.toBytes(x)), 0.001f)
    }

    @Test fun aSampleCutInTwoByThePipeIsJoined() {
        val bytes = Pcm.toBytes(FloatArray(50) { it / 100f })
        val r = SampleReader()
        var got = FloatArray(0)
        var at = 0
        for (n in listOf(1, 7, 2, 33, 57)) { got += r.floats(bytes.copyOfRange(at, at + n), n); at += n }
        assertArrayEquals(Pcm.toFloats(bytes), got, 0f)
    }

    private fun tone(rate: Int, hz: Double) = FloatArray(rate) { (0.5 * sin(2 * PI * hz * it / rate)).toFloat() }

    /** Sound arrives in pieces of odd sizes, as from a pipe. */
    private fun resampled(rate: Int, x: FloatArray): FloatArray {
        val r = Resampler(rate)
        var out = FloatArray(0)
        for (from in x.indices step 777) out += r.push(x.copyOfRange(from, minOf(from + 777, x.size)))
        return out + r.finish()
    }

    @Test fun everyRateBecomes16000WithTheSameTone() {
        for (rate in listOf(8_000, 11_025, 16_000, 22_050, 44_100, 48_000)) {
            val y = resampled(rate, tone(rate, 440.0))
            assertTrue("$rate gives ${y.size}", abs(y.size - 16_000) <= 2)
            val want = tone(16_000, 440.0)
            for (i in 200 until 15_800) assertEquals("$rate at $i", want[i], y[i], 0.02f)
        }
    }

    @Test fun soundsTooHighFor16000AreFilteredOut() {
        val y = resampled(48_000, tone(48_000, 11_000.0))
        assertTrue(Pcm.level(y.copyOfRange(200, 15_800)) < 0.01f)
    }

    @Test fun textIsCutAtSentenceEnds() {
        assertEquals(listOf("यह एक है।", "यह दो है।", "Is it 3.5?", "Yes."), Sentences.split("यह एक है।यह दो है। Is it 3.5? Yes."))
        assertEquals(listOf("one", "two"), Sentences.split("one\n\n two \n"))
        assertEquals(listOf("\"Go!\"", "he said."), Sentences.split("\"Go!\" he said."))
        assertEquals(emptyList<String>(), Sentences.split(" ... !\n🙂 "))
    }

    @Test fun aLongSentenceIsCutWithoutLosingWords() {
        val long = (1..200).joinToString(" ") { if (it % 9 == 0) "word$it," else "word$it" }
        val parts = Sentences.split(long)
        assertTrue(parts.all { it.length <= 240 })
        assertEquals(long, parts.joinToString(" "))
        assertEquals("x".repeat(1000), Sentences.split("x".repeat(1000)).joinToString(""))
    }

    @Test fun whatAVoiceCannotReadBecomesWords() {
        assertEquals("twenty-five rupees and two percent.", SpeechText.forVoice("₹25 & 2%"))
        assertEquals("यह (एक) है.".replace("(", "").replace(")", ""), SpeechText.forVoice("यह (एक) है।"))
        assertEquals("Fill in the blank please.", SpeechText.forVoice("Fill in the ____ please 🙂"))
    }

    @Test fun tokenFilesTheEngineWouldDieOnAreRefused() {
        val ok = "_ 0\n^ 1\n$ 2\n  3\na 14\n"
        assertTrue(VoiceTokens.valid(ok))
        assertFalse("Windows line ends", VoiceTokens.valid(ok.replace("\n", "\r\n")))
        assertFalse("two letters", VoiceTokens.valid(ok + "ab 5\n"))
        assertFalse("twice", VoiceTokens.valid(ok + "a 15\n"))
        assertFalse("no number", VoiceTokens.valid(ok + "b\n"))
        assertFalse("missing", VoiceTokens.valid("a 1\n"))
    }
}
