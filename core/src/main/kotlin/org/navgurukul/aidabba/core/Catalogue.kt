package org.navgurukul.aidabba.core

import org.json.JSONArray
import org.json.JSONObject

/**
 * One model as the app offers it: a zip that is downloaded once, checked against [sha256] and unpacked.
 * [languages] are BCP 47 tags, with a country only where the model speaks one country's accent.
 * Ids are permanent: a new file of the same model gets a new [version], never a new id.
 */
data class Pack(
    val id: String,
    val version: Int,
    val kind: String,
    val name: Map<String, String>,
    val about: Map<String, String>,
    val languages: List<String>,
    val maker: String,
    val licence: String,
    val licenceUrl: String,
    val nonCommercial: Boolean,
    val url: String,
    val bytes: Long,
    val unpacked: Long,
    val sha256: String,
    /** False: shown as "coming soon". Nothing can be downloaded and other apps are told it isn't here. */
    val published: Boolean,
) {
    val megabytes: Long get() = (bytes + 500_000) / 1_000_000

    /** The files the engine opens. A pack without them is refused when it is installed. */
    val files: List<String> get() = when (kind) {
        SPEAK -> listOf("model.onnx", "tokens.txt", "espeak-ng-data", "LICENSE.txt")
        LISTEN -> listOf("model.tzf", "vad.onnx", "LICENSE.txt")
        else -> emptyList()
    }

    companion object {
        const val SPEAK = "speak"
        const val LISTEN = "listen"
        /** The app's promise: no model is bigger than this. */
        const val MAX_BYTES = 100_000_000L
    }
}

object Catalogue {
    /** Reads catalogue.json. A model of a kind this version of the app doesn't know is left out. */
    fun parse(json: String): List<Pack> {
        val all = JSONObject(json).getJSONArray("packs")
        return (0 until all.length()).map { pack(all.getJSONObject(it)) }.filter { it.files.isNotEmpty() }
    }

    private fun pack(o: JSONObject) = Pack(
        id = o.getString("id"), version = o.getInt("version"), kind = o.getString("kind"),
        name = words(o.getJSONObject("name")), about = words(o.getJSONObject("about")),
        languages = list(o.getJSONArray("languages")), maker = o.getString("maker"),
        licence = o.getString("licence"), licenceUrl = o.getString("licenceUrl"),
        nonCommercial = o.optBoolean("nonCommercial", false), url = o.getString("url"),
        bytes = o.getLong("bytes"), unpacked = o.getLong("unpacked"), sha256 = o.getString("sha256"),
        published = o.optBoolean("published", true),
    )

    private fun words(o: JSONObject) = mapOf("en" to o.getString("en"), "hi" to o.getString("hi"))
    private fun list(a: JSONArray) = (0 until a.length()).map { a.getString(it) }
}
