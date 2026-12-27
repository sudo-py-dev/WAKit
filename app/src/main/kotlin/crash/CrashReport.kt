package com.wakit.app.crash

import android.os.Build
import com.wakit.app.BuildConfig

private const val LINES = 8
private const val MOST_CAUSES = 10

/** The screen that is open now. A crash can come from any place, so all can read it. */
object Place {
    @Volatile
    var screen = "" // why: a crash comes at any time, and then there is nobody to ask
}

/** Only what helps to repair it. Never the message of the error: it can hold the name of a file or a person. */
fun crashReport(
    error: Throwable,
    screen: String,
): String {
    // A chain of causes can be a circle
    val first = generateSequence(error) { it.cause }.take(MOST_CAUSES).last()
    return buildString {
        appendLine("App: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}), ${BuildConfig.FLAVOR}")
        appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine("Phone: ${Build.MANUFACTURER} ${Build.MODEL}")
        appendLine("Screen: ${screen.lowercase()}")
        appendLine("Error: ${error.javaClass.name}")
        if (first !== error) appendLine("Cause: ${first.javaClass.name}")
        first.stackTrace.take(LINES).forEach { appendLine("Code: ${it.className}.${it.methodName}:${it.lineNumber}") }
    }.trim()
}
