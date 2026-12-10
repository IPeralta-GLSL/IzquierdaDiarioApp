package com.laizquierdadiario.feed.data

enum class PostKind(val order: Int) { NEWS(0), COLUMNIST(1), MULTIMEDIA(2) }

data class Post(
    val id: String,
    val url: String,
    val title: String,
    val kicker: String,
    val summary: String,
    val author: String,
    val imageUrl: String?,
    val publishedAt: Long,
    val tags: List<Tag>,
    val bodyHtml: String,
    val kind: PostKind = PostKind.NEWS,
    val authorAvatar: String? = null,
    val duration: String = ""
)
