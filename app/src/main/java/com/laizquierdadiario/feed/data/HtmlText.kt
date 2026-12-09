package com.laizquierdadiario.feed.data

object HtmlText {

    private val tagPattern = Regex("<[^>]*>")
    private val paragraphPattern = Regex("<p[^>]*>([\\s\\S]*?)</p>", RegexOption.IGNORE_CASE)
    private val imagePattern = Regex("<img[^>]*src\\s*=\\s*[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
    private val entityPattern = Regex("&(#x?[0-9a-fA-F]+|[a-zA-Z]+);")
    private val spacePattern = Regex("\\s+")

    private val namedEntities = mapOf(
        "amp" to "&",
        "lt" to "<",
        "gt" to ">",
        "quot" to "\"",
        "apos" to "'",
        "nbsp" to " ",
        "ndash" to "–",
        "mdash" to "—",
        "hellip" to "…",
        "lsquo" to "‘",
        "rsquo" to "’",
        "ldquo" to "“",
        "rdquo" to "”",
        "laquo" to "«",
        "raquo" to "»",
        "iexcl" to "¡",
        "iquest" to "¿",
        "deg" to "°",
        "times" to "×"
    )

    fun stripTags(html: String): String = decode(tagPattern.replace(html, " "))

    fun normalize(text: String): String = spacePattern.replace(text, " ").trim()

    fun decode(text: String): String = entityPattern.replace(text) { match ->
        val raw = match.groupValues[1]
        val decoded = when {
            raw.startsWith("#x") || raw.startsWith("#X") ->
                raw.substring(2).toIntOrNull(16)?.let { codePointToString(it) }
            raw.startsWith("#") ->
                raw.substring(1).toIntOrNull()?.let { codePointToString(it) }
            else -> namedEntities[raw.lowercase()]
        }
        decoded ?: match.value
    }

    fun firstParagraph(html: String): String {
        val match = paragraphPattern.find(html)
        val source = match?.groupValues?.get(1) ?: html
        return normalize(stripTags(source))
    }

    fun firstImage(html: String): String? =
        imagePattern.find(html)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }

    private fun codePointToString(code: Int): String =
        if (code in Character.MIN_CODE_POINT..Character.MAX_CODE_POINT) {
            String(Character.toChars(code))
        } else {
            ""
        }
}
