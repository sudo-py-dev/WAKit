package com.wakit.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.IntentCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.wakit.app.clean.CleanViewModel
import com.wakit.app.clean.Memory
import com.wakit.app.settings.inLanguage
import com.wakit.app.share.WhatsApp
import com.wakit.app.share.installedWhatsApps
import com.wakit.app.split.SplitService
import com.wakit.app.split.SplitViewModel
import com.wakit.app.status.StatusViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val app get() = application as WakitApp
    private val model by viewModels<SplitViewModel> {
        viewModelFactory {
            initializer { SplitViewModel(app.videos::open, app.restored, app.splitter, app.settings.state) }
        }
    }

    private val status by viewModels<StatusViewModel> {
        viewModelFactory { initializer { StatusViewModel(app.statuses, usualWhatsApp()) } }
    }
    private val clean by viewModels<CleanViewModel> {
        viewModelFactory {
            initializer {
                CleanViewModel(app.folders, usualWhatsApp(), finder = app.junkFinder, search = app.junkSearch) {
                    Memory(app.noBackupFilesDir.resolve("clean/${it.name}"))
                }
            }
        }
    }

    /** Set when something outside asked for the split screen. The screen takes it once. */
    private var showSplit by mutableStateOf(false) // why: comes from Android, not from a press

    /** Set when the notification of the look for junk was pressed. */
    private var showClean by mutableStateOf(false) // why: the same

    /** Telegram stickers that came in through Share. The screen takes them once. */
    private var sharedStickers by mutableStateOf<List<Uri>>(emptyList()) // why: comes from Android

    override fun attachBaseContext(base: Context) {
        val settings = (base.applicationContext as WakitApp).settings.state.value
        super.attachBaseContext(base.inLanguage(settings.language))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) receive(intent)
        enableEdgeToEdge()
        setContent {
            AppRoot(
                app,
                Models(model, status, clean),
                this,
                showSplit,
                { showSplit = false },
                showClean,
                { showClean = false },
                sharedStickers,
            ) {
                sharedStickers = emptyList()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receive(intent)
    }

    override fun onStart() {
        super.onStart()
        app.isVisible = true
        SplitService.clearResult(this)
        lifecycleScope.launch {
            app.restored.join()
            app.splitter.lookForVideo()
            app.splitter.resume()
        }
    }

    override fun onStop() {
        app.isVisible = false
        super.onStop()
    }

    private fun usualWhatsApp(): WhatsApp {
        val installed = installedWhatsApps(this)
        val usual = app.settings.state.value.sendWith
        return usual?.takeIf { it in installed } ?: installed.firstOrNull() ?: WhatsApp.REGULAR
    }

    private fun receive(intent: Intent) {
        when (intent.action) {
            SHOW_SPLIT -> showSplit = true
            SHOW_CLEAN -> showClean = true
            Intent.ACTION_SEND -> {
                val file = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java) ?: return
                if (intent.type?.startsWith("video/") == true && intent.type != "video/webm") {
                    showSplit = true
                    model.open(file)
                } else {
                    sharedStickers = listOf(file)
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                sharedStickers =
                    IntentCompat
                        .getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                        .orEmpty()
            }
        }
    }

    companion object {
        const val SHOW_SPLIT = "com.wakit.app.SHOW_SPLIT"
        const val SHOW_CLEAN = "com.wakit.app.SHOW_CLEAN"
    }
}
