package com.example.reorderablelist.data.repository

import android.util.Log
import com.example.reorderablelist.data.model.PicsumImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Dummy repository for syncing order changes to server In production, this would make actual API
 * calls
 */
class OrderSyncRepository {

    companion object {
        private const val TAG = "OrderSyncRepository"
    }

    /**
     * Simulates syncing the reordered list to the server
     * @param images The new order of images
     * @return Result indicating success or failure
     */
    suspend fun syncOrder(images: List<PicsumImage>): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Syncing order to server...")
            Log.d(TAG, "New order: ${images.map { it.id }}")

            // Simulate network delay (300ms - 800ms)
            delay((300..800).random().toLong())

            // Simulate occasional failure (10% chance)
            if ((1..10).random() == 1) {
                Log.e(TAG, "Sync failed (simulated)")
                Result.failure(Exception("Server sync failed. Please try again."))
            } else {
                Log.d(TAG, "Sync successful!")
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Sync error: ${e.message}")
            Result.failure(e)
        }
    }
}
