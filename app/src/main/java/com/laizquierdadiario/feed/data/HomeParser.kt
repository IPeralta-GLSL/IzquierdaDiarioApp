package com.laizquierdadiario.feed.data

import org.jsoup.Jsoup
import org.jsoup.nodes.Element

object HomeParser {

    const val BASE_URL = "https://www.laizquierdadiario.com/"

    private val titleSelector =
        "h2.noticia-bajada__titulo, h3.noticia-bajada__titulo, h4.noticia-bajada__titulo, h5.noticia-bajada__titulo, h6.noticia-bajada__titulo"

    fun parse(html: String): List<Post> {
        val document = Jsoup.parse(html, BASE_URL)
        val posts = LinkedHashMap<String, Post>()

        document.select("div.columnista").forEach { element -> collect(posts, fromColumnista(element)) }
        document.select("div.mm-item").forEach { element -> collect(posts, fromMultimedia(element)) }
        document.select("div.noticia").forEach { element -> collect(posts, fromNoticia(element)) }
        document.select("figcaption.caption-image").forEach { element -> collect(posts, fromCaption(element)) }

        return posts.values.toList()
    }

    private fun collect(target: MutableMap<String, Post>, post: Post?) {
        if (post == null) return
        val key = Urls.normalize(post.url)
        if (key.isEmpty() || target.containsKey(key)) return
        target[key] = post
    }

    private fun fromNoticia(element: Element): Post? {
        val titleElement = element.selectFirst(titleSelector) ?: return null
        val fullTitle = titleElement.text().trim()
        val kicker = titleElement.selectFirst("span")?.text()?.trim().orEmpty()
        val title = stripKicker(fullTitle, kicker)
        if (title.isEmpty()) return null

        val href = linkFor(titleElement, element) ?: return null
        val image = imageUrl(element)
        val authors = element.select("p.noticia__autor").mapNotNull { it.text().trim().ifEmpty { null } }
        val summary = element.selectFirst("p.noticia-bajada__texto")?.text()?.trim().orEmpty()

        return build(
            url = href,
            title = title,
            kicker = kicker,
            summary = summary,
            author = authors.joinToString(" · "),
            imageUrl = image
        )
    }

    private fun fromMultimedia(element: Element): Post? {
        val titleElement = element.selectFirst("h4.mm-titulo, h3.mm-titulo, h2.mm-titulo") ?: return null
        val title = titleElement.text().trim()
        if (title.isEmpty()) return null
        val href = element.selectFirst("a.mm-titulo-link")?.attr("href")
            ?: element.selectFirst("a[href]")?.attr("href")
            ?: return null
        val authors = element.select("p.mm-autor").mapNotNull { it.text().trim().ifEmpty { null } }
        return build(
            url = href,
            title = title,
            kicker = element.selectFirst(".mm-kicker")?.text()?.trim().orEmpty(),
            summary = "",
            author = authors.joinToString(" · "),
            imageUrl = imageUrl(element),
            kind = PostKind.MULTIMEDIA,
            duration = element.selectFirst(".mm-duracion")?.text()?.trim().orEmpty()
        )
    }

    private fun fromColumnista(element: Element): Post? {
        val titleElement = element.selectFirst("h4") ?: return null
        val title = titleElement.text().trim()
        if (title.isEmpty()) return null
        val href = element.selectFirst("a[href]")?.attr("href") ?: return null
        return build(
            url = href,
            title = title,
            kicker = "",
            summary = "",
            author = element.selectFirst(".lista-autor")?.text()?.trim().orEmpty(),
            imageUrl = null,
            kind = PostKind.COLUMNIST,
            authorAvatar = element.selectFirst(".lista-footer img")?.let { imageSource(it) }
        )
    }

    private fun fromCaption(element: Element): Post? {
        val titleElement = element.selectFirst("h4") ?: return null
        val title = titleElement.text().trim()
        if (title.isEmpty()) return null
        val anchor = element.parent() ?: return null
        val href = anchor.attr("href")
        if (href.isEmpty()) return null
        val container = anchor.parent()
        val authors = element.select("h5").mapNotNull { it.text().trim().ifEmpty { null } }
        return build(
            url = href,
            title = title,
            kicker = "",
            summary = "",
            author = authors.joinToString(" · "),
            imageUrl = container?.let { imageUrl(it) }
        )
    }

    private fun linkFor(titleElement: Element, container: Element): String? {
        val parent = titleElement.parent()
        if (parent != null && parent.tagName() == "a" && parent.hasAttr("href")) {
            return parent.attr("href")
        }
        return container.select("a[href]")
            .firstOrNull { anchor ->
                anchor.selectFirst(".noticia__autor, .lista-autor") == null &&
                    anchor.selectFirst("img, h2, h3, h4, h5, h6") != null
            }
            ?.attr("href")
    }

    private fun imageUrl(container: Element): String? {
        val image = container.selectFirst("img")
        if (image != null) return imageSource(image)
        return HtmlText.firstYouTubeImage(container.html())
    }

    private fun imageSource(image: Element): String? {
        val raw = when {
            image.hasAttr("data-src") && image.attr("data-src").isNotEmpty() -> image.attr("data-src")
            image.hasAttr("data-lazy-src") && image.attr("data-lazy-src").isNotEmpty() -> image.attr("data-lazy-src")
            else -> image.attr("src")
        }.trim()
        if (raw.isEmpty()) return null
        return Urls.absolute(raw)
    }

    private fun stripKicker(fullTitle: String, kicker: String): String {
        if (kicker.isEmpty()) return fullTitle
        return if (fullTitle.startsWith(kicker)) {
            fullTitle.substring(kicker.length).trim()
        } else {
            fullTitle
        }
    }

    private fun build(
        url: String,
        title: String,
        kicker: String,
        summary: String,
        author: String,
        imageUrl: String?,
        kind: PostKind = PostKind.NEWS,
        authorAvatar: String? = null,
        duration: String = ""
    ): Post {
        val absolute = Urls.absolute(url)
        return Post(
            id = Urls.normalize(absolute),
            url = absolute,
            title = title,
            kicker = kicker,
            summary = summary,
            author = author.ifEmpty { "La Izquierda Diario" },
            imageUrl = imageUrl,
            publishedAt = 0L,
            tags = emptyList(),
            bodyHtml = "",
            kind = kind,
            authorAvatar = authorAvatar,
            duration = duration
        )
    }
}
