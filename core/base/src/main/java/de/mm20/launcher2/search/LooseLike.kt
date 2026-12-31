package de.mm20.launcher2.search

import java.text.Normalizer

/**
 * Accent insensitive searches in Android's own databases (contacts, calendar, files). Their LIKE
 * operator does not know that "jose" and "José" are the same.
 *
 * Usage: query with [pattern], which lets every letter that can have an accent match anything, and
 * then drop the rows that only look similar with [matches].
 */
object LooseLike {
    private const val CanHaveAccent = "aceinouyACEINOUY%_"
    private val Marks = Regex("\\p{Mn}+")

    fun pattern(query: String): String = buildString {
        for (c in Normalizer.normalize(query, Normalizer.Form.NFC)) {
            append(if (c.code > 127 || c in CanHaveAccent) '_' else c)
        }
    }

    fun matches(text: String?, query: String): Boolean =
        text != null && fold(text).contains(fold(query))

    private fun fold(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD).replace(Marks, "").lowercase()
}
