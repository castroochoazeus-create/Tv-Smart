package com.example.tvsmart.db

data class WatchHistoryEntity(
    val id: String,
    val title: String,
    val posterUrl: String?,
    val streamUrl: String,
    val mediaType: String,    // "channel", "movie", "series"
    val progressMs: Long = 0L,    // position in milliseconds
    val durationMs: Long = 0L,    // total duration
    val lastWatchedAt: Long = System.currentTimeMillis(),
    /** Xtream server this history entry belongs to (see [FavoriteEntity.serverId]). */
    val serverId: String = ""
) {
    val progressPercent: Int
        get() = if (durationMs > 0) ((progressMs * 100) / durationMs).toInt().coerceIn(0, 100) else 0
}
