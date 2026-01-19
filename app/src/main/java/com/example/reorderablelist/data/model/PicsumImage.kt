package com.example.reorderablelist.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Picsum Photos API response model
 * https://picsum.photos/v2/list
 */
@Serializable
data class PicsumImage(
    val id: String,
    val author: String,
    val width: Int,
    val height: Int,
    val url: String,
    @SerialName("download_url")
    val downloadUrl: String
)
