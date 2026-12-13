package com.laizquierdadiario.feed.data

import org.jsoup.Jsoup
import java.util.Calendar
import java.util.Locale

data class ArticlePage(
    val bodyHtml: String,
    val authorAvatar: String?,
    val publishedAt: Long,
    val title: String = "",
    val kicker: String = "",
    val summary: String = "",
    val author: String = ""
) {

    companion object {
        private const val DAY_MILLIS = 24L * 60L * 60L * 1000L
        private val datePattern = Regex("(\\d{1,2})\\s+de\\s+(\\p{L}+)\\s+(\\d{1,2}):(\\d{2})")
        private val months = mapOf(
            "enero" to Calendar.JANUARY,
            "febrero" to Calendar.FEBRUARY,
            "marzo" to Calendar.MARCH,
            "abril" to Calendar.APRIL,
            "mayo" to Calendar.MAY,
            "junio" to Calendar.JUNE,
            "julio" to Calendar.JULY,
            "agosto" to Calendar.AUGUST,
            "septiembre" to Calendar.SEPTEMBER,
            "setiembre" to Calendar.SEPTEMBER,
            "octubre" to Calendar.OCTOBER,
            "noviembre" to Calendar.NOVEMBER,
            "diciembre" to Calendar.DECEMBER
        )

        fun parse(html: String, baseUrl: String): ArticlePage {
            val document = Jsoup.parse(html, baseUrl)
            val mediaElement = document.selectFirst("section.img-articulo")
            val bodyElement = document.selectFirst(".box-articulo__texto")
            bodyElement?.select("script, style")?.forEach { it.remove() }
            mediaElement?.select("script, style")?.forEach { it.remove() }
            val body = listOfNotNull(mediaElement, bodyElement)
                .map { it.html() }
                .filter { it.isNotBlank() }
                .joinToString("\n")
            val avatarElement = document.selectFirst(".box-autores-articulo .box__autor-articulo img")
                ?: document.selectFirst(".contenedor-articulo-autor__img img")
            val dateText = document.selectFirst(".bajada-articulo .date")?.text().orEmpty()
            val heading = document.selectFirst(".header-articulo h1")
            val fullTitle = heading?.text()?.trim().orEmpty()
            val kicker = heading?.selectFirst("span")?.text()?.trim().orEmpty()
            val title = if (kicker.isNotEmpty() && fullTitle.startsWith(kicker)) {
                fullTitle.substring(kicker.length).trim()
            } else {
                fullTitle
            }
            val summary = document.selectFirst(".bajada-articulo p")?.text()?.trim().orEmpty()
            val author = document.selectFirst(".box-autores-articulo .autor-articulo")?.text()?.trim().orEmpty()
            return ArticlePage(
                bodyHtml = body,
                authorAvatar = avatarSource(avatarElement),
                publishedAt = parseDate(dateText),
                title = title,
                kicker = kicker,
                summary = summary,
                author = author
            )
        }

        private fun avatarSource(element: org.jsoup.nodes.Element?): String? {
            if (element == null) return null
            val candidates = listOf("src", "data-src", "data-lazy-src")
            for (attribute in candidates) {
                val value = element.absUrl(attribute)
                if (value.isNotBlank()) return value
            }
            return null
        }

        private fun parseDate(text: String): Long {
            val match = datePattern.find(text) ?: return 0L
            val day = match.groupValues[1].toIntOrNull() ?: return 0L
            val month = months[match.groupValues[2].lowercase(Locale("es", "ES"))] ?: return 0L
            val hour = match.groupValues[3].toIntOrNull() ?: return 0L
            val minute = match.groupValues[4].toIntOrNull() ?: return 0L
            val now = Calendar.getInstance()
            val value = Calendar.getInstance().apply {
                clear()
                set(now.get(Calendar.YEAR), month, day, hour, minute)
            }
            if (value.timeInMillis > now.timeInMillis + DAY_MILLIS) {
                value.set(Calendar.YEAR, now.get(Calendar.YEAR) - 1)
            }
            return value.timeInMillis
        }
    }
}
