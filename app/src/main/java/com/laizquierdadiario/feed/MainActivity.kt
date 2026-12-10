package com.laizquierdadiario.feed

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.laizquierdadiario.feed.ui.ArticleScreen
import com.laizquierdadiario.feed.ui.FeedScreen
import com.laizquierdadiario.feed.ui.FeedViewModel
import com.laizquierdadiario.feed.ui.TagFeedScreen
import com.laizquierdadiario.feed.ui.theme.AppTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val feedViewModel: FeedViewModel = viewModel()
            val state by feedViewModel.state.collectAsState()
            val tagState by feedViewModel.tagState.collectAsState()
            val isDark = isSystemInDarkTheme()
            var openUrl by rememberSaveable { mutableStateOf<String?>(null) }
            val openPost = state.posts.firstOrNull { it.url == openUrl }
                ?: tagState.posts.firstOrNull { it.url == openUrl }
            val feedListState = rememberLazyListState()
            val tagListState = rememberLazyListState()

            BackHandler(enabled = openUrl == null) {
                feedViewModel.closeTag()
            }

            AppTheme(darkTheme = isDark) {
                when {
                    openPost != null -> ArticleScreen(
                        post = openPost,
                        isDark = isDark,
                        onBack = { openUrl = null },
                        onTagClick = { tag ->
                            openUrl = null
                            feedViewModel.openTag(tag)
                        }
                    )

                    tagState.tag != null -> TagFeedScreen(
                        state = tagState,
                        listState = tagListState,
                        onRefresh = feedViewModel::refreshTag,
                        onBack = feedViewModel::closeTag,
                        onOpen = { post -> openUrl = post.url },
                        onTagClick = { tag -> feedViewModel.openTag(tag) }
                    )

                    else -> FeedScreen(
                        state = state,
                        listState = feedListState,
                        onRefresh = feedViewModel::refresh,
                        onOpen = { post -> openUrl = post.url },
                        onTagClick = { tag -> feedViewModel.openTag(tag) }
                    )
                }
            }
        }
    }
}
