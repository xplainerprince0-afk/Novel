package com.nexuswriter.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.nexuswriter.app.data.local.entities.Book
import com.nexuswriter.app.data.local.entities.Chapter
import com.nexuswriter.app.data.local.entities.Character
import com.nexuswriter.app.data.local.entities.Universe

@Database(
    entities = [Universe::class, Book::class, Chapter::class, Character::class],
    version = 1,
    exportSchema = false
)
abstract class NexusDatabase : RoomDatabase() {
    abstract fun nexusDao(): NexusDao
}
