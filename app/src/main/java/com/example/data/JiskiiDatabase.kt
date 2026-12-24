package com.example.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [CustomHtmlApp::class, BookmarkEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class JiskiiDatabase : RoomDatabase() {
    abstract fun customHtmlAppDao(): CustomHtmlAppDao
    abstract fun bookmarkDao(): BookmarkDao
}
