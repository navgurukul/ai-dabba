package org.navgurukul.aidabba.core

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Sound as other apps send and want it: 16-bit little-endian, mono. The engines use floats from -1 to 1. */
object Pcm {
    const val MIN_RATE = 8_000
    const val MAX_RATE = 48_000

    fun toBytes(samples: FloatArray): ByteArray {
        val out = ByteArray(samples.size * 2)
        for (i in samples.indices) {
            val v = (samples[i].coerceIn(-1f, 1f) * 32767f).toInt()
            out[2 * i] = v.toByte()
            out[2 * i + 1] = (v shr 8).toByte()
        }
        return out
    }

    /** The first [n] bytes; an odd last byte is left out. */
    fun toFloats(bytes: ByteArray, n: Int = bytes.size): FloatArray = FloatArray(n / 2) {
        ((bytes[2 * it + 1].toInt() shl 8) or (bytes[2 * it].toInt() and 0xff)) / 32768f
    }

    /** Loudness from 0 to 1. */
    fun level(x: FloatArray): Float {
        if (x.isEmpty()) return 0f
        var sum = 0.0
        for (v in x) sum += v * v
        return sqrt(sum / x.size).toFloat()
    }
}

/** Joins the odd byte a pipe may cut a sample at, so a reader can pass on whatever it got. */
class SampleReader {
    private var odd: Byte? = null

    fun floats(bytes: ByteArray, n: Int): FloatArray {
        val o = odd
        val all = if (o != null) byteArrayOf(o) + bytes.copyOf(n) else bytes.copyOf(n)
        odd = if (all.size % 2 == 1) all.last() else null
        return Pcm.toFloats(all)
    }
}

/** Changes the sample rate as sound arrives, with a windowed-sinc filter so high sounds don't fold into speech. */
class Resampler(private val from: Int, private val to: Int = 16_000) {
    private val cut = min(1.0, to.toDouble() / from) * 0.95
    private val half = ceil(12 / cut).toInt()
    private val table = if (from == to) FloatArray(0) else table()
    private var kept = FloatArray(half) // silence before the first sample
    private var keptFrom = -half.toLong() // the place in the input of kept[0]
    private var made = 0L

    fun push(x: FloatArray): FloatArray {
        if (from == to) return x
        kept += x
        val end = keptFrom + kept.size
        val out = ArrayList<Float>(x.size * to / from + 2)
        while (true) {
            val at = made * from
            var whole = at / to
            var phase = ((at % to) * PHASES + to / 2) / to
            if (phase == PHASES.toLong()) { phase = 0; whole++ }
            if (whole + half >= end) break
            val start = (whole - half + 1 - keptFrom).toInt()
            var sum = 0f
            val row = phase.toInt() * 2 * half
            for (k in 0 until 2 * half) sum += kept[start + k] * table[row + k]
            out += sum
            made++
        }
        val drop = (made * from / to - half - keptFrom).coerceIn(0, kept.size.toLong()).toInt()
        kept = kept.copyOfRange(drop, kept.size)
        keptFrom += drop
        return out.toFloatArray()
    }

    /** What is still inside the filter. */
    fun finish(): FloatArray = if (from == to) FloatArray(0) else push(FloatArray(half))

    private fun table() = FloatArray(PHASES * 2 * half).also { t ->
        for (p in 0 until PHASES) {
            val row = p * 2 * half
            var sum = 0.0
            for (k in 0 until 2 * half) {
                val d = (k - half + 1) - p.toDouble() / PHASES
                val sinc = if (d == 0.0) cut else sin(PI * d * cut) / (PI * d)
                val v = sinc * (0.5 + 0.5 * cos(PI * d / half))
                t[row + k] = v.toFloat()
                sum += v
            }
            for (k in 0 until 2 * half) t[row + k] = (t[row + k] / sum).toFloat()
        }
    }

    private companion object { const val PHASES = 256 }
}
