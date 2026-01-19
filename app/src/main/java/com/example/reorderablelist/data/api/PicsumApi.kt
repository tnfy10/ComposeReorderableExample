package com.example.reorderablelist.data.api

import com.example.reorderablelist.data.model.PicsumImage
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Retrofit API interface for Picsum Photos
 */
interface PicsumApi {
    
    @GET("v2/list")
    suspend fun getImages(
        @Query("page") page: Int,
        @Query("limit") limit: Int = 20
    ): List<PicsumImage>
}
