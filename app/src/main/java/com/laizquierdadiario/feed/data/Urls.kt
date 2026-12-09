package com.laizquierdadiario.feed.data

object Urls {

    private const val BASE = "https://www.laizquierdadiario.com/"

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
}
