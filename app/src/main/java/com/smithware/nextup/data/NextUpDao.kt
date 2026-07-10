package com.smithware.nextup.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NextUpDao {
    @Query("SELECT * FROM media_items ORDER BY dateAdded DESC")
    fun observeItems(): Flow<List<MediaItem>>

    @Query("SELECT * FROM media_items ORDER BY dateAdded DESC")
    suspend fun itemsSnapshot(): List<MediaItem>

    @Insert
    suspend fun insert(item: MediaItem): Long

    @Update
    suspend fun update(item: MediaItem)

    @Delete
    suspend fun delete(item: MediaItem)

    @Query("SELECT * FROM media_lists ORDER BY pinned DESC, sortOrder ASC, updatedAt DESC")
    fun observeLists(): Flow<List<MediaList>>

    @Query("SELECT * FROM media_list_items ORDER BY position ASC, addedAt ASC")
    fun observeListItems(): Flow<List<MediaListItem>>

    @Query("SELECT * FROM media_notes ORDER BY updatedAt DESC")
    fun observeNotes(): Flow<List<MediaNote>>

    @Insert
    suspend fun insertList(list: MediaList): Long

    @Update
    suspend fun updateList(list: MediaList)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertListItem(item: MediaListItem)

    @Update
    suspend fun updateListItem(item: MediaListItem)

    @Query("DELETE FROM media_list_items WHERE listId = :listId AND mediaItemId = :mediaItemId")
    suspend fun removeListItem(listId: Long, mediaItemId: Long)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM media_list_items WHERE listId = :listId")
    suspend fun nextListPosition(listId: Long): Int

    @Insert
    suspend fun insertNote(note: MediaNote): Long

    @Update
    suspend fun updateNote(note: MediaNote)

    @Delete
    suspend fun deleteNote(note: MediaNote)
}
