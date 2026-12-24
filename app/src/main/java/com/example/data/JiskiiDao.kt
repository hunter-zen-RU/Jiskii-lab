package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomHtmlAppDao {
    @Query("SELECT * FROM custom_html_apps ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<CustomHtmlApp>>

    @Query("SELECT * FROM custom_html_apps WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CustomHtmlApp?

    @Query("SELECT COUNT(*) FROM custom_html_apps")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(app: CustomHtmlApp): Long

    @Update
    suspend fun update(app: CustomHtmlApp)

    @Delete
    suspend fun delete(app: CustomHtmlApp)

    @Query("DELETE FROM custom_html_apps WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM browser_bookmarks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BookmarkEntity>>

    @Query("SELECT COUNT(*) FROM browser_bookmarks")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: BookmarkEntity): Long

    @Query("DELETE FROM browser_bookmarks WHERE id = :id")
    suspend fun deleteById(id: Long)
}
