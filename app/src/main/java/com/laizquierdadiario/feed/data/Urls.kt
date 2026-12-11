package com.laizquierdadiario.feed.data

object Urls {

    private const val BASE = "https://www.laizquierdadiario.com/"

    private val vignettePattern =
        Regex("laizquierdadiario\\.com/local/cache-vignettes/L\\d+xH\\d+/(.+)-[0-9a-f]{4,8}\\.(\\w+)$")

    fun absolute(raw: String): String {
        val value = raw.trim()
        return when {
            value.isEmpty() -> BASE
            value.startsWith("http://") || value.startsWith("https://") -> value
            value.startsWith("//") -> "https:$value"
            else -> BASE.trimEnd('/') + "/" + value.trimStart('/')
        }
    }

    fun normalize(raw: String): String {
        val value = absolute(raw).substringBefore('#').substringBefore('?').trim()
        return if (value.endsWith("/")) value else "$value/"
    }

    fun hiRes(raw: String): String? {
        val clean = absolute(raw).substringBefore('#').substringBefore('?').trim()
        val match = vignettePattern.find(clean) ?: return null
        return BASE + "IMG/logo/" + match.groupValues[1] + "." + match.groupValues[2]
    }

    fun sources(raw: String, large: Boolean = true): Pair<String, String> {
        val url = absolute(raw)
        if (large) {
            hiRes(url)?.let { return it to url }
        }
        if (url.contains("i.ytimg.com") && url.contains("maxresdefault")) {
            return url to url.replace("maxresdefault", "hqdefault")
        }
        return url to url
    }
}
