@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.atuy.scomb.ui.features

import android.graphics.Bitmap
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.atuy.scomb.R
import com.atuy.scomb.data.repository.BulletinItem
import com.atuy.scomb.ui.viewmodel.BulletinFilter
import com.atuy.scomb.ui.viewmodel.BulletinViewModel
import kotlinx.coroutines.CancellationException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulletinScreen(onNavigateBack: () -> Unit, viewModel: BulletinViewModel = hiltViewModel()) {
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.screen_bulletin)) },
            navigationIcon = {
                IconButton(onClick = onNavigateBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る")
                }
            },
            actions = {
                IconButton(onClick = viewModel::refresh) { Icon(Icons.Default.Refresh, contentDescription = "更新") }
            }
        )
    }) { padding ->
        BulletinContent(
            viewModel = viewModel,
            modifier = Modifier.fillMaxSize().padding(padding)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulletinContent(
    viewModel: BulletinViewModel = hiltViewModel(),
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var openedId by remember { mutableStateOf<String?>(null) }

    Column(modifier.fillMaxSize()) {
        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::setQuery,
            label = { Text(stringResource(R.string.search)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
        )
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BulletinFilter.entries.forEach { filter ->
                FilterChip(selected = state.filter == filter, onClick = { viewModel.setFilter(filter) }, label = {
                    Text(when (filter) {
                        BulletinFilter.ALL -> "すべて"
                        BulletinFilter.NEW -> "新着"
                        BulletinFilter.LIKED -> "お気に入り"
                    })
                })
            }
        }
        when {
            state.isLoading && state.items.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                LoadingIndicator()
            }
            state.error != null && state.items.isEmpty() -> ErrorState(state.error.orEmpty(), viewModel::refresh)
            else -> PullToRefreshBox(isRefreshing = state.isLoading, onRefresh = viewModel::refresh, modifier = Modifier.weight(1f)) {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.error?.let { error -> item { Text(error, color = MaterialTheme.colorScheme.error) } }
                    if (state.visibleItems.isEmpty()) item { Text("掲示物がありません") }
                    items(state.visibleItems, key = { it.bulletin.id }) { item ->
                        BulletinCard(item, viewModel, onOpen = {
                            openedId = item.bulletin.id
                            viewModel.markRead(item.bulletin.id)
                        })
                    }
                }
            }
        }
    }
    state.items.firstOrNull { it.bulletin.id == openedId }?.let { item ->
        BulletinDetail(item, viewModel, onDismiss = { openedId = null })
    }
}

@Composable
private fun BulletinCard(item: BulletinItem, viewModel: BulletinViewModel, onOpen: () -> Unit) {
    val value = item.bulletin
    val cardImage = value.bannerImageIdentifier ?: value.bodyImageIdentifier ?: value.imageIdentifier
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BulletinPoster(cardImage, viewModel, Modifier.fillMaxWidth().heightIn(max = 180.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!item.state.isRead) {
                            Text("新着", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        value.category?.let { category ->
                            Box(
                                modifier = Modifier
                                    .background(
                                        MaterialTheme.colorScheme.secondaryContainer,
                                        MaterialTheme.shapes.extraSmall
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                    Text(value.title.ifBlank { "掲示物" }, style = MaterialTheme.typography.titleMedium)
                    value.date?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    value.description?.let { Text(it, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                }
                LikeButton(item, viewModel)
            }
        }
    }
}

@Composable
private fun LikeButton(item: BulletinItem, viewModel: BulletinViewModel) {
    IconButton(onClick = { viewModel.toggleLike(item.bulletin.id) }) {
        Icon(
            if (item.state.isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            contentDescription = if (item.state.isLiked) "お気に入りから削除" else "お気に入りに追加"
        )
    }
}

@Composable
private fun BulletinDetail(item: BulletinItem, viewModel: BulletinViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val value = item.bulletin
    val detailImage = value.bodyImageIdentifier ?: value.bannerImageIdentifier ?: value.imageIdentifier
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(value.title.ifBlank { "掲示物" }) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BulletinPoster(detailImage, viewModel, Modifier.fillMaxWidth().heightIn(max = 480.dp))
                value.category?.let {
                    Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                value.date?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                value.description?.let { Text(it) }
                value.links.forEach { link ->
                    TextButton(onClick = {
                        runCatching { CustomTabsIntent.Builder().build().launchUrl(context, link.url.toUri()) }
                    }) { Text(link.title) }
                }
            }
        },
        dismissButton = { LikeButton(item, viewModel) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("閉じる") } }
    )
}

@Composable
private fun BulletinPoster(identifier: String?, viewModel: BulletinViewModel, modifier: Modifier) {
    if (identifier.isNullOrBlank()) return
    val result by produceState<Result<Bitmap?>?>(null, identifier) {
        value = try {
            Result.success(viewModel.loadImage(identifier))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Result.failure(e)
        }
    }
    val bitmap = result?.getOrNull()
    when {
        bitmap != null -> Image(bitmap.asImageBitmap(), contentDescription = "掲示画像", modifier = modifier, contentScale = ContentScale.Fit)
        result == null -> Box(Modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) { LoadingIndicator() }
        else -> Text("画像を取得できませんでした", style = MaterialTheme.typography.bodySmall)
    }
}
