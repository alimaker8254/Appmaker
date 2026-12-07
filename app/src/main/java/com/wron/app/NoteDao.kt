package com.wron.app

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Note>>

    @Query("SELECT * FROM notes ORDER BY createdAt ASC")
    suspend fun getAll(): List<Note>

    @Query("DELETE FROM notes")
    suspend fun clearAll()

    @Insert
    suspend fun insertAll(notes: List<Note>)

    @Transaction
    suspend fun replaceAll(notes: List<Note>) {
        clearAll()
        if (notes.isNotEmpty()) insertAll(notes)
    }

    @Query("SELECT COUNT(*) FROM notes WHERE lower(trim(title)) = lower(trim(:title)) AND id != :exceptId")
    suspend fun duplicateCount(title: String, exceptId: Long = -1): Int

    @Insert
    suspend fun insert(note: Note): Long

    @Update
    suspend fun update(note: Note)

    @Delete
    suspend fun delete(note: Note)
}
