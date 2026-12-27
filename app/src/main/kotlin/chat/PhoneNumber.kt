package com.wakit.app.chat

import android.telephony.PhoneNumberUtils
import java.text.Collator
import java.util.Locale

sealed interface Number {
    /** Only digits, with the country, as WhatsApp wants it. */
    data class Good(
        val digits: String,
    ) : Number

    data object Missing : Number

    data object Wrong : Number
}

/** With a plus, the longest number in the world has 15 digits. */
private val WITH_COUNTRY = 8..15

/** Android knows the numbers of each country. With a plus, new numbers that it does not know yet are fine too. */
fun readNumber(
    typed: String,
    country: String,
): Number {
    val clean = typed.mapNotNull(::cleaned).joinToString("")
    val digits = clean.filter { it.isDigit() }
    val known = if (digits.isEmpty()) null else PhoneNumberUtils.formatNumberToE164(clean, country)
    return when {
        digits.isEmpty() -> Number.Missing
        known != null -> Number.Good(known.removePrefix("+"))
        clean.startsWith('+') && digits.length in WITH_COUNTRY && digits.first() != '0' -> Number.Good(digits)
        else -> Number.Wrong
    }
}

/** Digits of every language become 0 to 9. Spaces, dashes and hidden signs of a copied number go away. */
private fun cleaned(sign: Char): Char? =
    when {
        sign.isDigit() -> sign.digitToInt().digitToChar()
        sign == '+' || sign == '＋' -> '+'
        else -> null
    }

data class Country(
    val code: String,
    val name: String,
)

/** All countries, in the order of the language. */
fun countries(language: Locale): List<Country> =
    Locale
        .getISOCountries()
        .map { Country(it, nameOf(it, language)) }
        .sortedWith(compareBy(Collator.getInstance(language)) { it.name })

fun nameOf(
    country: String,
    language: Locale,
): String =
    Locale
        .Builder()
        .setRegion(country)
        .build()
        .getDisplayCountry(language)

/** The two letters, as the phone's own flag. */
fun flagOf(country: String): String =
    country.uppercase(Locale.ROOT).map { String(Character.toChars(FLAG_A + (it - 'A'))) }.joinToString("")

private const val FLAG_A = 0x1F1E6

/** Finds by a part of the name, or by the two letters. */
fun List<Country>.matching(query: String): List<Country> {
    val word = query.trim()
    return filter { it.name.contains(word, ignoreCase = true) || it.code.equals(word, ignoreCase = true) }
}
