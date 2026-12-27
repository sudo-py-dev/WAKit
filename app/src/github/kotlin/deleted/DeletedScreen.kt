package com.wakit.app.deleted

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.ui.Centered
import com.wakit.app.ui.ChoiceCard
import com.wakit.app.ui.DeleteDialog
import com.wakit.app.ui.IconAction
import com.wakit.app.ui.IconBadge
import com.wakit.app.ui.LateLoading
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.Page
import com.wakit.app.ui.QuietButton
import com.wakit.app.ui.atEdge
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Tone

class DeletedActions(
    val onBack: () -> Unit = {},
    val onSwitch: () -> Unit = {},
    val onAppPage: () -> Unit = {},
    val onDeleteAll: () -> Unit = {},
)

private enum class Asking { DELETE, HELP }

/** Off: what it reads, before the person turns it on. On: the deleted messages. */
@Composable
fun DeletedScreen(
    isOn: Boolean,
    kept: Kept?,
    actions: DeletedActions,
) {
    var asking by rememberSaveable { mutableStateOf<Asking?>(null) } // why: Compose keeps the open dialog in here
    Page(
        stringResource(R.string.deleted_messages),
        onBack = actions.onBack,
        action = {
            Row(Modifier.atEdge(end = true)) {
                if (!kept?.all.isNullOrEmpty() || !kept?.deleted.isNullOrEmpty()) {
                    IconAction(R.drawable.ic_delete, stringResource(R.string.delete_all)) { asking = Asking.DELETE }
                }
                if (isOn) {
                    IconAction(
                        R.drawable.ic_power_settings_new,
                        stringResource(R.string.turn_off),
                        onClick = actions.onSwitch,
                    )
                }
            }
        },
        bottom = if (isOn) null else ({ TurnOn(actions.onSwitch) { asking = Asking.HELP } }),
    ) { modifier ->
        when {
            kept == null -> Centered(modifier) { LateLoading(stringResource(R.string.deleted_messages)) }
            isOn || kept.all.isNotEmpty() || kept.deleted.isNotEmpty() -> MessageLists(kept, modifier)
            else -> Explained(modifier)
        }
    }
    when (asking) {
        Asking.DELETE ->
            DeleteDialog(stringResource(R.string.delete_all_title), stringResource(R.string.cannot_be_undone), {
                asking = null
                actions.onDeleteAll()
            }) { asking = null }
        Asking.HELP ->
            BlockedDialog({
                asking = null
                actions.onAppPage()
            }) { asking = null }
        null -> Unit
    }
}

@Composable
private fun TurnOn(
    onSwitch: () -> Unit,
    onHelp: () -> Unit,
) {
    MainButton(R.drawable.ic_visibility, stringResource(R.string.turn_on), onSwitch)
    // Only newer phones block it, for apps that did not come from a store
    if (Build.VERSION.SDK_INT >= 33) QuietButton(stringResource(R.string.switch_blocked), onHelp)
}

@Composable
private fun Explained(modifier: Modifier) =
    Column(modifier.verticalScroll(rememberScrollState())) {
        ChoiceCard {
            Fact(R.drawable.ic_visibility, Tone.BLUE, stringResource(R.string.deleted_reads))
            Fact(R.drawable.ic_lock, Tone.TEAL, stringResource(R.string.deleted_keeps))
            Fact(R.drawable.ic_notifications_off, Tone.AMBER, stringResource(R.string.deleted_muted))
        }
    }

@Composable
private fun Fact(
    @DrawableRes icon: Int,
    tone: Tone,
    text: String,
) = Row(horizontalArrangement = Arrangement.spacedBy(Space.l), verticalAlignment = Alignment.CenterVertically) {
    IconBadge(icon, tone)
    Text(text, Modifier.weight(1f))
}

/** Android 13 and newer: the way to allow it, step by step. */
@Composable
internal fun BlockedDialog(
    onAppPage: () -> Unit,
    onClose: () -> Unit,
) = AlertDialog(
    onDismissRequest = onClose,
    title = { Text(stringResource(R.string.switch_blocked)) },
    text = { Text(stringResource(R.string.switch_blocked_steps), Modifier.verticalScroll(rememberScrollState())) },
    confirmButton = { QuietButton(stringResource(R.string.open_app_page), onAppPage) },
    dismissButton = { QuietButton(stringResource(R.string.cancel), onClose) },
    shape = RoundedCornerShape(Corner.sheet),
)
