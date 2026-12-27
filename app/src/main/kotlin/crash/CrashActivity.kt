package com.wakit.app.crash

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.net.toUri
import com.wakit.app.MainActivity
import com.wakit.app.R
import com.wakit.app.WakitApp
import com.wakit.app.settings.REPOSITORY
import com.wakit.app.settings.inLanguage
import com.wakit.app.ui.theme.AppTheme

private const val REPORT = "report"
private const val NEW_START = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK

/**
 * Shown after a crash. It has a process of its own, because the one of the app is gone. There nothing watches for
 * crashes, so it can never open itself again and again.
 */
class CrashActivity : ComponentActivity() {
    private val settings get() = (applicationContext as WakitApp).settings.state.value

    override fun attachBaseContext(base: Context) {
        val language =
            (base.applicationContext as WakitApp)
                .settings.state.value.language
        super.attachBaseContext(base.inLanguage(language))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val report = intent.getStringExtra(REPORT).orEmpty()
        setContent {
            AppTheme(settings.appearance) {
                CrashScreen(report, onOpen = ::openAgain, onCopy = { copy(report) }, onReport = { send(report) })
            }
        }
    }

    private fun openAgain() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(NEW_START))
        finish()
    }

    private fun copy(report: String) =
        getSystemService(ClipboardManager::class.java)
            .setPrimaryClip(ClipData.newPlainText(getString(R.string.crash_report), report))

    /** Opens the filled form. The person sends it. False when the phone has no browser. */
    private fun send(report: String): Boolean {
        val form =
            "$REPOSITORY/issues/new"
                .toUri()
                .buildUpon()
                .appendQueryParameter("template", "crash_report.yml")
                .appendQueryParameter("report", report)
                .build()
        // Only a browser: the GitHub app opens the form empty
        val browser = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER).setData(form)
        return try {
            startActivity(browser)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    companion object {
        /** From now on a crash opens this screen. Then Android ends the app as always. */
        fun watch(context: Context) {
            val android = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, error ->
                try {
                    val screen = Intent(context, CrashActivity::class.java).addFlags(NEW_START)
                    context.startActivity(screen.putExtra(REPORT, crashReport(error, Place.screen)))
                } catch (_: Throwable) {
                    // why: whatever goes wrong here, Android must still get the first error
                } finally {
                    android?.uncaughtException(thread, error)
                }
            }
        }
    }
}
