package com.example.tvsmart.db

import kotlinx.coroutines.flow.Flow

interface AppDao {
    fun getAllFavorites(serverId: String): Flow<List<FavoriteEntity>>
    fun getFavoritesByType(serverId: String, type: String): Flow<List<FavoriteEntity>>
    suspend fun isFavorite(serverId: String, id: String): Int
    suspend fun addFavorite(item: FavoriteEntity)
    suspend fun removeFavorite(serverId: String, id: String)
    suspend fun clearAllFavorites()
    suspend fun clearFavoritesForServer(serverId: String)

    fun getWatchHistory(serverId: String): Flow<List<WatchHistoryEntity>>
    fun getContinueWatching(serverId: String): Flow<List<WatchHistoryEntity>>
    suspend fun getHistoryItem(serverId: String, id: String): WatchHistoryEntity?
    /** Todas las entradas cuyo id empieza por [prefix] (p. ej. todos los episodios de una serie). */
    suspend fun getHistoryByPrefix(serverId: String, prefix: String): List<WatchHistoryEntity>
    suspend fun saveWatchProgress(item: WatchHistoryEntity)
    suspend fun removeHistoryItem(serverId: String, id: String)
    suspend fun clearAllHistory()
    suspend fun clearHistoryForServer(serverId: String)
    suspend fun updateProgress(serverId: String, id: String, progressMs: Long, time: Long = System.currentTimeMillis())
}
