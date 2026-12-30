package com.wakit.app.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.wakit.app.R

@Composable
fun SearchField(
    typed: String,
    onType: (String) -> Unit,
) = OutlinedTextField(
    typed,
    onType,
    Modifier.fillMaxWidth(),
    placeholder = { Text(stringResource(R.string.search)) },
    leadingIcon = { Icon(painterResource(R.drawable.ic_search), null) },
    trailingIcon = {
        if (typed.isNotEmpty()) IconAction(R.drawable.ic_close, stringResource(R.string.clear)) { onType("") }
    },
    shape = ControlShape,
    singleLine = true,
)
