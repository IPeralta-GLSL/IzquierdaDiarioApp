package com.laizquierdadiario.feed.data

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

    suspend fun fetchPosts(forceNetwork: Boolean = false): List<Post> =
        withContext(Dispatchers.IO) {
            val builder = Request.Builder().url(FEED_URL)
            if (forceNetwork) {
                builder.header("Cache-Control", "no-cache")
            } else {
                builder.cacheControl(
                    CacheControl.Builder().maxStale(7, TimeUnit.DAYS).build()
                )
            }
            val response = client.newCall(builder.build()).execute()
            response.use {
                if (!it.isSuccessful) throw IOException("HTTP ${it.code}")
                val payload = it.body?.string() ?: throw IOException("Respuesta vacía")
                RssParser.parse(payload)
            }
        }

    companion object {
        const val FEED_URL = "https://www.laizquierdadiario.com/spip.php?page=backend"

        fun createClient(cacheDir: File): OkHttpClient {
            val cache = Cache(File(cacheDir, "http_cache"), 24L * 1024L * 1024L)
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
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .build()
        }
    }
}
