package com.wron.app

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [Note::class], version = 2, exportSchema = false)
abstract class WronDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
}
