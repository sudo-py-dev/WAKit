package com.wakit.app.folder

import com.wakit.app.share.WhatsApp

/** Android's name for a folder on the phone looks like `primary:Android/media/com.whatsapp`. */
private const val PHONE = "primary"

private val WhatsApp.folderName get() = if (this == WhatsApp.BUSINESS) "WhatsApp Business" else "WhatsApp"

/** The new place comes first. Phones that got WhatsApp long ago can still have the old one. */
private fun placesOf(app: WhatsApp) =
    listOf("Android/media/${app.appId}/${app.folderName}/Media", "${app.folderName}/Media")

/** Where the folder picker opens, so the person only has to press "Use this folder". */
fun firstPlaceOf(app: WhatsApp) = "$PHONE:" + placesOf(app).first().removeSuffix("/Media")

/**
 * The folders that can hold WhatsApp's files, when the person chose [chosen].
 * Empty means that it is another folder, and nothing in it may be touched.
 */
fun mediaFolders(
    chosen: String,
    app: WhatsApp,
): List<String> {
    val disk = chosen.substringBefore(':')
    val path = chosen.substringAfter(':', "").trim('/')
    return placesOf(app).filter { path.isEmpty() || it == path || it.startsWith("$path/") }.map { "$disk:$it" }
}
