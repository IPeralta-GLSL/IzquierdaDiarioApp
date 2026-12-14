package com.laizquierdadiario.feed.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.laizquierdadiario.feed.data.ArticlePage
import com.laizquierdadiario.feed.data.Post
import com.laizquierdadiario.feed.data.PostRepository
import com.laizquierdadiario.feed.data.RssParser
import com.laizquierdadiario.feed.data.Tag
import com.laizquierdadiario.feed.data.Urls
import com.laizquierdadiario.feed.util.openInBrowser
import com.laizquierdadiario.feed.util.sharePost

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleScreen(
    post: Post,
    isDark: Boolean,
    onBack: () -> Unit,
    onTagClick: (Tag) -> Unit,
    onOpenPost: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = remember { PostRepository(PostRepository.sharedClient(context)) }
    var page by remember(post) { mutableStateOf<ArticlePage?>(null) }
    var fetchDone by remember(post) { mutableStateOf(false) }

    LaunchedEffect(post.url) {
        val fetched = repository.fetchArticle(post.url)
        if (fetched != null) {
            val key = enrichmentKey(fetched, post)
            if (key.isNotEmpty() && key != enrichmentKey(page, post)) {
                page = fetched
            }
        }
        fetchDone = true
        if (post.title.isBlank() && post.bodyHtml.isBlank() &&
            fetched != null && fetched.title.isBlank() && fetched.bodyHtml.isBlank()
        ) {
            openInBrowser(context, post.url)
            onBack()
        }
    }

    val pageKey = enrichmentKey(page, post)
    val html = remember(post, isDark, page) { buildArticleHtml(post, isDark, page) }
    val background = if (isDark) 0xFF0B0B0C.toInt() else 0xFFFFFFFF.toInt()
    val renderKey = "${post.url}|$isDark|$pageKey"
    val currentTagClick by rememberUpdatedState(onTagClick)
    val tagIndex = remember(post) {
        post.tags.filter { it.url.isNotBlank() }.associateBy { Urls.normalize(it.url) }
    }
    val showLoading = post.title.isBlank() && post.bodyHtml.isBlank() && !fetchDone

    BackHandler { onBack() }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        sharePost(
                            context,
                            post.copy(title = post.title.ifBlank { page?.title.orEmpty() })
                        )
                    }) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Compartir",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    IconButton(onClick = { openInBrowser(context, post.url) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Abrir en el navegador",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (showLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            key(post.url) {
                AndroidView(
                    factory = { ctx ->
                        createWebView(
                            context = ctx,
                            background = background,
                            tagIndex = tagIndex,
                            onTag = { tag -> currentTagClick(tag) },
                            onOpenPost = { url -> onOpenPost(url) },
                            currentUrl = post.url
                        )
                    },
                    update = { view ->
                        if (view.tag != renderKey) {
                            view.tag = renderKey
                            view.setBackgroundColor(background)
                            view.loadDataWithBaseURL(
                                RssParser.BASE_URL,
                                html,
                                "text/html",
                                "UTF-8",
                                null
                            )
                        }
                    },
                    onRelease = { view -> view.destroy() },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                )
            }
        }
    }
}

private fun enrichmentKey(page: ArticlePage?, post: Post): String {
    if (page == null) return ""
    return listOfNotNull(
        page.authorAvatar,
        page.bodyHtml.takeIf { it.isNotBlank() && post.bodyHtml.isBlank() },
        page.publishedAt.takeIf { it > 0L && post.publishedAt <= 0L },
        page.title.takeIf { it.isNotBlank() && post.title.isBlank() },
        page.kicker.takeIf { it.isNotBlank() && post.kicker.isBlank() },
        page.summary.takeIf { it.isNotBlank() && post.summary.isBlank() },
        page.author.takeIf { it.isNotBlank() && post.author.isBlank() }
    ).joinToString("|")
}

@SuppressLint("SetJavaScriptEnabled")
private fun createWebView(
    context: android.content.Context,
    background: Int,
    tagIndex: Map<String, Tag>,
    currentUrl: String,
    onTag: (Tag) -> Unit,
    onOpenPost: (String) -> Unit
): WebView {
    return WebView(context).apply {
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        setBackgroundColor(background)
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.loadWithOverviewMode = true
        settings.useWideViewPort = true
        settings.textZoom = 100
        settings.setSupportZoom(true)
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
        isHorizontalScrollBarEnabled = false
        addJavascriptInterface(TagBridge(onTag), "AndroidBridge")
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val uri = request?.url ?: return true
                val matched = tagIndex[Urls.normalize(uri.toString())]
                if (matched != null) {
                    onTag(matched)
                    return true
                }
                val scheme = uri.scheme?.lowercase()
                if (scheme == "http" || scheme == "https") {
                    val host = uri.host?.lowercase().orEmpty()
                    val isSite = host == "www.laizquierdadiario.com" || host == "laizquierdadiario.com"
                    if (isSite) {
                        val path = uri.path.orEmpty()
                        val isSelf = Urls.normalize(uri.toString()) == Urls.normalize(currentUrl)
                        val isBackend = path.startsWith("/spip.php") || path.isEmpty() || path == "/"
                        if (!isSelf && !isBackend) {
                            onOpenPost(uri.toString())
                            return true
                        }
                    }
                }
                return try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    true
                } catch (e: Exception) {
                    true
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                view?.evaluateJavascript(TAG_HOOK_SCRIPT, null)
            }
        }
    }
}

private class TagBridge(private val onTag: (Tag) -> Unit) {

    @JavascriptInterface
    fun onTag(url: String, name: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isEmpty()) return
        val cleanName = name.replace(Regex("\\s+"), " ").trim()
        Handler(Looper.getMainLooper()).post {
            onTag(Tag(name = cleanName.ifEmpty { "Etiqueta" }, url = cleanUrl))
        }
    }
}

private val TAG_HOOK_SCRIPT = """
(function(){
  if (window.__lidTagHook) return;
  window.__lidTagHook = true;
  document.addEventListener('click', function(e){
    var el = e.target;
    while (el && el.nodeType === 1 && el.tagName !== 'A') { el = el.parentNode; }
    if (!el || el.nodeType !== 1) { return; }
    var rel = (el.getAttribute('rel') || '').toLowerCase();
    if (rel.indexOf('tag') === -1) { return; }
    e.preventDefault();
    e.stopPropagation();
    if (window.AndroidBridge) { AndroidBridge.onTag(el.href, el.textContent || ''); }
  }, true);
})();
"""

private fun buildArticleHtml(post: Post, isDark: Boolean, page: ArticlePage?): String {
    val body = withSocialScripts(themeTweets(upgradeImages(embedVideos(articleBody(post, page))), isDark))
    val instagramDarkCss = if (isDark) {
        "iframe[src*=\"instagram.com\"] { filter: invert(0.92) hue-rotate(180deg); border-radius: 8px; background: #111114; }"
    } else {
        ""
    }
    val background = if (isDark) "#0b0b0c" else "#ffffff"
    val foreground = if (isDark) "#d7dadc" else "#1a1a1b"
    val muted = if (isDark) "#818384" else "#7c7c7c"
    val link = if (isDark) "#c75570" else "#a1344e"
    val divider = if (isDark) "#2a2a2c" else "#e8e8e9"
    val quoteBackground = if (isDark) "#1a1a1b" else "#f4f4f5"
    val kickerText = post.kicker.ifBlank { page?.kicker.orEmpty() }
    val titleText = post.title.ifBlank { page?.title.orEmpty() }
    val kicker = if (kickerText.isNotBlank()) {
        """<div class="kicker">${escapeHtml(kickerText)}</div>"""
    } else {
        ""
    }
    val title = if (titleText.isNotBlank()) {
        """<div class="article-title">${escapeHtml(titleText)}</div>"""
    } else {
        ""
    }
    val meta = buildMeta(post, page)

    return """
        <!DOCTYPE html>
        <html>
        <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=2">
        <base href="${RssParser.BASE_URL}">
        <style>
        * { box-sizing: border-box; }
        html, body { margin: 0; padding: 0; }
        body {
            background: $background;
            color: $foreground;
            font-family: -apple-system, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
            font-size: 17px;
            line-height: 1.65;
            padding: 16px 16px 56px;
            word-wrap: break-word;
        }
        h1, h2, h3, h4 { line-height: 1.3; margin: 20px 0 12px; }
        p { margin: 0 0 16px; }
        a { color: $link; text-decoration: none; }
        img { max-width: 100%; height: auto; border-radius: 8px; margin: 8px 0; }
        .kicker {
            color: $link;
            font-size: 13px;
            font-weight: 700;
            text-transform: uppercase;
            letter-spacing: 0.4px;
            margin: 0 0 8px;
        }
        .article-title {
            color: $link;
            font-size: 25px;
            line-height: 1.25;
            font-weight: 700;
            margin: 0 0 16px;
        }
        .meta {
            display: flex;
            align-items: center;
            gap: 10px;
            margin: 0 0 20px;
        }
        .meta .avatar {
            width: 44px;
            height: 44px;
            min-width: 44px;
            border-radius: 50%;
            object-fit: cover;
            margin: 0;
        }
        .meta .meta-author {
            color: $foreground;
            font-size: 14px;
            font-weight: 600;
            line-height: 1.3;
        }
        .meta .meta-date {
            color: $muted;
            font-size: 13px;
            line-height: 1.4;
        }
        .cover { width: 100%; margin: 0 0 16px; }
        .video-link { display: block; position: relative; margin: 0 0 16px; }
        .video-thumb {
            display: block;
            position: relative;
            width: 100%;
            padding-top: 56.25%;
            background: #000000;
            border-radius: 8px;
            overflow: hidden;
        }
        .video-thumb img {
            position: absolute;
            top: 0;
            left: 0;
            width: 100%;
            height: 100%;
            object-fit: cover;
            margin: 0;
            border-radius: 0;
        }
        .video-play {
            position: absolute;
            top: 50%;
            left: 50%;
            transform: translate(-50%, -50%);
            width: 68px;
            height: 46px;
            background: rgba(0, 0, 0, 0.7);
            border-radius: 10px;
        }
        .video-play::after {
            content: "";
            position: absolute;
            top: 50%;
            left: 54%;
            transform: translate(-50%, -50%);
            border-style: solid;
            border-width: 10px 0 10px 16px;
            border-color: transparent transparent transparent #ffffff;
        }
        .rss_chapo { font-size: 19px; font-weight: 600; margin-bottom: 18px; }
        .rss_texte p { margin-bottom: 16px; }
        .spip_logo, .spip_logo_right, .spip_logo_left {
            display: block; float: none; margin: 0 0 18px; width: 100%;
        }
        .spip_logo img { width: 100%; }
        blockquote {
            margin: 0 0 16px;
            padding: 10px 14px;
            background: $quoteBackground;
            border-left: 3px solid $link;
            border-radius: 0 8px 8px 0;
            color: $muted;
        }
        pre, code {
            background: $quoteBackground;
            border-radius: 6px;
            padding: 2px 6px;
            font-size: 15px;
        }
        pre { padding: 12px; overflow-x: auto; }
        table { border-collapse: collapse; max-width: 100%; margin: 0 0 16px; }
        th, td { border: 1px solid $divider; padding: 6px 8px; }
        hr { border: none; border-top: 1px solid $divider; margin: 24px 0; }
        ul, ol { padding-left: 22px; margin: 0 0 16px; }
        li { margin-bottom: 6px; }
        figure { margin: 0 0 16px; }
        figcaption { color: $muted; font-size: 13px; margin-top: 6px; }
        .spip_signature, .signature, .note, .date {
            color: $muted; font-size: 14px;
        }
        iframe { max-width: 100%; width: 100%; height: 250px; border: none; border-radius: 8px; }
        $instagramDarkCss
        </style>
        </head>
        <body>
        $kicker
        $title
        $meta
        $body
        </body>
        </html>
    """.trimIndent()
}

private fun buildMeta(post: Post, page: ArticlePage?): String {
    val avatarUrl = page?.authorAvatar.orEmpty()
    val author = post.author.trim().ifBlank { page?.author.orEmpty().trim() }
    val publishedAt = if (post.publishedAt > 0L) post.publishedAt else page?.publishedAt ?: 0L
    val date = formatDate(publishedAt)
    if (avatarUrl.isEmpty() && author.isEmpty() && date.isEmpty()) return ""
    return buildString {
        append("""<div class="meta">""")
        if (avatarUrl.isNotEmpty()) {
            append(
                """<img class="avatar" src="${escapeHtml(avatarUrl)}" alt="" """ +
                    """onerror="this.style.display='none'">"""
            )
        }
        append("""<div class="meta-text">""")
        if (author.isNotEmpty()) {
            append("""<div class="meta-author">${escapeHtml(author)}</div>""")
        }
        if (date.isNotEmpty()) {
            append("""<div class="meta-date">${escapeHtml(date)}</div>""")
        }
        append("</div></div>")
    }
}

private val iframePattern = Regex(
    "(?is)<iframe\\b[^>]*?src\\s*=\\s*[\"']([^\"']+)[\"'][^>]*?>\\s*</iframe>"
)
private val anchorPattern = Regex(
    "(?is)<a\\b[^>]*?href\\s*=\\s*[\"'](https?://[^\"']+)[\"'][^>]*?>[\\s\\S]*?</a>"
)
private val youtubeIdPatterns = listOf(
    Regex("youtube\\.com/embed/([A-Za-z0-9_-]+)"),
    Regex("youtube\\.com/live/([A-Za-z0-9_-]+)"),
    Regex("youtube\\.com/shorts/([A-Za-z0-9_-]+)"),
    Regex("youtube\\.com/watch\\?[^\"']*?v=([A-Za-z0-9_-]+)"),
    Regex("youtu\\.be/([A-Za-z0-9_-]+)")
)

private fun embedVideos(html: String): String {
    val withLinks = anchorPattern.replace(html) { match ->
        val id = youtubeId(match.groupValues[1])
        if (id != null) videoCard(id) else match.value
    }
    return iframePattern.replace(withLinks) { match ->
        val id = youtubeId(match.groupValues[1])
        if (id != null) videoCard(id) else match.value
    }
}

private fun youtubeId(url: String): String? {
    for (pattern in youtubeIdPatterns) {
        val match = pattern.find(url) ?: continue
        val id = match.groupValues[1]
        if (id.isNotEmpty()) return id
    }
    return null
}

private fun videoCard(id: String): String =
    """
    <a class="video-link" href="https://www.youtube.com/watch?v=$id">
    <span class="video-thumb">
    <img src="https://i.ytimg.com/vi/$id/maxresdefault.jpg" alt="YouTube" onerror="this.onerror=function(){this.style.display='none'};this.src='https://i.ytimg.com/vi/$id/hqdefault.jpg'">
    <span class="video-play"></span>
    </span>
    </a>
    """.trimIndent()

private val tweetPattern = Regex("<blockquote\\b[^>]*twitter-tweet[^>]*>", RegexOption.IGNORE_CASE)
private val dataThemePattern = Regex("\\sdata-theme\\s*=\\s*[\"'][^\"']*[\"']", RegexOption.IGNORE_CASE)

private fun themeTweets(html: String, isDark: Boolean): String {
    val theme = if (isDark) "dark" else "light"
    return tweetPattern.replace(html) { match ->
        val cleaned = dataThemePattern.replace(match.value, "")
        cleaned.dropLast(1) + " data-theme=\"$theme\">"
    }
}

private fun withSocialScripts(html: String): String {
    val sb = StringBuilder(html)
    if (html.contains("twitter-tweet") && !html.contains("widgets.js")) {
        sb.append("""<script async src="https://platform.twitter.com/widgets.js" charset="utf-8"></script>""")
    }
    if (html.contains("instagram") && !html.contains("embed.js")) {
        sb.append("""<script async src="https://www.instagram.com/embed.js"></script>""")
    }
    return sb.toString()
}

private val imgSrcPattern = Regex("(<img[^>]*src\\s*=\\s*[\"'])([^\"']+)([\"'])", RegexOption.IGNORE_CASE)

private fun upgradeImages(html: String): String =
    imgSrcPattern.replace(html) { match ->
        val original = match.groupValues[2]
        val hi = Urls.hiRes(original) ?: return@replace match.value
        val jsSafe = original.replace("\\", "\\\\").replace("'", "\\'")
        match.groupValues[1] + hi + match.groupValues[3] +
            " onerror=\"this.onerror=null;this.src='$jsSafe'\""
    }

private fun articleBody(post: Post, page: ArticlePage?): String {
    if (post.bodyHtml.isNotBlank()) return post.bodyHtml
    val fetched = page?.bodyHtml
    if (!fetched.isNullOrBlank()) return fetched
    return fallbackBody(post, page)
}

private fun fallbackBody(post: Post, page: ArticlePage?): String = buildString {
    val imageUrl = post.imageUrl
    if (!imageUrl.isNullOrBlank()) {
        append("""<img class="cover" src="${escapeHtml(imageUrl)}" alt="">""")
    }
    val summary = post.summary.ifBlank { page?.summary.orEmpty() }
    if (summary.isNotBlank()) {
        append("<p>${escapeHtml(summary)}</p>")
    } else {
        append("""<p><a href="${escapeHtml(post.url)}">Ver nota completa en el navegador</a></p>""")
    }
}

private fun formatDate(publishedAt: Long): String {
    if (publishedAt <= 0L) return ""
    val format = java.text.SimpleDateFormat("dd 'de' MMMM 'de' yyyy, HH:mm", java.util.Locale("es", "ES"))
    return format.format(java.util.Date(publishedAt))
}

private fun escapeHtml(value: String): String = value
    .replace("&", "&amp;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")
    .replace("\"", "&quot;")
