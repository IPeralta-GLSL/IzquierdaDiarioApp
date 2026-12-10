package com.laizquierdadiario.feed.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.laizquierdadiario.feed.R
import com.laizquierdadiario.feed.data.Post
import com.laizquierdadiario.feed.data.PostKind
import com.laizquierdadiario.feed.data.Tag

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    state: FeedUiState,
    listState: LazyListState,
    onOpenSettings: () -> Unit,
    onRefresh: () -> Unit,
    onOpen: (Post) -> Unit,
    onTagClick: (Tag) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val searchProgress by animateFloatAsState(
        targetValue = if (searching) 1f else 0f,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "search_progress"
    )

    fun closeSearch() {
        searching = false
        query = ""
        focusManager.clearFocus()
    }

    LaunchedEffect(searching) {
        if (searching) focusRequester.requestFocus()
    }

    BackHandler(enabled = searching) {
        closeSearch()
    }

    val visiblePosts = remember(query, state.posts) {
        val needle = query.trim()
        val base = if (needle.isEmpty()) {
            state.posts
        } else {
            state.posts.filter { post ->
                post.title.contains(needle, ignoreCase = true) ||
                    post.kicker.contains(needle, ignoreCase = true) ||
                    post.author.contains(needle, ignoreCase = true) ||
                    post.summary.contains(needle, ignoreCase = true) ||
                    post.tags.any { it.name.contains(needle, ignoreCase = true) }
            }
        }
        base.sortedBy { it.kind.order }
    }

    val barThresholdPx = with(LocalDensity.current) { 140.dp.toPx() }
    val barProgress by remember(barThresholdPx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (listState.firstVisibleItemScrollOffset / barThresholdPx).coerceIn(0f, 1f)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            when {
                state.loading && state.posts.isEmpty() -> LoadingState()

                state.error != null && state.posts.isEmpty() -> ErrorState(
                    message = state.error,
                    onRetry = onRefresh
                )

                visiblePosts.isEmpty() -> EmptyState(
                    message = if (query.isBlank()) {
                        "No hay noticias por ahora."
                    } else {
                        "Sin resultados para tu búsqueda."
                    }
                )

                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    state = listState,
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    val news = visiblePosts.filter { it.kind == PostKind.NEWS }
                    val columnists = visiblePosts.filter { it.kind == PostKind.COLUMNIST }
                    val multimedia = visiblePosts.filter { it.kind == PostKind.MULTIMEDIA }
                    if (news.isNotEmpty()) {
                        val lead = news.first()
                        item(key = "lead") {
                            LeadStory(
                                post = lead,
                                onClick = { onOpen(lead) },
                                onTagClick = onTagClick
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            SectionHeader(
                                title = "Últimas noticias",
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                        items(news.drop(1), key = { it.id }) { post ->
                            NewsRow(
                                post = post,
                                onClick = { onOpen(post) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                    if (columnists.isNotEmpty()) {
                        item(key = "columnistas") {
                            Spacer(modifier = Modifier.height(24.dp))
                            ColumnistSection(
                                posts = columnists,
                                onOpen = onOpen,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                    if (multimedia.isNotEmpty()) {
                        item(key = "multimedia") {
                            Spacer(modifier = Modifier.height(24.dp))
                            MultimediaSection(
                                posts = multimedia,
                                onOpen = onOpen,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                    if (state.error != null) {
                        item(key = "error") {
                            Text(
                                text = "No se pudieron actualizar las noticias: ${state.error}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(MaterialTheme.colorScheme.background.copy(alpha = barProgress))
        ) {
            TopAppBar(
                title = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        BrandBar(
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer {
                                    translationX = -searchProgress * size.width
                                    alpha = 1f - searchProgress
                                }
                        )
                        if (searching || searchProgress > 0.001f) {
                            SearchField(
                                value = query,
                                onValueChange = { query = it },
                                focusRequester = focusRequester,
                                modifier = Modifier
                                    .matchParentSize()
                                    .graphicsLayer {
                                        translationX =
                                            (1f - searchProgress) * size.width
                                        alpha = searchProgress
                                    }
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = {
                        if (searching) closeSearch() else searching = true
                    }) {
                        Box(modifier = Modifier.size(24.dp)) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = if (searching) null else "Buscar",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier
                                    .matchParentSize()
                                    .graphicsLayer {
                                        alpha = 1f - searchProgress
                                        translationX = -searchProgress * 8f
                                    }
                            )
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = if (searching) "Cerrar búsqueda" else null,
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier
                                    .matchParentSize()
                                    .graphicsLayer {
                                        alpha = searchProgress
                                        translationX = (1f - searchProgress) * 8f
                                    }
                            )
                        }
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Ajustes",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    }
}

@Composable
private fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(start = 14.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = "Buscar en La Izquierda Diario",
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    innerTextField()
                }
            }
        )
        if (value.isNotEmpty()) {
            IconButton(
                onClick = { onValueChange("") },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Limpiar",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun BrandBar(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(R.mipmap.ic_launcher),
            contentDescription = null,
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(7.dp))
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "La Izquierda ",
            fontSize = 19.sp,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Diario",
            fontSize = 19.sp,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun LoadingState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun ErrorState(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "No se pudieron cargar las noticias.",
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        TextButton(onClick = onRetry) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text("Reintentar")
        }
    }
}

@Composable
private fun EmptyState(message: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = message,
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(32.dp)
        )
    }
}
