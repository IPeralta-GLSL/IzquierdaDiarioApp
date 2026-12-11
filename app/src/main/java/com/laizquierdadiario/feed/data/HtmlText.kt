package com.laizquierdadiario.feed.data

object HtmlText {

    private val tagPattern = Regex("<[^>]*>")
    private val paragraphPattern = Regex("<p[^>]*>([\\s\\S]*?)</p>", RegexOption.IGNORE_CASE)
    private val imagePattern = Regex("<img[^>]*src\\s*=\\s*[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
    private val iframePattern = Regex("<iframe[^>]*src\\s*=\\s*[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
    private val entityPattern = Regex("&(#x?[0-9a-fA-F]+|[a-zA-Z]+);")
    private val spacePattern = Regex("\\s+")
    private val youtubeIdPatterns = listOf(
        Regex("youtube\\.com/embed/([A-Za-z0-9_-]+)"),
        Regex("youtube\\.com/live/([A-Za-z0-9_-]+)"),
        Regex("youtube\\.com/shorts/([A-Za-z0-9_-]+)"),
        Regex("youtube\\.com/watch\\?[^\"']*?v=([A-Za-z0-9_-]+)"),
        Regex("youtu\\.be/([A-Za-z0-9_-]+)")
    )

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

    fun firstYouTubeImage(html: String): String? {
        for (match in iframePattern.findAll(html)) {
            val id = youtubeVideoId(match.groupValues[1]) ?: continue
            return "https://i.ytimg.com/vi/$id/maxresdefault.jpg"
        }
        return null
    }

    fun youtubeVideoId(url: String): String? {
        for (pattern in youtubeIdPatterns) {
            val match = pattern.find(url) ?: continue
            val id = match.groupValues[1]
            if (id.isNotEmpty()) return id
        }
        return null
    }

    private fun codePointToString(code: Int): String =
        if (code in Character.MIN_CODE_POINT..Character.MAX_CODE_POINT) {
            String(Character.toChars(code))
        } else {
            ""
        }
}
