package com.wakit.app.share

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat

/**
 * The files that another app shares. Any app can send any address, so one that points into WAKit itself is not taken:
 * only WAKit could read it, and the other app may not use that.
 */
fun Intent.sharedFiles(ownId: String): List<Uri> {
    val one = IntentCompat.getParcelableExtra(this, Intent.EXTRA_STREAM, Uri::class.java)
    val all = IntentCompat.getParcelableArrayListExtra(this, Intent.EXTRA_STREAM, Uri::class.java)
    return (all ?: listOfNotNull(one)).filter { it.isFromOutside(ownId) }
}

/** The part after the @ is the owner. Before it can stand the number of another user of the phone. */
private fun Uri.isFromOutside(ownId: String): Boolean {
    val owner = authority.orEmpty().substringAfterLast('@')
    return scheme == ContentResolver.SCHEME_CONTENT && owner != ownId && !owner.startsWith("$ownId.")
}
