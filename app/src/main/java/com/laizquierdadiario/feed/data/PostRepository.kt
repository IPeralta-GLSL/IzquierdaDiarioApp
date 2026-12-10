package com.laizquierdadiario.feed.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.CacheControl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

class PostRepository(private val client: OkHttpClient) {

    suspend fun fetchFeed(forceNetwork: Boolean = false): List<Post> =
        fetchList(HOME_URL, forceNetwork)

    suspend fun fetchTag(url: String, forceNetwork: Boolean = false): List<Post> =
        fetchList(url, forceNetwork)

    suspend fun fetchArticle(url: String): ArticlePage? =
        withContext(Dispatchers.IO) {
            try {
                ArticlePage.parse(request(url, false), url)
            } catch (e: Exception) {
                null
            }
        }

    private suspend fun fetchList(url: String, forceNetwork: Boolean): List<Post> =
        withContext(Dispatchers.IO) {
            val homePosts = HomeParser.parse(request(url, forceNetwork))
            val rssPosts = try {
                RssParser.parse(request(RSS_URL, forceNetwork))
            } catch (e: Exception) {
                emptyList()
            }
            merge(homePosts, rssPosts)
        }

    private fun request(url: String, forceNetwork: Boolean): String {
        val builder = Request.Builder().url(url)
        if (forceNetwork) {
            builder.header("Cache-Control", "no-cache")
        } else {
            builder.cacheControl(CacheControl.Builder().maxStale(7, TimeUnit.DAYS).build())
        }
        val response = client.newCall(builder.build()).execute()
        response.use {
            if (!it.isSuccessful) throw IOException("HTTP ${it.code}")
            return it.body?.string() ?: throw IOException("Respuesta vacía")
        }
    }

    private fun merge(homePosts: List<Post>, rssPosts: List<Post>): List<Post> {
        val rssIndex = rssPosts.associateBy { Urls.normalize(it.url) }
        val seen = HashSet<String>()
        val merged = ArrayList<Post>(homePosts.size + rssPosts.size)

        homePosts.forEach { post ->
            val key = Urls.normalize(post.url)
            if (key in seen) return@forEach
            val rss = rssIndex[key] ?: return@forEach
            seen.add(key)
            merged.add(
                post.copy(
                    publishedAt = rss.publishedAt,
                    bodyHtml = rss.bodyHtml,
                    summary = post.summary.ifBlank { rss.summary },
                    author = if (post.author.isBlank() || post.author == DEFAULT_AUTHOR) {
                        rss.author
                    } else {
                        post.author
                    },
                    imageUrl = post.imageUrl ?: rss.imageUrl,
                    tags = if (post.tags.isEmpty()) rss.tags else post.tags
                )
            )
        }

        homePosts.forEach { post ->
            val key = Urls.normalize(post.url)
            if (!seen.add(key)) return@forEach
            merged.add(post)
        }

        rssPosts.forEach { post ->
            val key = Urls.normalize(post.url)
            if (!seen.add(key)) return@forEach
            merged.add(post.copy(kicker = post.tags.firstOrNull()?.name.orEmpty()))
        }

        return merged
    }

    companion object {
        const val HOME_URL = "https://www.laizquierdadiario.com/spip.php?page=sommaire"
        const val RSS_URL = "https://www.laizquierdadiario.com/spip.php?page=backend"
        private const val DEFAULT_AUTHOR = "La Izquierda Diario"
        private var shared: OkHttpClient? = null

        fun sharedClient(context: Context): OkHttpClient {
            shared?.let { return it }
            synchronized(this) {
                shared?.let { return it }
                return createClient(context.applicationContext.cacheDir).also { shared = it }
            }
        }

        fun createClient(cacheDir: File): OkHttpClient {
            val cache = Cache(File(cacheDir, "http_cache"), 32L * 1024L * 1024L)
            val agent = Interceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .header("User-Agent", "LaIzquierdaDiarioFeed/1.0 (Android)")
                        .build()
                )
            }
            return OkHttpClient.Builder()
                .cache(cache)
                .addInterceptor(agent)
                .connectTimeout(25, TimeUnit.SECONDS)
                .readTimeout(25, TimeUnit.SECONDS)
                .build()
        }
    }
}
