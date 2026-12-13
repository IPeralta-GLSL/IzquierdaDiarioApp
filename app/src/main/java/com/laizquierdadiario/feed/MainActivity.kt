package com.laizquierdadiario.feed

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.laizquierdadiario.feed.data.Post
import com.laizquierdadiario.feed.data.Urls
import com.laizquierdadiario.feed.ui.ArticleScreen
import com.laizquierdadiario.feed.ui.FeedScreen
import com.laizquierdadiario.feed.ui.FeedViewModel
import com.laizquierdadiario.feed.ui.SettingsScreen
import com.laizquierdadiario.feed.ui.TagFeedScreen
import com.laizquierdadiario.feed.ui.theme.AppTheme
import com.laizquierdadiario.feed.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val feedViewModel: FeedViewModel = viewModel()
            val state by feedViewModel.state.collectAsState()
            val tagState by feedViewModel.tagState.collectAsState()
            val context = LocalContext.current
            val prefs = remember {
                context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
            }
            var themeMode by remember {
                mutableStateOf(
                    ThemeMode.entries.firstOrNull { it.name == prefs.getString("theme_mode", null) }
                        ?: ThemeMode.SYSTEM
                )
            }
            val isDark = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            var articleStack by rememberSaveable { mutableStateOf("") }
            var openSettings by rememberSaveable { mutableStateOf(false) }
            val openUrl = articleStack.substringAfterLast('\n').ifEmpty { null }
            val openPost = openUrl?.let { url ->
                val key = Urls.normalize(url)
                state.posts.firstOrNull { Urls.normalize(it.url) == key }
                    ?: tagState.posts.firstOrNull { Urls.normalize(it.url) == key }
                    ?: Post(
                        id = key,
                        url = url,
                        title = "",
                        kicker = "",
                        summary = "",
                        author = "",
                        imageUrl = null,
                        publishedAt = 0L,
                        tags = emptyList(),
                        bodyHtml = ""
                    )
            }
            val feedListState = rememberLazyListState()
            val tagListState = rememberLazyListState()

            BackHandler(enabled = openUrl == null) {
                if (openSettings) {
                    openSettings = false
                } else {
                    feedViewModel.closeTag()
                }
            }

            AppTheme(darkTheme = isDark) {
                Box(modifier = Modifier.fillMaxSize()) {
                    when {
                    openPost != null -> ArticleScreen(
                        post = openPost,
                        isDark = isDark,
                        onBack = {
                            articleStack =
                                if ('\n' in articleStack) articleStack.substringBeforeLast('\n') else ""
                        },
                        onTagClick = { tag ->
                            articleStack = ""
                            feedViewModel.openTag(tag)
                        },
                        onOpenPost = { url ->
                            if (url != openUrl) {
                                articleStack =
                                    if (articleStack.isEmpty()) url else "$articleStack\n$url"
                            }
                        }
                    )

                    tagState.tag != null -> TagFeedScreen(
                        state = tagState,
                        listState = tagListState,
                        onRefresh = feedViewModel::refreshTag,
                        onBack = feedViewModel::closeTag,
                        onOpen = { post -> articleStack = post.url },
                        onTagClick = { tag -> feedViewModel.openTag(tag) }
                    )

                    else -> FeedScreen(
                        state = state,
                        listState = feedListState,
                        onOpenSettings = { openSettings = true },
                        onRefresh = feedViewModel::refresh,
                        onOpen = { post -> articleStack = post.url },
                        onTagClick = { tag -> feedViewModel.openTag(tag) }
                    )
                    }

                    AnimatedVisibility(
                        visible = openSettings,
                        enter = slideInHorizontally(
                            animationSpec = tween(260),
                            initialOffsetX = { it }
                        ) + fadeIn(animationSpec = tween(260)),
                        exit = slideOutHorizontally(
                            animationSpec = tween(260),
                            targetOffsetX = { it }
                        ) + fadeOut(animationSpec = tween(260)),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        SettingsScreen(
                            themeMode = themeMode,
                            onThemeModeChange = { mode ->
                                themeMode = mode
                                prefs.edit().putString("theme_mode", mode.name).apply()
                            },
                            onBack = { openSettings = false }
                        )
                    }
                }
            }
        }
    }
}
