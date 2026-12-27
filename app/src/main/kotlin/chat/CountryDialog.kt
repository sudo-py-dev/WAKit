package com.wakit.app.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.ui.QuietButton
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

@Composable
fun CountryDialog(
    all: List<Country>,
    onChoose: (String) -> Unit,
    onClose: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") } // why: Compose keeps what is typed in here
    val shown = remember(all, query) { all.matching(query) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.country)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                OutlinedTextField(
                    query,
                    { query = it },
                    Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.search)) },
                    singleLine = true,
                )
                if (shown.isEmpty()) Text(stringResource(R.string.no_country))
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    items(shown, key = { it.code }) { country ->
                        Text(
                            country.name,
                            Modifier
                                .fillMaxWidth()
                                .clickable { onChoose(country.code) }
                                .heightIn(min = Size.touchMin)
                                .wrapContentHeight(),
                        )
                    }
                }
            }
        },
        confirmButton = { QuietButton(stringResource(R.string.cancel), onClose) },
        shape = RoundedCornerShape(Corner.sheet),
    )
}
