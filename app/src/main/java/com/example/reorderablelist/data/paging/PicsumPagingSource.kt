package com.example.reorderablelist.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.example.reorderablelist.data.api.PicsumApi
import com.example.reorderablelist.data.model.PicsumImage

/** PagingSource for loading Picsum images with pagination */
class PicsumPagingSource(private val api: PicsumApi) : PagingSource<Int, PicsumImage>() {

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, PicsumImage> {
        return try {
            val page = params.key ?: 1
            val response = api.getImages(page = page, limit = params.loadSize)

            LoadResult.Page(
                data = response,
                prevKey = if (page == 1) null else page - 1,
                nextKey = if (response.isEmpty()) null else page + 1
            )
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }

    override fun getRefreshKey(state: PagingState<Int, PicsumImage>): Int? {
        return state.anchorPosition?.let { anchorPosition ->
            state.closestPageToPosition(anchorPosition)?.prevKey?.plus(1)
                ?: state.closestPageToPosition(anchorPosition)?.nextKey?.minus(1)
        }
    }
}
