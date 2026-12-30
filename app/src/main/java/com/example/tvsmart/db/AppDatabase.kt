package com.example.tvsmart.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

class AppDatabase private constructor(context: Context) {
    private val helper = DbOpenHelper(context.applicationContext)
    private val dao = AppDaoImpl(helper)

    fun appDao(): AppDao = dao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppDatabase(context).also { INSTANCE = it }
            }
        }
    }
}

class DbOpenHelper(context: Context) : SQLiteOpenHelper(context, "tvsmart.db", null, 2) {
    override fun onCreate(db: SQLiteDatabase) {
        createFavoritesTable(db)
        createHistoryTable(db)
    }

    private fun createFavoritesTable(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE favorites (
                id TEXT NOT NULL,
                title TEXT NOT NULL,
                posterUrl TEXT,
                streamUrl TEXT NOT NULL,
                rating TEXT NOT NULL,
                mediaType TEXT NOT NULL,
                addedAt INTEGER NOT NULL,
                serverId TEXT NOT NULL DEFAULT '',
                PRIMARY KEY (id, serverId)
            )
        """)
    }

    private fun createHistoryTable(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE watch_history (
                id TEXT NOT NULL,
                title TEXT NOT NULL,
                posterUrl TEXT,
                streamUrl TEXT NOT NULL,
                mediaType TEXT NOT NULL,
                progressMs INTEGER NOT NULL,
                durationMs INTEGER NOT NULL,
                lastWatchedAt INTEGER NOT NULL,
                serverId TEXT NOT NULL DEFAULT '',
                PRIMARY KEY (id, serverId)
            )
        """)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            // Version 2 isolates favorites/history per Xtream server. Existing rows are
            // assigned to the legacy (empty) server id so they are not lost.
            try {
                db.execSQL("ALTER TABLE favorites RENAME TO favorites_v1")
                createFavoritesTable(db)
                db.execSQL("""
                    INSERT INTO favorites (id, title, posterUrl, streamUrl, rating, mediaType, addedAt, serverId)
                    SELECT id, title, posterUrl, streamUrl, rating, mediaType, addedAt, '' FROM favorites_v1
                """)
                db.execSQL("DROP TABLE favorites_v1")

                db.execSQL("ALTER TABLE watch_history RENAME TO watch_history_v1")
                createHistoryTable(db)
                db.execSQL("""
                    INSERT INTO watch_history (id, title, posterUrl, streamUrl, mediaType, progressMs, durationMs, lastWatchedAt, serverId)
                    SELECT id, title, posterUrl, streamUrl, mediaType, progressMs, durationMs, lastWatchedAt, '' FROM watch_history_v1
                """)
                db.execSQL("DROP TABLE watch_history_v1")
            } catch (_: Exception) {
                // Unknown legacy layout: recreate empty tables instead of crashing on launch.
                db.execSQL("DROP TABLE IF EXISTS favorites")
                db.execSQL("DROP TABLE IF EXISTS watch_history")
                db.execSQL("DROP TABLE IF EXISTS favorites_v1")
                db.execSQL("DROP TABLE IF EXISTS watch_history_v1")
                createFavoritesTable(db)
                createHistoryTable(db)
            }
        }
    }
}

class AppDaoImpl(private val helper: DbOpenHelper) : AppDao {
    private val dbUpdateFlow = MutableSharedFlow<Unit>(replay = 1, extraBufferCapacity = 64).apply {
        tryEmit(Unit)
    }

    private fun notifyChanged() {
        dbUpdateFlow.tryEmit(Unit)
    }

    override fun getAllFavorites(serverId: String): Flow<List<FavoriteEntity>> = flow {
        dbUpdateFlow.collect {
            emit(queryFavorites(serverId, null))
        }
    }.flowOn(Dispatchers.IO)

    override fun getFavoritesByType(serverId: String, type: String): Flow<List<FavoriteEntity>> = flow {
        dbUpdateFlow.collect {
            emit(queryFavorites(serverId, type))
        }
    }.flowOn(Dispatchers.IO)

    private fun queryFavorites(serverId: String, type: String?): List<FavoriteEntity> {
        val db = helper.readableDatabase
        val cursor = if (type != null) {
            db.rawQuery(
                "SELECT * FROM favorites WHERE serverId = ? AND mediaType = ? ORDER BY addedAt DESC",
                arrayOf(serverId, type)
            )
        } else {
            db.rawQuery(
                "SELECT * FROM favorites WHERE serverId = ? ORDER BY addedAt DESC",
                arrayOf(serverId)
            )
        }
        val list = mutableListOf<FavoriteEntity>()
        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    FavoriteEntity(
                        id = it.getString(it.getColumnIndexOrThrow("id")),
                        title = it.getString(it.getColumnIndexOrThrow("title")),
                        posterUrl = it.getString(it.getColumnIndexOrThrow("posterUrl")),
                        streamUrl = it.getString(it.getColumnIndexOrThrow("streamUrl")),
                        rating = it.getString(it.getColumnIndexOrThrow("rating")),
                        mediaType = it.getString(it.getColumnIndexOrThrow("mediaType")),
                        addedAt = it.getLong(it.getColumnIndexOrThrow("addedAt")),
                        serverId = it.getString(it.getColumnIndexOrThrow("serverId"))
                    )
                )
            }
        }
        return list
    }

    override suspend fun isFavorite(serverId: String, id: String): Int {
        val db = helper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT COUNT(*) FROM favorites WHERE serverId = ? AND id = ?",
            arrayOf(serverId, id)
        )
        cursor.use {
            if (it.moveToFirst()) {
                return it.getInt(0)
            }
        }
        return 0
    }

    override suspend fun addFavorite(item: FavoriteEntity) {
        val db = helper.writableDatabase
        val cv = ContentValues().apply {
            put("id", item.id)
            put("title", item.title)
            put("posterUrl", item.posterUrl)
            put("streamUrl", item.streamUrl)
            put("rating", item.rating)
            put("mediaType", item.mediaType)
            put("addedAt", item.addedAt)
            put("serverId", item.serverId)
        }
        db.insertWithOnConflict("favorites", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        notifyChanged()
    }

    override suspend fun removeFavorite(serverId: String, id: String) {
        val db = helper.writableDatabase
        db.delete("favorites", "serverId = ? AND id = ?", arrayOf(serverId, id))
        notifyChanged()
    }

    override suspend fun clearAllFavorites() {
        val db = helper.writableDatabase
        db.delete("favorites", null, null)
        notifyChanged()
    }

    override suspend fun clearFavoritesForServer(serverId: String) {
        val db = helper.writableDatabase
        db.delete("favorites", "serverId = ?", arrayOf(serverId))
        notifyChanged()
    }

    override fun getWatchHistory(serverId: String): Flow<List<WatchHistoryEntity>> = flow {
        dbUpdateFlow.collect {
            emit(queryHistory(serverId, null, 50))
        }
    }.flowOn(Dispatchers.IO)

    override fun getContinueWatching(serverId: String): Flow<List<WatchHistoryEntity>> = flow {
        dbUpdateFlow.collect {
            emit(queryHistory(serverId, "channel", 20))
        }
    }.flowOn(Dispatchers.IO)

    private fun queryHistory(serverId: String, excludeType: String?, limit: Int): List<WatchHistoryEntity> {
        val db = helper.readableDatabase
        val cursor = if (excludeType != null) {
            db.rawQuery(
                "SELECT * FROM watch_history WHERE serverId = ? AND mediaType != ? ORDER BY lastWatchedAt DESC LIMIT ?",
                arrayOf(serverId, excludeType, limit.toString())
            )
        } else {
            db.rawQuery(
                "SELECT * FROM watch_history WHERE serverId = ? ORDER BY lastWatchedAt DESC LIMIT ?",
                arrayOf(serverId, limit.toString())
            )
        }
        val list = mutableListOf<WatchHistoryEntity>()
        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    WatchHistoryEntity(
                        id = it.getString(it.getColumnIndexOrThrow("id")),
                        title = it.getString(it.getColumnIndexOrThrow("title")),
                        posterUrl = it.getString(it.getColumnIndexOrThrow("posterUrl")),
                        streamUrl = it.getString(it.getColumnIndexOrThrow("streamUrl")),
                        mediaType = it.getString(it.getColumnIndexOrThrow("mediaType")),
                        progressMs = it.getLong(it.getColumnIndexOrThrow("progressMs")),
                        durationMs = it.getLong(it.getColumnIndexOrThrow("durationMs")),
                        lastWatchedAt = it.getLong(it.getColumnIndexOrThrow("lastWatchedAt")),
                        serverId = it.getString(it.getColumnIndexOrThrow("serverId"))
                    )
                )
            }
        }
        return list
    }

    override suspend fun getHistoryByPrefix(serverId: String, prefix: String): List<WatchHistoryEntity> {
        val db = helper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM watch_history WHERE serverId = ? AND substr(id, 1, ?) = ?",
            arrayOf(serverId, prefix.length.toString(), prefix)
        )
        val list = mutableListOf<WatchHistoryEntity>()
        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    WatchHistoryEntity(
                        id = it.getString(it.getColumnIndexOrThrow("id")),
                        title = it.getString(it.getColumnIndexOrThrow("title")),
                        posterUrl = it.getString(it.getColumnIndexOrThrow("posterUrl")),
                        streamUrl = it.getString(it.getColumnIndexOrThrow("streamUrl")),
                        mediaType = it.getString(it.getColumnIndexOrThrow("mediaType")),
                        progressMs = it.getLong(it.getColumnIndexOrThrow("progressMs")),
                        durationMs = it.getLong(it.getColumnIndexOrThrow("durationMs")),
                        lastWatchedAt = it.getLong(it.getColumnIndexOrThrow("lastWatchedAt")),
                        serverId = it.getString(it.getColumnIndexOrThrow("serverId"))
                    )
                )
            }
        }
        return list
    }

    override suspend fun getHistoryItem(serverId: String, id: String): WatchHistoryEntity? {
        val db = helper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM watch_history WHERE serverId = ? AND id = ? LIMIT 1",
            arrayOf(serverId, id)
        )
        cursor.use {
            if (it.moveToFirst()) {
                return WatchHistoryEntity(
                    id = it.getString(it.getColumnIndexOrThrow("id")),
                    title = it.getString(it.getColumnIndexOrThrow("title")),
                    posterUrl = it.getString(it.getColumnIndexOrThrow("posterUrl")),
                    streamUrl = it.getString(it.getColumnIndexOrThrow("streamUrl")),
                    mediaType = it.getString(it.getColumnIndexOrThrow("mediaType")),
                    progressMs = it.getLong(it.getColumnIndexOrThrow("progressMs")),
                    durationMs = it.getLong(it.getColumnIndexOrThrow("durationMs")),
                    lastWatchedAt = it.getLong(it.getColumnIndexOrThrow("lastWatchedAt")),
                    serverId = it.getString(it.getColumnIndexOrThrow("serverId"))
                )
            }
        }
        return null
    }

    override suspend fun saveWatchProgress(item: WatchHistoryEntity) {
        val db = helper.writableDatabase
        val cv = ContentValues().apply {
            put("id", item.id)
            put("title", item.title)
            put("posterUrl", item.posterUrl)
            put("streamUrl", item.streamUrl)
            put("mediaType", item.mediaType)
            put("progressMs", item.progressMs)
            put("durationMs", item.durationMs)
            put("lastWatchedAt", item.lastWatchedAt)
            put("serverId", item.serverId)
        }
        db.insertWithOnConflict("watch_history", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        notifyChanged()
    }

    override suspend fun removeHistoryItem(serverId: String, id: String) {
        val db = helper.writableDatabase
        db.delete("watch_history", "serverId = ? AND id = ?", arrayOf(serverId, id))
        notifyChanged()
    }

    override suspend fun clearAllHistory() {
        val db = helper.writableDatabase
        db.delete("watch_history", null, null)
        notifyChanged()
    }

    override suspend fun clearHistoryForServer(serverId: String) {
        val db = helper.writableDatabase
        db.delete("watch_history", "serverId = ?", arrayOf(serverId))
        notifyChanged()
    }

    override suspend fun updateProgress(serverId: String, id: String, progressMs: Long, time: Long) {
        val db = helper.writableDatabase
        val cv = ContentValues().apply {
            put("progressMs", progressMs)
            put("lastWatchedAt", time)
        }
        db.update("watch_history", cv, "serverId = ? AND id = ?", arrayOf(serverId, id))
        notifyChanged()
    }
}
