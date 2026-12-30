package org.navgurukul.aidabba

import android.content.Context
import org.navgurukul.aidabba.core.Catalogue
import org.navgurukul.aidabba.core.Languages
import org.navgurukul.aidabba.core.ModelFiles
import org.navgurukul.aidabba.core.Pack
import java.io.File

/** The catalogue and what is on the phone. Both processes read this; only the screen process changes it (ModelStore). */
class Models(ctx: Context) {
    val packs: List<Pack> = Catalogue.parse(ctx.assets.open("catalogue.json").bufferedReader().use { it.readText() })
    val files = ModelFiles(File(ctx.noBackupFilesDir, "models"))

    fun of(kind: String) = packs.filter { it.kind == kind }
    fun find(kind: String, language: String) = Languages.find(language, of(kind), files::isInstalled)
    fun installed(pack: Pack) = files.isInstalled(pack)

    companion object {
        @Volatile private var one: Models? = null
        fun get(ctx: Context): Models = one ?: synchronized(this) { one ?: Models(ctx.applicationContext).also { one = it } }
    }
}
