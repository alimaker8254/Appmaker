package com.wron.app

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Note>>

    @Query("SELECT COUNT(*) FROM notes WHERE lower(trim(title)) = lower(trim(:title)) AND id != :exceptId")
    suspend fun duplicateCount(title: String, exceptId: Long = -1): Int

    @Insert
    suspend fun insert(note: Note): Long

    @Update
    suspend fun update(note: Note)

    @Delete
    suspend fun delete(note: Note)
}
