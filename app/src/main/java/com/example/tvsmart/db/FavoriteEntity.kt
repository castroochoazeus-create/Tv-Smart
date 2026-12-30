package com.example.tvsmart.db

data class FavoriteEntity(
    val id: String,
    val title: String,
    val posterUrl: String?,
    val streamUrl: String,
    val rating: String,
    val mediaType: String, // "channel", "movie", "series"
    val addedAt: Long = System.currentTimeMillis(),
    /**
     * Identifies the Xtream server this favorite belongs to. Favorites are isolated per
     * server and are removed when that server's session is closed.
     */
    val serverId: String = ""
)
