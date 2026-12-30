package com.wakit.app.quick

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.IconCompat
import com.wakit.app.MainActivity
import com.wakit.app.R
import com.wakit.app.Screen
import com.wakit.app.ui.theme.Stage

private const val SHOW = "com.wakit.app.SHOW_"

/** An icon of the launcher is 108 wide, and a phone may cut off all but 66 in the middle. */
private const val WHOLE = 108f
private const val SIGN = 40f

/** What a long press on the icon offers, the most used first. Names of screens stay, because phones keep them. */
private val jumps =
    listOf(
        Triple(Screen.SPLIT, R.string.split_video, R.drawable.ic_content_cut),
        Triple(Screen.STATUS, R.string.status_saver, R.drawable.ic_photo_library),
        Triple(Screen.CLEAN, R.string.clean_up, R.drawable.ic_cleaning_services),
        Triple(Screen.STICKERS, R.string.stickers, R.drawable.ic_sticky_note_2),
    )

/** Opens WAKit at [screen], from a notification, a widget or the launcher. */
fun jumpTo(
    context: Context,
    screen: Screen,
): Intent =
    Intent(context, MainActivity::class.java)
        .setAction(SHOW + screen.name)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)

/** Any app can send an intent, so only the screens of the list open, and never the deleted messages. */
fun Intent.jump(): Screen? = jumps.map { it.first }.find { action == SHOW + it.name }

/** At each start, so the words follow the language. */
fun showJumps(context: Context) {
    val shown =
        jumps.mapIndexed { rank, (screen, label, icon) ->
            ShortcutInfoCompat
                .Builder(context, screen.name)
                .setShortLabel(context.getString(label))
                .setIcon(IconCompat.createWithAdaptiveBitmap(signOnStage(context, icon)))
                .setIntent(jumpTo(context, screen))
                .setRank(rank)
                .build()
        }
    ShortcutManagerCompat.setDynamicShortcuts(context, shown)
}

/** The launcher gives no color to an icon, so it brings its own. */
private fun signOnStage(
    context: Context,
    @DrawableRes icon: Int,
): Bitmap {
    val density = context.resources.displayMetrics.density
    val side = (WHOLE * density).toInt()
    val edge = ((WHOLE - SIGN) / 2 * density).toInt()
    return createBitmap(side, side).also {
        it.eraseColor(Stage.back.toArgb())
        ContextCompat.getDrawable(context, icon)?.mutate()?.run {
            setTint(Stage.main.toArgb())
            setBounds(edge, edge, side - edge, side - edge)
            draw(Canvas(it))
        }
    }
}
