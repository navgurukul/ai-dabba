package org.navgurukul.models

/**
 * Anonymous counts such as "lesson finished". Off unless an app is set up for it: [None] sends nothing, and the
 * starter has no analytics library in it.
 *
 * An app that turns this on must follow Play's Families policy: no advertising ID, no ad personalisation, no names,
 * answers or free text in [event], and the Data safety form and privacy policy must say what is counted.
 */
interface Analytics {
    fun event(name: String, values: Map<String, Int> = emptyMap())

    object None : Analytics {
        override fun event(name: String, values: Map<String, Int>) = Unit
    }
}
