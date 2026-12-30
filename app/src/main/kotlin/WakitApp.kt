package com.wakit.app

import android.app.Application
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.datastore.preferences.preferencesDataStore
import com.wakit.app.clean.CleanService
import com.wakit.app.clean.JunkFinder
import com.wakit.app.clean.JunkModel
import com.wakit.app.clean.JunkSearch
import com.wakit.app.clean.photoToLookAt
import com.wakit.app.clean.videoFrames
import com.wakit.app.crash.CrashActivity
import com.wakit.app.folder.FolderAccess
import com.wakit.app.quick.StatusNews
import com.wakit.app.quick.refreshStatusWidget
import com.wakit.app.settings.SettingsStore
import com.wakit.app.share.Album
import com.wakit.app.share.WhatsApp
import com.wakit.app.share.installedWhatsApps
import com.wakit.app.split.Gallery
import com.wakit.app.split.Media3PartMaker
import com.wakit.app.split.PartFolder
import com.wakit.app.split.SplitService
import com.wakit.app.split.Splitter
import com.wakit.app.split.VideoFiles
import com.wakit.app.status.WhatsAppStatuses
import com.wakit.app.sticker.ModelCutOut
import com.wakit.app.sticker.PackStore
import com.wakit.app.ui.Thumbs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

private val Application.settingsFile by preferencesDataStore("settings")

/** What lives as long as the app: the settings, and the video that is being split. */
class WakitApp : Application() {
    private val scope = MainScope()
    val settings by lazy { SettingsStore(settingsFile, scope) }
    private val parts by lazy { filesDir.resolve("parts") }
    val videos by lazy { VideoFiles(this, parts.resolve(PartFolder.SHARED)) }
    val album by lazy { Album(contentResolver) }
    val folders by lazy { FolderAccess(contentResolver) }
    val statuses by lazy { WhatsAppStatuses(folders, album) }
    val stickers by lazy { PackStore(filesDir.resolve("stickers"), contentResolver, ModelCutOut(assets)) }
    val junkFinder by lazy {
        JunkFinder(
            Dispatchers.IO,
            { contentResolver.photoToLookAt(it) },
            { videoFrames(it) },
        ) { JunkModel(assets) }
    }

    /** The look for junk lives here, not in a screen, so it goes on when the app is not on the screen. */
    val junkSearch by lazy { JunkSearch(scope, junkFinder) { CleanService.start(this) } }

    val thumbs by lazy { Thumbs(contentResolver, videos::frame) }

    /** For the widget. It counts the same as the first screen. */
    val statusNews by lazy {
        StatusNews({ statuses.find(usualWhatsApp()) }) { thumbs.load(it.link, it.isVideo, SMALL_PX)?.asAndroidBitmap() }
    }
    val splitter by lazy {
        Splitter(
            folder = parts,
            maker = Media3PartMaker(this),
            saver = Gallery(album),
            scope = scope,
            io = Dispatchers.IO,
            canRead = videos::canRead,
            freeBytes = { filesDir.usableSpace },
            onWork = { SplitService.start(this) },
        )
    }

    var isVisible = false // why: set only by the one activity, and read when the work ends

    fun usualWhatsApp(): WhatsApp {
        val installed = installedWhatsApps(this)
        val usual = settings.state.value.sendWith
        return usual?.takeIf { it in installed } ?: installed.firstOrNull() ?: WhatsApp.REGULAR
    }

    /** When the person leaves, so the widget says the same as the app did. */
    fun refreshWidget() = scope.launch { refreshStatusWidget(this@WakitApp) }

    /** Ends when the last video is back. Nothing is opened before that. */
    val restored by lazy { splitter.restore() }

    override fun onCreate() {
        super.onCreate()
        // The crash screen has a process of its own. It must not touch the parts of a video
        if (getProcessName() != packageName) return
        CrashActivity.watch(this)
        restored.start()
    }
}
