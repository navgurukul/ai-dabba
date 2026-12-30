package org.navgurukul.aidabba.engine

import org.navgurukul.aidabba.core.Pack
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.TimeUnit

/** One engine in memory, kept for a minute after its last use and then let go: many phones have 2 GB. */
class Held<T : Any>(private val load: (Pack) -> T, private val free: (T) -> Unit) {
    private var pack: Pack? = null
    private var engine: T? = null
    private var letGo: ScheduledFuture<*>? = null

    /** Runs [block] with the engine for [wanted]; others wait. */
    @Synchronized fun <R> use(wanted: Pack, block: (T) -> R): R {
        letGo?.cancel(false)
        try {
            if (pack != wanted) release()
            val e = engine ?: load(wanted).also { engine = it; pack = wanted }
            return block(e)
        } finally {
            letGo = timer.schedule({ release() }, IDLE_SECONDS, TimeUnit.SECONDS)
        }
    }

    /** Gets the engine ready before it is asked for: opening one takes seconds on a cheap phone. */
    fun warm(wanted: Pack) = timer.execute { use(wanted) {} }

    @Synchronized private fun release() {
        engine?.let(free)
        engine = null
        pack = null
    }

    private companion object {
        const val IDLE_SECONDS = 60L
        val timer = ScheduledThreadPoolExecutor(1) { r -> Thread(r, "let-go").apply { isDaemon = true } }
            .apply { removeOnCancelPolicy = true }
    }
}
