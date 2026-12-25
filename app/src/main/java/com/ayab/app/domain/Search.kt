package com.ayab.app.domain

/** Folds spelling variants people mix when typing Arabic quickly, plus digits and case. */
fun normalizeForSearch(text: String): String = buildString {
    for (c in text.lowercase()) when (c) {
        in '\u064B'..'\u0652', '\u0640' -> Unit // diacritics and tatweel
        'أ', 'إ', 'آ', 'ٱ' -> append('ا')
        'ة' -> append('ه')
        'ى' -> append('ي')
        else -> append(if (c.isDigit()) c.digitToInt().toString() else c)
    }
}.trim()

/** True when every word of [query] appears in at least one of [fields]. */
fun matchesSearch(query: String, vararg fields: String): Boolean {
    val haystack = fields.joinToString("\n") { normalizeForSearch(it) }
    return normalizeForSearch(query).split(Regex("\\s+")).all { it in haystack }
}
