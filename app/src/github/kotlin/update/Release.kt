package com.wakit.app.update

import org.json.JSONException
import org.json.JSONObject

private const val MOST_NEWS = 140

/** [version] is always three numbers, so a link made of it can only lead to our own page. */
data class Release(
    val version: String,
    val news: String,
)

/** Null when it is not a version of ours. A strange answer is not an update. */
fun releaseIn(answer: String): Release? =
    try {
        val json = JSONObject(answer)
        numbers(json.getString("tag_name"))?.let { Release(it.joinToString("."), firstLine(json.optString("body"))) }
    } catch (_: JSONException) {
        null
    }

private fun firstLine(notes: String): String =
    notes
        .lines()
        .map { it.trim() }
        .firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
        .orEmpty()
        .trimStart('-', '*', ' ')
        .take(MOST_NEWS)

/** By number: 0.0.10 is newer than 0.0.9. */
fun isNewer(
    latest: String,
    current: String,
): Boolean {
    val new = numbers(latest) ?: return false
    val old = numbers(current) ?: return false
    return new.zip(old).firstOrNull { (a, b) -> a != b }?.let { (a, b) -> a > b } ?: false
}

/** "v0.0.10" is 0, 0, 10. So is "0.0.10-test". */
private fun numbers(version: String): List<Int>? =
    version
        .removePrefix("v")
        .substringBefore('-')
        .split(".")
        .map { it.toIntOrNull()?.takeIf { number -> number >= 0 } ?: return null }
        .takeIf { it.size == 3 }
