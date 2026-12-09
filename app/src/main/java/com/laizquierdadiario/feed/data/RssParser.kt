package com.laizquierdadiario.feed.data

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.Locale
import java.util.TimeZone

object RssParser {

    const val BASE_URL = "https://www.laizquierdadiario.com/"
    private const val DEFAULT_AUTHOR = "La Izquierda Diario"

    fun parse(xml: String): List<Post> =
        parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))

    fun parse(stream: InputStream): List<Post> {
        val posts = mutableListOf<Post>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
        parser.setInput(stream, null)

        var title = ""
        var link = ""
        var guid = ""
        var publishedAt = 0L
        var author = ""
        var summary = ""
        var body = ""
        val tags = mutableListOf<String>()
        var insideItem = false

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val name = parser.name
                    if (name == "item") {
                        insideItem = true
                        title = ""
                        link = ""
                        guid = ""
                        publishedAt = 0L
                        author = ""
                        summary = ""
                        body = ""
                        tags.clear()
                    } else if (insideItem) {
                        when (name) {
                            "title" -> title = parser.nextText()
                            "link" -> link = parser.nextText()
                            "guid" -> guid = parser.nextText()
                            "date" -> publishedAt = parseDate(parser.nextText())
                            "creator" -> if (author.isBlank()) author = parser.nextText()
                            "subject" -> parser.nextText().trim().takeIf { it.isNotEmpty() }
                                ?.let { tags.add(it) }
                            "description" -> summary = parser.nextText()
                            "encoded" -> body = parser.nextText()
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (insideItem && parser.name == "item") {
                        insideItem = false
                        val content = if (body.isNotBlank()) body else summary
                        val url = absoluteUrl(link)
                        posts.add(
                            Post(
                                id = guid.trim().ifEmpty { url },
                                url = url,
                                title = HtmlText.normalize(HtmlText.stripTags(title)),
                                kicker = "",
                                summary = HtmlText.firstParagraph(content),
                                author = HtmlText.normalize(HtmlText.stripTags(author))
                                    .ifEmpty { DEFAULT_AUTHOR },
                                imageUrl = HtmlText.firstImage(content)?.let { absoluteUrl(it) },
                                publishedAt = publishedAt,
                                tags = tags.toList(),
                                bodyHtml = content
                            )
                        )
                    }
                }
            }
            event = parser.next()
        }
        return posts
    }

    private fun absoluteUrl(raw: String): String {
        val value = raw.trim()
        return when {
            value.startsWith("http://") || value.startsWith("https://") -> value
            value.startsWith("//") -> "https:$value"
            value.isEmpty() -> BASE_URL
            else -> BASE_URL.trimEnd('/') + "/" + value.trimStart('/')
        }
    }

    private fun parseDate(raw: String): Long {
        val value = raw.trim()
        if (value.isEmpty()) return 0L
        return try {
            Instant.parse(value).toEpochMilli()
        } catch (e: DateTimeParseException) {
            fallbackDate(value)
        }
    }

    private fun fallbackDate(value: String): Long {
        val formats = listOf(
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ssZ",
            "EEE, dd MMM yyyy HH:mm:ss Z"
        )
        for (pattern in formats) {
            try {
                val format = SimpleDateFormat(pattern, Locale.US)
                format.timeZone = TimeZone.getTimeZone("UTC")
                format.parse(value)?.let { return it.time }
            } catch (e: Exception) {
            }
        }
        return 0L
    }
}
