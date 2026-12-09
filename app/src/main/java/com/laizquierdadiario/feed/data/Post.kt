package com.laizquierdadiario.feed.data

data class Post(
    val id: String,
    val url: String,
    val title: String,
    val kicker: String,
    val summary: String,
    val author: String,
    val imageUrl: String?,
    val publishedAt: Long,
    val tags: List<String>,
    val bodyHtml: String
)
