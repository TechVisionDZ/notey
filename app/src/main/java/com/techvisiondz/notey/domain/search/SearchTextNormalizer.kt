package com.techvisiondz.notey.domain.search

/**
 * Normalization shared by the Room query builder and the in-memory test fake.
 *
 * Notey's notes are stored as a small Markdown subset. Search is deliberately
 * substring based (not token-prefix based, as FTS would be) so a user typing
 * "shop" finds "Shopping". Queries are split into terms and every term must
 * appear somewhere in the searchable text. This means formatting markers such
 * as `**` never have to be typed: searching "bold text" matches
 * `This is **bold** text`.
 *
 * Arabic and Algerian Darija are supported by folding the common letter
 * variants that users type interchangeably (alef/hamza forms, alef maqsura,
 * teh marbuta, hamza carriers) and ignoring tatweel. Arabic has no letter
 * case, so case folding is a no-op for it while Latin text remains
 * case-insensitive.
 */
object SearchTextNormalizer {

    private val whitespace = Regex("\\s+")

    private val arabicVariants: Map<Char, Char> = mapOf(
        '\u0623' to '\u0627', // أ -> ا
        '\u0625' to '\u0627', // إ -> ا
        '\u0622' to '\u0627', // آ -> ا
        '\u0671' to '\u0627', // ٱ -> ا
        '\u0649' to '\u064A', // ى -> ي
        '\u0626' to '\u064A', // ئ -> ي
        '\u0624' to '\u0648', // ؤ -> و
        '\u0629' to '\u0647'  // ة -> ه
    )

    private const val TATWEEL = '\u0640'

    /** Normalizes a whole string for substring comparison. */
    fun normalize(text: String): String {
        if (text.isEmpty()) return text
        val builder = StringBuilder(text.length)
        text.forEach { character ->
            when {
                character == TATWEEL -> Unit
                else -> builder.append(arabicVariants[character] ?: character)
            }
        }
        return builder.toString().lowercase()
    }

    /**
     * Splits a user query into normalized terms. Every returned term must be
     * found for a note to match, which makes Markdown-aware phrase search work
     * without stripping syntax from the stored content.
     */
    fun terms(query: String): List<String> =
        query.trim()
            .split(whitespace)
            .map(::normalize)
            .filter { it.isNotEmpty() }
}
