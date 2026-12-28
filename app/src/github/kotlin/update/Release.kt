package com.wakit.app.update

import org.json.JSONException
import org.json.JSONObject

private const val MOST_LETTERS = 160
private const val MOST_NEWS = 4

/** [version] is always three numbers, so a link made of it can only lead to our own page. */
data class Release(
    val version: String,
    val news: List<String>,
)

/** Null when it is not a version of ours. A strange answer is not an update. */
fun releaseIn(answer: String): Release? =
    try {
        val json = JSONObject(answer)
        numbers(json.getString("tag_name"))?.let { Release(it.joinToString("."), newsIn(json.optString("body"))) }
    } catch (_: JSONException) {
        null
    }

/** The points of the list, without the marks and the titles. */
private fun newsIn(notes: String): List<String> =
    notes
        .lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") }
        .map { it.trimStart('-', '*', ' ').take(MOST_LETTERS) }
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
