package com.wakit.app.sticker

import android.content.Context
import android.content.Intent
import com.wakit.app.share.WhatsApp

/** Opens WhatsApp's own question "Add to WhatsApp?". The names are WhatsApp's, and may not change. */
fun addPack(
    context: Context,
    pack: Pack,
    with: WhatsApp,
): Intent =
    Intent("com.whatsapp.intent.action.ENABLE_STICKER_PACK")
        .setPackage(with.appId)
        .putExtra("sticker_pack_id", pack.id)
        .putExtra("sticker_pack_authority", "${context.packageName}.stickers")
        .putExtra("sticker_pack_name", pack.name)

/** WhatsApp says why, but only when the pack itself is the problem. */
fun Intent?.isRefusal() = this?.hasExtra("validation_error") == true

/** WhatsApp's own words about what is wrong with the pack, when it says them. */
fun Intent?.refusalReason(): String? =
    this?.getStringExtra("reason")?.trim()?.takeIf { it.isNotEmpty() && isRefusal() }
