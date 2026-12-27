package com.wakit.app

import android.telephony.TelephonyManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.wakit.app.chat.ChatScreen
import com.wakit.app.share.openChat
import kotlinx.coroutines.launch
import java.util.Locale

/** Connects Open a chat with Android: the country of the phone, and WhatsApp. */
@Composable
fun ChatTool(
    app: WakitApp,
    activity: MainActivity,
    say: Say,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var asked by rememberSaveable { mutableStateOf("" to "") } // why: kept while the person chooses the WhatsApp
    val open =
        rememberWithWhatsApp(app, activity) { with ->
            val isOpen = activity.tryToOpen(openChat(asked.first, asked.second, with))
            if (!isOpen) scope.launch { say(activity.getString(R.string.no_whatsapp)) }
        }
    val country = remember { activity.phoneCountry() }
    ChatScreen(country, onBack) { digits, message ->
        asked = digits to message
        open()
    }
}

/** The country of the SIM, else of the network, else of the phone's language. It needs no permission. */
private fun MainActivity.phoneCountry(): String {
    val phone = getSystemService(TelephonyManager::class.java)
    return listOf(phone?.simCountryIso, phone?.networkCountryIso, Locale.getDefault().country)
        .firstNotNullOfOrNull { code -> code?.uppercase(Locale.ROOT)?.takeIf { it in Locale.getISOCountries() } }
        ?: "US"
}
