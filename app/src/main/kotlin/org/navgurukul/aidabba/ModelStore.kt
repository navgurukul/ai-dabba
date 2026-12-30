package org.navgurukul.aidabba

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.os.Process
import android.speech.tts.TextToSpeech
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.navgurukul.aidabba.core.ModelFiles
import org.navgurukul.aidabba.core.Pack
import java.util.concurrent.Executors

/** What a model's row shows. */
sealed interface PackState {
    data object Soon : PackState
    data object Absent : PackState
    data class Downloading(val percent: Int, val waiting: Boolean) : PackState
    data object Unpacking : PackState
    data object Ready : PackState
    data class Failed(val why: Why) : PackState
    enum class Why { DOWNLOAD, SPACE, WRONG_FILE }
}

/**
 * Downloads, checks and removes models. Android's own downloader fetches the file, so it goes on when the app is
 * closed, and carries on after the internet drops. Only the screen process uses this.
 */
class ModelStore private constructor(private val ctx: Context) {
    private val models = Models.get(ctx)
    private val downloads = ctx.getSystemService(DownloadManager::class.java)
    private val saved = ctx.getSharedPreferences("downloads", Context.MODE_PRIVATE)
    private val worker = Executors.newSingleThreadExecutor()
    private val unpacking = HashSet<String>()
    private val failed = HashMap<String, PackState.Why>()
    private val _states = MutableStateFlow<Map<String, PackState>>(emptyMap())
    val states: StateFlow<Map<String, PackState>> = _states

    init { refresh() }

    /** Looks at the downloads and the files again. The models page calls it while something is on its way. */
    @Synchronized fun refresh() { _states.value = models.packs.associate { it.id to state(it) } }

    private fun state(p: Pack): PackState {
        if (p.id in unpacking) return PackState.Unpacking
        val id = saved.getLong(p.id, -1)
        if (id >= 0) downloading(p, id)?.let { return it }
        failed[p.id]?.let { return PackState.Failed(it) }
        return when {
            models.installed(p) -> PackState.Ready
            !p.published -> PackState.Soon
            else -> PackState.Absent
        }
    }

    /** Null when the download is over, one way or the other. */
    private fun downloading(p: Pack, id: Long): PackState? {
        downloads.query(DownloadManager.Query().setFilterById(id)).use { c ->
            if (c == null || !c.moveToFirst()) { // removed in the phone's Downloads app
                saved.edit().remove(p.id).apply()
                return null
            }
            fun column(name: String) = c.getLong(c.getColumnIndexOrThrow(name))
            val status = column(DownloadManager.COLUMN_STATUS).toInt()
            if (status == DownloadManager.STATUS_SUCCESSFUL) { unpack(p, id); return PackState.Unpacking }
            if (status == DownloadManager.STATUS_FAILED) {
                val space = column(DownloadManager.COLUMN_REASON).toInt() == DownloadManager.ERROR_INSUFFICIENT_SPACE
                over(p, id, if (space) PackState.Why.SPACE else PackState.Why.DOWNLOAD)
                return null
            }
            val percent = (column(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR) * 100 / p.bytes).toInt().coerceIn(0, 100)
            return PackState.Downloading(percent, waiting = status != DownloadManager.STATUS_RUNNING)
        }
    }

    private fun over(p: Pack, id: Long, why: PackState.Why?) {
        downloads.remove(id) // also deletes the downloaded file
        saved.edit().remove(p.id).apply()
        if (why == null) failed.remove(p.id) else failed[p.id] = why
    }

    @Synchronized fun download(p: Pack) {
        if (!p.published || p.id in unpacking || saved.contains(p.id)) return
        failed.remove(p.id)
        val folder = ctx.getExternalFilesDir(null)
        // The zip, a checked copy of it and the unpacked files are there together for a moment.
        if (folder == null || folder.usableSpace < p.bytes || ctx.filesDir.usableSpace < 2 * p.bytes + p.unpacked) {
            failed[p.id] = PackState.Why.SPACE
        } else {
            val request = DownloadManager.Request(Uri.parse(p.url)).setTitle(p.name["en"]).setDescription(ctx.getString(R.string.app_name))
                .setDestinationInExternalFilesDir(ctx, null, "${p.id}-${p.version}.zip")
            saved.edit().putLong(p.id, downloads.enqueue(request)).apply()
        }
        refresh()
    }

    @Synchronized fun cancel(p: Pack) {
        val id = saved.getLong(p.id, -1)
        if (id >= 0 && p.id !in unpacking) over(p, id, null)
        refresh()
    }

    @Synchronized fun remove(p: Pack) {
        letGo()
        models.files.remove(p)
        voicesChanged(p)
        refresh()
    }

    private fun unpack(p: Pack, id: Long) {
        if (!unpacking.add(p.id)) return
        worker.execute {
            val result = try {
                ParcelFileDescriptor.AutoCloseInputStream(downloads.openDownloadedFile(id)).use { models.files.install(p, it) }
            } catch (e: Exception) {
                Log.e("ModelStore", "Could not unpack ${p.id}", e)
                ModelFiles.Result.NO_SPACE_OR_IO
            }
            synchronized(this) {
                over(p, id, when (result) {
                    ModelFiles.Result.OK -> null
                    ModelFiles.Result.WRONG_FILE -> PackState.Why.WRONG_FILE
                    ModelFiles.Result.NO_SPACE_OR_IO -> PackState.Why.SPACE
                })
                unpacking.remove(p.id)
                if (result == ModelFiles.Result.OK) { letGo(); voicesChanged(p) }
                refresh()
            }
        }
    }

    /** Called when Android says a download is done. [finished] runs when nothing is left to unpack. */
    fun downloaded(id: Long, finished: () -> Unit) {
        if (saved.all.containsValue(id)) refresh()
        worker.execute(finished)
    }

    /** The engines end and forget the old files; Android starts them again when an app needs them. */
    private fun letGo() = ctx.sendBroadcast(Intent(ctx, LetGoReceiver::class.java))

    /** Tells apps that show a list of voices to look again. */
    private fun voicesChanged(p: Pack) {
        if (p.kind != Pack.SPEAK) return
        ctx.sendBroadcast(Intent(TextToSpeech.Engine.ACTION_TTS_DATA_INSTALLED)
            .putExtra("dataInstalled", TextToSpeech.SUCCESS))
    }

    companion object {
        @Volatile private var one: ModelStore? = null
        fun get(ctx: Context): ModelStore = one ?: synchronized(this) { one ?: ModelStore(ctx.applicationContext).also { one = it } }
    }
}

class DownloadReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
        val wait = goAsync()
        // If Android ends the app before this is done, the next opening of the app finishes it.
        ModelStore.get(ctx).downloaded(intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1)) { wait.finish() }
    }
}

class LetGoReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Process.killProcess(Process.myPid())
    }
}
