package com.smithware.nextup.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NextUpDao {
    @Query("SELECT * FROM media_items ORDER BY dateAdded DESC")
    fun observeItems(): Flow<List<MediaItem>>

    @Insert
    suspend fun insert(item: MediaItem): Long

    @Update
    suspend fun update(item: MediaItem)

    @Delete
    suspend fun delete(item: MediaItem)
}
