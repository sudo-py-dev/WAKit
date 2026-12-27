package com.wakit.app.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import com.wakit.app.R
import com.wakit.app.ui.ControlShape
import com.wakit.app.ui.IconAction
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.Page
import com.wakit.app.ui.RowCard
import com.wakit.app.ui.theme.Space

private const val MOST_NUMBER = 40
private const val MOST_MESSAGE = 2_000

/** Opens a chat with a number that is not in the contacts. Nothing that is typed here is saved. */
@Composable
fun ChatScreen(
    phoneCountry: String,
    onBack: () -> Unit,
    onOpen: (digits: String, message: String) -> Unit,
) {
    var country by rememberSaveable { mutableStateOf(phoneCountry) } // why: Compose keeps what is typed in these
    var typed by rememberSaveable { mutableStateOf("") } // why: the same
    var message by rememberSaveable { mutableStateOf("") } // why: the same
    var isChecked by rememberSaveable { mutableStateOf(false) } // why: the same
    var isChoosing by rememberSaveable { mutableStateOf(false) } // why: the same
    val language = LocalConfiguration.current.locales[0]
    val number = readNumber(typed, country)

    fun open() {
        isChecked = true
        if (number is Number.Good) onOpen(number.digits, message.trim())
    }

    Page(
        stringResource(R.string.open_chat),
        Modifier.imePadding(),
        onBack = onBack,
        bottom = { MainButton(R.drawable.ic_chat, stringResource(R.string.open_chat_button), ::open) },
    ) { modifier ->
        Column(modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(Space.l)) {
            RowCard(
                R.drawable.ic_language,
                stringResource(R.string.country),
                "${flagOf(country)} ${nameOf(country, language)}",
                { isChoosing = true },
            )
            val name = nameOf(country, language)
            NumberField(typed, number.takeIf { isChecked }, name, ::open) { typed = it.take(MOST_NUMBER) }
            OutlinedTextField(
                message,
                { message = it.take(MOST_MESSAGE) },
                Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.message_optional)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_chat), null) },
                shape = ControlShape,
                maxLines = 6, // it grows, so the first line is beside its icon
            )
            Text(stringResource(R.string.chat_privacy), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (isChoosing) {
        CountryDialog(countries(language), {
            isChoosing = false
            country = it
        }) { isChoosing = false }
    }
}

@Composable
private fun NumberField(
    typed: String,
    checked: Number?,
    country: String,
    onDone: () -> Unit,
    onType: (String) -> Unit,
) = OutlinedTextField(
    typed,
    onType,
    Modifier.fillMaxWidth(),
    label = { Text(stringResource(R.string.phone_number)) },
    leadingIcon = { Icon(painterResource(R.drawable.ic_call), null) },
    trailingIcon = {
        if (typed.isNotEmpty()) IconAction(R.drawable.ic_close, stringResource(R.string.clear)) { onType("") }
    },
    shape = ControlShape,
    supportingText = {
        Text(
            when (checked) {
                Number.Missing -> stringResource(R.string.number_missing)
                Number.Wrong -> stringResource(R.string.number_wrong, country)
                else -> stringResource(R.string.number_hint)
            },
        )
    },
    isError = checked == Number.Missing || checked == Number.Wrong,
    // A number reads from left to right in every language
    textStyle =
        MaterialTheme.typography.titleLarge.copy(
            lineHeight = MaterialTheme.typography.bodyLarge.lineHeight, // as high as the field below
            textDirection = TextDirection.Ltr,
        ),
    singleLine = true,
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Go),
    keyboardActions = KeyboardActions(onGo = { onDone() }),
)
