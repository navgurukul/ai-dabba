package org.navgurukul.aidabba.core

/** When the quiet "rate us" card may show: after some real use, and never again once rated or closed twice. */
data class RatingRule(val opens: Int, val finished: Int, val rated: Boolean, val closed: Int, val opensWhenClosed: Int) {
    val show: Boolean get() = !rated && closed < 2 && finished >= 2 && opens >= 3 && (closed == 0 || opens >= opensWhenClosed + 5)
}
