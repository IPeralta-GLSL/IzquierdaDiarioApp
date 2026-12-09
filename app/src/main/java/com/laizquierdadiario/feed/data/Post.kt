package com.laizquierdadiario.feed.data

data class Post(
    val id: String,
    val title: String,
    val url: String,
    val author: String,
    val publishedAt: Long,
    val summary: String,
    val imageUrl: String?,
    val tags: List<String>,
    val bodyHtml: String
)
