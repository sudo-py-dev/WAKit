package com.wakit.app.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.annotation.StringRes
import androidx.core.net.toUri
import com.wakit.app.R

enum class WhatsApp(
    val appId: String,
    @param:StringRes val label: Int,
) {
    REGULAR("com.whatsapp", R.string.whatsapp),
    BUSINESS("com.whatsapp.w4b", R.string.whatsapp_business),
}

fun installedWhatsApps(context: Context): List<WhatsApp> =
    WhatsApp.entries.filter {
        try {
            context.packageManager.getApplicationInfo(it.appId, 0).enabled
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

/**
 * Sends files in this order. With [app] it opens at once, and the person chooses "My status" there.
 * Without it, Android asks which app.
 */
fun sendMedia(
    files: List<Uri>,
    mime: String,
    app: WhatsApp?,
): Intent {
    val intent =
        if (files.size == 1) {
            Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, files.first())
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(files))
        }
    val readable = ClipData.newRawUri(null, files.first())
    files.drop(1).forEach { readable.addItem(ClipData.Item(it)) }
    intent.clipData = readable
    intent.setType(mime).setPackage(app?.appId).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    return if (app == null) Intent.createChooser(intent, null) else intent
}

/** Opens one file in the app that the person uses for it. */
fun viewFile(
    file: Uri,
    mime: String,
): Intent = Intent(Intent.ACTION_VIEW).setDataAndType(file, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

/** Opens the chat of a number, with a message that is not sent yet. */
fun openChat(
    digits: String,
    message: String,
    app: WhatsApp,
): Intent {
    val link = "https://api.whatsapp.com/send".toUri().buildUpon().appendQueryParameter("phone", digits)
    if (message.isNotEmpty()) link.appendQueryParameter("text", message)
    return Intent(Intent.ACTION_VIEW, link.build()).setPackage(app.appId)
}
