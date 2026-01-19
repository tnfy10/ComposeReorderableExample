package com.example.reorderablelist.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.reorderablelist.data.api.RetrofitClient
import com.example.reorderablelist.data.model.PicsumImage
import com.example.reorderablelist.data.paging.PicsumPagingSource
import com.example.reorderablelist.data.repository.OrderSyncRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** ViewModel for managing the reorderable image list */
class ReorderableListViewModel : ViewModel() {

    companion object {
        private const val TAG = "ReorderableListViewModel"
        private const val PAGE_SIZE = 20
    }

    private val orderSyncRepository = OrderSyncRepository()

    // Paging data flow from API
    val pagingDataFlow: Flow<PagingData<PicsumImage>> = Pager(
        config = PagingConfig(
            pageSize = PAGE_SIZE,
            enablePlaceholders = false,
            prefetchDistance = 5
        ),
        pagingSourceFactory = { PicsumPagingSource(RetrofitClient.picsumApi) }
    ).flow.cachedIn(viewModelScope)

    // Local cache of loaded items for reordering
    private val _localItems = MutableStateFlow<List<PicsumImage>>(emptyList())
    val localItems: StateFlow<List<PicsumImage>> = _localItems.asStateFlow()

    // Whether we're in reorder mode (using local cache)
    private val _isReorderMode = MutableStateFlow(false)
    val isReorderMode: StateFlow<Boolean> = _isReorderMode.asStateFlow()

    // Sync status
    private val _syncStatus = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    /** Called when paging items are loaded to cache them locally */
    fun onItemsLoaded(items: List<PicsumImage>) {
        if (!_isReorderMode.value) {
            // Use distinctBy to prevent duplicate keys
            _localItems.value = items.distinctBy { it.id }
        }
    }

    /** Move an item from one position to another */
    fun moveItem(fromIndex: Int, toIndex: Int) {
        val currentList = _localItems.value.toMutableList()
        if (fromIndex in currentList.indices && toIndex in currentList.indices) {
            _isReorderMode.value = true
            val item = currentList.removeAt(fromIndex)
            currentList.add(toIndex, item)
            _localItems.value = currentList

            Log.d(TAG, "Moved item from $fromIndex to $toIndex")
        }
    }

    /** Sync the current order to server */
    fun syncOrderToServer() {
        viewModelScope.launch {
            _syncStatus.value = SyncStatus.Syncing

            val result = orderSyncRepository.syncOrder(_localItems.value)

            _syncStatus.value = if (result.isSuccess) {
                SyncStatus.Success
            } else {
                SyncStatus.Error(result.exceptionOrNull()?.message ?: "Unknown error")
            }

            // Reset status after delay
            delay(2000)
            _syncStatus.value = SyncStatus.Idle
        }
    }

    /** Reset to paging mode (discard local reordering) */
    fun resetToOriginalOrder() {
        _isReorderMode.value = false
        _localItems.value = emptyList()
    }
}

sealed class SyncStatus {
    data object Idle : SyncStatus()
    data object Syncing : SyncStatus()
    data object Success : SyncStatus()
    data class Error(val message: String) : SyncStatus()
}
