package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CapturedNotificationDao {
    @Query("SELECT * FROM captured_notifications ORDER BY receivedAtMillis DESC")
    fun observeAll(): Flow<List<CapturedNotificationEntity>>

    @Query("SELECT * FROM captured_notifications WHERE syncedToCloud = 0 ORDER BY receivedAtMillis ASC")
    suspend fun getUnsynced(): List<CapturedNotificationEntity>

    @Query(
        "SELECT COUNT(*) FROM captured_notifications " +
            "WHERE contentHash = :hash AND receivedAtMillis >= :sinceMillis"
    )
    suspend fun countRecentWithHash(hash: String, sinceMillis: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CapturedNotificationEntity)

    @Query("UPDATE captured_notifications SET syncedToCloud = 1 WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<String>)

    @Query("DELETE FROM captured_notifications")
    suspend fun clearAll()
}
