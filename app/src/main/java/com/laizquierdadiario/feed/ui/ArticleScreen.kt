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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.AndroidView
import com.laizquierdadiario.feed.data.Post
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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val html = remember(post, isDark) { buildArticleHtml(post, isDark) }
    val background = if (isDark) 0xFF0B0B0C.toInt() else 0xFFFFFFFF.toInt()
    val renderKey = "${post.url}|$isDark|${post.bodyHtml.isNotBlank()}"
    var pageTitle by remember(post) { mutableStateOf(post.title) }
    val webViewHolder = remember { mutableStateOf<WebView?>(null) }
    val currentTagClick by rememberUpdatedState(onTagClick)
    val tagIndex = remember(post) {
        post.tags.filter { it.url.isNotBlank() }.associateBy { Urls.normalize(it.url) }
    }

    fun navigateBack() {
        val view = webViewHolder.value
        if (view != null && view.canGoBack()) view.goBack() else onBack()
    }

    BackHandler { navigateBack() }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = pageTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navigateBack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { sharePost(context, post) }) {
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
        AndroidView(
            factory = { ctx ->
                createWebView(
                    context = ctx,
                    background = background,
                    tagIndex = tagIndex,
                    onTag = { tag -> currentTagClick(tag) },
                    onTitle = { title -> if (title.isNotBlank()) pageTitle = title }
                ).also { webViewHolder.value = it }
            },
            update = { view ->
                if (view.tag != renderKey) {
                    view.tag = renderKey
                    view.setBackgroundColor(background)
                    if (post.bodyHtml.isNotBlank()) {
                        view.loadDataWithBaseURL(
                            RssParser.BASE_URL,
                            html,
                            "text/html",
                            "UTF-8",
                            null
                        )
                    } else {
                        view.loadUrl(post.url)
                    }
                }
            },
            onRelease = { view -> view.destroy() },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun createWebView(
    context: android.content.Context,
    background: Int,
    tagIndex: Map<String, Tag>,
    onTag: (Tag) -> Unit,
    onTitle: (String) -> Unit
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
                val scheme = uri.scheme?.lowercase() ?: return true
                if (scheme != "http" && scheme != "https") {
                    return try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                        true
                    } catch (e: Exception) {
                        true
                    }
                }
                val matched = tagIndex[Urls.normalize(uri.toString())]
                if (matched != null) {
                    onTag(matched)
                    return true
                }
                return false
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                view?.title?.trim()?.takeIf { it.isNotEmpty() }?.let(onTitle)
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

private fun buildArticleHtml(post: Post, isDark: Boolean): String {
    val body = if (post.bodyHtml.isNotBlank()) post.bodyHtml else ""
    val background = if (isDark) "#0b0b0c" else "#ffffff"
    val foreground = if (isDark) "#d7dadc" else "#1a1a1b"
    val muted = if (isDark) "#818384" else "#7c7c7c"
    val link = if (isDark) "#c75570" else "#a1344e"
    val divider = if (isDark) "#2a2a2c" else "#e8e8e9"
    val quoteBackground = if (isDark) "#1a1a1b" else "#f4f4f5"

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
        iframe { max-width: 100%; border: none; border-radius: 8px; }
        </style>
        </head>
        <body>
        <div class="date">${escapeHtml(post.author)} Â· ${formatDate(post.publishedAt)}</div>
        $body
        </body>
        </html>
    """.trimIndent()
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
