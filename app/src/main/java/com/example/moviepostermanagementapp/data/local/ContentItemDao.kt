package com.example.moviepostermanagementapp.data.local

import androidx.room.*
import com.example.moviepostermanagementapp.data.model.ContentItem
import com.example.moviepostermanagementapp.data.model.ContentStatus
import com.example.moviepostermanagementapp.data.model.ContentType
import kotlinx.coroutines.flow.Flow

@Dao
interface ContentItemDao {
    @Query("SELECT * FROM content_items ORDER BY dateAdded DESC, title ASC")
    fun getAllContentItems(): Flow<List<ContentItem>>

    @Query("SELECT * FROM content_items WHERE status = :status ORDER BY dateAdded DESC, title ASC")
    fun getContentItemsByStatus(status: ContentStatus): Flow<List<ContentItem>>

    @Query("SELECT * FROM content_items WHERE title LIKE '%' || :query || '%' COLLATE NOCASE OR director LIKE '%' || :query || '%' COLLATE NOCASE ORDER BY dateAdded DESC, title ASC")
    fun searchContentItems(query: String): Flow<List<ContentItem>>

    @Query("SELECT * FROM content_items WHERE id = :id")
    suspend fun getContentItemById(id: String): ContentItem?

    @Query("SELECT * FROM content_items WHERE LOWER(title) = LOWER(:title) AND type = :type LIMIT 1")
    suspend fun getContentItemByTitleAndType(title: String, type: ContentType): ContentItem?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContentItem(contentItem: ContentItem)

    @Update
    suspend fun updateContentItem(contentItem: ContentItem)

    @Update
    suspend fun updateContentItems(contentItems: List<ContentItem>)

    @Delete
    suspend fun deleteContentItem(contentItem: ContentItem)

    @Query("DELETE FROM content_items WHERE id = :id")
    suspend fun deleteContentItemById(id: String)

    @Query("SELECT COUNT(*) FROM content_items WHERE status = :status")
    suspend fun getContentItemCountByStatus(status: ContentStatus): Int

    @Query("SELECT * FROM content_items WHERE type = :type ORDER BY dateAdded DESC, title ASC")
    fun getContentItemsByType(type: ContentType): Flow<List<ContentItem>>

    @Query("SELECT * FROM content_items WHERE genre LIKE '%' || :genre || '%' ORDER BY dateAdded DESC, title ASC")
    fun getContentItemsByGenre(genre: String): Flow<List<ContentItem>>

    // Notification queries
    @Query("SELECT * FROM content_items WHERE status = :status AND releaseNotificationSent = 0 AND releaseDate IS NOT NULL AND releaseDate <= :today")
    suspend fun getItemsReadyForReleaseNotification(status: ContentStatus, today: String): List<ContentItem>

    @Query("UPDATE content_items SET releaseNotificationSent = 1 WHERE id = :id")
    suspend fun markReleaseNotificationSent(id: String)
}
