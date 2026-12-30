package org.navgurukul.aidabba

import android.content.Context
import org.navgurukul.aidabba.core.RatingRule
import java.util.Locale

/** The app's few settings, kept on the phone only. */
class Prefs(ctx: Context) {
    private val p = ctx.getSharedPreferences("app", Context.MODE_PRIVATE)

    /** The language of the app's own words: Hindi on a Hindi phone, else English, until the person picks one. */
    var lang: String
        get() = p.getString("lang", null) ?: if (Locale.getDefault().language == "hi") "hi" else "en"
        set(v) = p.edit().putString("lang", v).apply()

    val rating get() = RatingRule(p.getInt("opens", 0), p.getInt("finished", 0), p.getBoolean("rated", false), p.getInt("closed", 0), p.getInt("closedAt", 0))
    fun opened() = p.edit().putInt("opens", p.getInt("opens", 0) + 1).apply()
    /** The app did what the person came for: read a text or wrote down speech. */
    fun finished() = p.edit().putInt("finished", p.getInt("finished", 0) + 1).apply()
    fun rated() = p.edit().putBoolean("rated", true).apply()
    fun closedRating() = p.edit().putInt("closed", p.getInt("closed", 0) + 1).putInt("closedAt", p.getInt("opens", 0)).apply()
}
