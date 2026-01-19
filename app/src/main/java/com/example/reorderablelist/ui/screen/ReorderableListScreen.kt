package com.example.reorderablelist.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.example.reorderablelist.data.model.PicsumImage
import com.example.reorderablelist.ui.components.ImageItemRow
import com.example.reorderablelist.viewmodel.ReorderableListViewModel
import com.example.reorderablelist.viewmodel.SyncStatus
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReorderableListScreen(viewModel: ReorderableListViewModel = viewModel()) {
    val pagingItems = viewModel.pagingDataFlow.collectAsLazyPagingItems()
    val localItems by viewModel.localItems.collectAsState()
    val isReorderMode by viewModel.isReorderMode.collectAsState()
    val syncStatus by viewModel.syncStatus.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    // Update local cache when paging items change
    LaunchedEffect(pagingItems.itemCount) {
        if (!isReorderMode && pagingItems.itemCount > 0) {
            val items = (0 until pagingItems.itemCount).mapNotNull { pagingItems[it] }
            viewModel.onItemsLoaded(items)
        }
    }

    // Show snackbar for sync status
    LaunchedEffect(syncStatus) {
        when (syncStatus) {
            is SyncStatus.Success -> {
                snackbarHostState.showSnackbar("Order synced successfully!")
            }

            is SyncStatus.Error -> {
                snackbarHostState.showSnackbar((syncStatus as SyncStatus.Error).message)
            }

            else -> {}
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Reorderable List")
                        if (isReorderMode) {
                            Text(
                                text = "Reorder mode - drag to arrange",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                actions = {
                    if (isReorderMode) {
                        IconButton(onClick = { viewModel.resetToOriginalOrder() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset order")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            )
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = isReorderMode && syncStatus != SyncStatus.Syncing,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it }
            ) {
                FloatingActionButton(
                    onClick = { viewModel.syncOrderToServer() },
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ) {
                    when (syncStatus) {
                        is SyncStatus.Syncing ->
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )

                        is SyncStatus.Success ->
                            Icon(Icons.Default.Check, contentDescription = "Synced")

                        is SyncStatus.Error ->
                            Icon(Icons.Default.Error, contentDescription = "Sync failed")

                        else ->
                            Icon(
                                Icons.Default.CloudSync,
                                contentDescription = "Sync order to server"
                            )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                pagingItems.loadState.refresh is LoadState.Loading && localItems.isEmpty() -> {
                    LoadingView()
                }

                pagingItems.loadState.refresh is LoadState.Error && localItems.isEmpty() -> {
                    ErrorView(
                        message =
                            (pagingItems.loadState.refresh as LoadState.Error).error.message
                                ?: "Unknown error",
                        onRetry = { pagingItems.retry() }
                    )
                }

                else -> {
                    // Always use the same unified list content to prevent UI switching
                    UnifiedListContent(
                        items = localItems.distinctBy { it.id },
                        isLoadingMore = pagingItems.loadState.append is LoadState.Loading,
                        hasLoadError = pagingItems.loadState.append is LoadState.Error,
                        onMove = { from, to -> viewModel.moveItem(from, to) },
                        onRetry = { pagingItems.retry() }
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingView() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = "Loading images...", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ErrorView(message: String, onRetry: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Default.Error,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onRetry) { Text("Retry") }
        }
    }
}

@Composable
private fun UnifiedListContent(
    items: List<PicsumImage>,
    isLoadingMore: Boolean,
    hasLoadError: Boolean,
    onMove: (Int, Int) -> Unit,
    onRetry: () -> Unit
) {
    val lazyListState = rememberLazyListState()
    val reorderableLazyListState =
        rememberReorderableLazyListState(lazyListState) { from, to ->
            onMove(from.index, to.index)
        }

    LazyColumn(
        state = lazyListState,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(items, key = { it.id }) { image ->
            ReorderableItem(reorderableLazyListState, key = image.id) { isDragging ->
                ImageItemRow(image = image, isDragging = isDragging)
            }
        }

        // Loading indicator at the bottom
        if (isLoadingMore) {
            item(key = "loading_indicator") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Loading more...")
                }
            }
        }

        // Error at the bottom
        if (hasLoadError) {
            item(key = "error_indicator") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Error loading more", color = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = onRetry) { Text("Retry") }
                }
            }
        }
    }
}
