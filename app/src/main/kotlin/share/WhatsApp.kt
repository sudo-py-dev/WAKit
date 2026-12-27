package com.wakit.app.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.annotation.StringRes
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

/** Opens WhatsApp with the videos in this order. The person chooses "My status" there. */
fun sendVideos(
    videos: List<Uri>,
    app: WhatsApp,
): Intent {
    val intent =
        if (videos.size == 1) {
            Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, videos.first())
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(videos))
        }
    val readable = ClipData.newRawUri(null, videos.first())
    videos.drop(1).forEach { readable.addItem(ClipData.Item(it)) }
    intent.clipData = readable
    return intent.setType("video/mp4").setPackage(app.appId).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
}
