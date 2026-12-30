package org.navgurukul.aidabba.core

import java.util.Locale
import java.util.MissingResourceException

/** How well a model's language answers what another app asked for. */
enum class Match { NONE, LANGUAGE, COUNTRY }

/** Apps ask for a language in many ways: "hi", "hin", "hi-IN", "hin_IND". All of them must find the Hindi model. */
object Languages {
    private val iso2 by lazy { Locale.getISOLanguages().associateBy { iso3(it) } }
    private val countries by lazy { Locale.getISOCountries().associateBy { iso3Country(it) } }

    fun iso3(language: String): String =
        try { Locale(language).isO3Language } catch (_: MissingResourceException) { language }

    fun iso3Country(country: String): String =
        try { Locale("", country).isO3Country } catch (_: MissingResourceException) { country }

    /** Language in two letters where it has two, and country in two letters or empty. Scripts ("hi-Deva-IN") are skipped. */
    fun parts(tag: String): Pair<String, String> {
        val p = tag.trim().split('-', '_').filter { it.isNotEmpty() }
        val lang = p.firstOrNull().orEmpty().lowercase(Locale.ROOT)
        val country = p.drop(1).firstOrNull { it.length == 2 || (it.length == 3 && it.uppercase(Locale.ROOT) in countries) }
            .orEmpty().uppercase(Locale.ROOT)
        return (iso2[lang] ?: lang) to (countries[country] ?: country)
    }

    fun match(wanted: String, offered: String): Match {
        val (wl, wc) = parts(wanted)
        val (ol, oc) = parts(offered)
        return when {
            wl.isEmpty() || wl != ol -> Match.NONE
            oc.isNotEmpty() && wc == oc -> Match.COUNTRY
            else -> Match.LANGUAGE
        }
    }

    data class Found(val pack: Pack, val language: String, val match: Match)

    /** The best model for [wanted]: one that is on the phone wins over a closer accent that isn't. */
    fun find(wanted: String, packs: List<Pack>, installed: (Pack) -> Boolean): Found? =
        packs.flatMap { p -> p.languages.map { Found(p, it, match(wanted, it)) } }
            .filter { it.match != Match.NONE }
            .maxWithOrNull(compareBy({ installed(it.pack) }, { it.pack.published }, { it.match }))
}
