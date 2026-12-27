package com.wakit.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.wakit.app.R
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

/** One answer from a few. A press chooses and closes. */
@Composable
fun <T> ChoiceDialog(
    title: String,
    choices: List<Pair<T, String>>,
    chosen: T?,
    onChoose: (T) -> Unit,
    onClose: () -> Unit,
    about: String? = null,
) = AlertDialog(
    onDismissRequest = onClose,
    title = { Text(title) },
    text = {
        Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
            choices.forEach { (value, name) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = Size.touchMin)
                        .selectable(value == chosen, role = Role.RadioButton) { onChoose(value) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(value == chosen, onClick = null)
                    Text(name, Modifier.padding(start = Space.m))
                }
            }
            if (about != null) Text(about, Modifier.padding(top = Space.m))
        }
    },
    confirmButton = { QuietButton(stringResource(R.string.cancel), onClose) },
    shape = RoundedCornerShape(Corner.sheet),
)

/** Asks before something is gone for good. */
@Composable
fun DeleteDialog(
    title: String,
    about: String,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) = AlertDialog(
    onDismissRequest = onClose,
    title = { Text(title) },
    text = { Text(about) },
    confirmButton = {
        TextButton(
            onDelete,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        ) { Text(stringResource(R.string.delete)) }
    },
    dismissButton = { QuietButton(stringResource(R.string.cancel), onClose) },
    shape = RoundedCornerShape(Corner.sheet),
)
