package com.wakit.app.update

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import com.wakit.app.work.Steps
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

/** Where an update is, after the person pressed "Update". */
sealed interface Getting {
    /** Android wants to know first if WAKit may install its updates. */
    data object NotAllowed : Getting

    /** In percent. */
    data class Loading(
        val steps: Steps,
    ) : Getting

    /** Android asks the person now. */
    data object Asking : Getting

    data object Failed : Getting
}

/**
 * Gets a new version and gives it to Android, which asks the person. The file goes straight to Android and is never
 * opened here. Android takes it only when it is this app, newer, and signed with the same key.
 */
class UpdateInstaller(
    private val context: Application,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val open: (Release) -> Download = ::openDownload,
) {
    private val _state = MutableStateFlow<Getting?>(null)
    val state = _state.asStateFlow()
    private val installer = context.packageManager.packageInstaller
    private var question: Intent? = null // why: Android may hide it when WAKit is not on the screen
    private var work: Job? = null // why: Stop ends it, and a new try replaces it

    init {
        val answers =
            object : BroadcastReceiver() {
                override fun onReceive(
                    context: Context,
                    intent: Intent,
                ) = hear(intent)
            }
        val filter = IntentFilter(context.answerAction)
        ContextCompat.registerReceiver(context, answers, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    fun isAllowed() = context.packageManager.canRequestPackageInstalls()

    fun start(release: Release) {
        work?.cancel()
        question = null
        if (!isAllowed()) return _state.run { value = Getting.NotAllowed }
        _state.value = Getting.Loading(Steps(0, ALL))
        work =
            scope.launch {
                try {
                    withContext(io) { hand(release) }
                } catch (_: IOException) {
                    // No internet, or no space
                    fail()
                } catch (_: SecurityException) {
                    // Android took the access back in this moment
                    fail()
                }
            }
    }

    /** Also when the person does not want to go on. Nothing stays on the phone. */
    fun stop() {
        work?.cancel()
        _state.value = null
        installer.mySessions.forEach { abandon(it.sessionId) }
    }

    fun fail() {
        _state.value = Getting.Failed
    }

    private suspend fun hand(release: Release) {
        installer.mySessions.forEach { abandon(it.sessionId) } // of a try that was cut off
        open(release).use { download ->
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            params.setAppPackageName(context.packageName)
            params.setSize(download.size)
            val id = installer.createSession(params)
            try {
                installer.openSession(id).use { session ->
                    session.openWrite("WAKit.apk", 0, download.size).use { to ->
                        download.copyTo(to) { goOn(Getting.Loading(Steps(it, ALL))) }
                        session.fsync(to)
                    }
                    currentCoroutineContext().ensureActive()
                    goOn(Getting.Asking)
                    session.commit(context.answerTo(id))
                }
            } catch (e: Exception) {
                // why: whatever ended it, also Stop, no half file stays
                abandon(id)
                throw e
            }
        }
    }

    /** Not after Stop. */
    private fun goOn(next: Getting) = _state.update { if (it is Getting.Loading) next else it }

    private fun hear(answer: Intent) {
        when (answer.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> ask(answer)
            PackageInstaller.STATUS_SUCCESS -> _state.value = null
            // The person said no
            PackageInstaller.STATUS_FAILURE_ABORTED -> _state.value = null
            else -> fail()
        }
    }

    private fun ask(answer: Intent) {
        question = IntentCompat.getParcelableExtra(answer, Intent.EXTRA_INTENT, Intent::class.java)
        showQuestion()
    }

    fun showQuestion() {
        val shown = question ?: return
        try {
            context.startActivity(shown.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            fail()
        }
    }

    private fun abandon(id: Int) =
        try {
            installer.abandonSession(id)
        } catch (_: SecurityException) {
            // It ended by itself in this moment
            Unit
        }

    companion object {
        private const val ALL = 100

        @Volatile
        private var only: UpdateInstaller? = null // why: the first screen and Settings show the same update

        fun of(context: Context): UpdateInstaller =
            only ?: synchronized(this) {
                only ?: UpdateInstaller(context.applicationContext as Application, MainScope()).also { only = it }
            }
    }
}
