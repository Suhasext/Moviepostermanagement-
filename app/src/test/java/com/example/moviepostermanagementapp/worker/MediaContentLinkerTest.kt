package com.example.moviepostermanagementapp.worker

import com.example.moviepostermanagementapp.data.local.ContentItemDao
import com.example.moviepostermanagementapp.data.model.*
import com.example.moviepostermanagementapp.data.repository.ContentItemRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

class MediaContentLinkerTest {

    @Test
    fun testLinkMedia_OptimizedPerformance() = runBlocking {
        val fakeDao = FakeContentItemDao()
        val repository = ContentItemRepository(fakeDao)
        val linker = MediaContentLinker(repository)

        // Setup 10 content items
        val contentItems = (1..10).map { i ->
            ContentItem(
                id = "id_$i",
                title = "Movie $i",
                type = ContentType.MOVIE,
                status = ContentStatus.WATCHLIST,
                dateAdded = System.currentTimeMillis()
            )
        }

        // Setup 50 matches (5 matches per content item, simulating updates)
        val matches = (1..10).flatMap { i ->
            (1..5).map { j ->
                MediaMatchResult(
                    parsedFile = ParsedMediaFile(
                        filePath = "/path/to/movie_${i}_v$j.mkv",
                        fileName = "movie_${i}_v$j.mkv",
                        title = "Movie $i",
                        isMovie = true
                    ),
                    matchedContentId = "id_$i"
                )
            }
        }

        val startTime = System.currentTimeMillis()
        val linkedCount = linker.linkMedia(matches, contentItems)
        val duration = System.currentTimeMillis() - startTime

        println("Optimized Duration: ${duration}ms")
        println("Update Calls: ${fakeDao.updateCallCount.get()}")
        println("Batch Update Calls: ${fakeDao.batchUpdateCallCount.get()}")

        assertEquals(50, linkedCount)
        assertEquals(0, fakeDao.updateCallCount.get()) // Expect 0 individual updates
        assertEquals(1, fakeDao.batchUpdateCallCount.get()) // Expect 1 batch update
    }

    // Fake DAO
    class FakeContentItemDao : ContentItemDao {
        val updateCallCount = AtomicInteger(0)
        val batchUpdateCallCount = AtomicInteger(0)
        val items = mutableMapOf<String, ContentItem>()

        override fun getAllContentItems(): Flow<List<ContentItem>> = flowOf(items.values.toList())
        override fun getContentItemsByStatus(status: ContentStatus): Flow<List<ContentItem>> = flowOf(emptyList())
        override fun searchContentItems(query: String): Flow<List<ContentItem>> = flowOf(emptyList())
        override suspend fun getContentItemById(id: String): ContentItem? = items[id]
        override suspend fun getContentItemByTitleAndType(title: String, type: ContentType): ContentItem? = null
        override suspend fun insertContentItem(contentItem: ContentItem) { items[contentItem.id] = contentItem }

        override suspend fun updateContentItem(contentItem: ContentItem) {
            updateCallCount.incrementAndGet()
            Thread.sleep(10)
            items[contentItem.id] = contentItem
        }

        override suspend fun updateContentItems(contentItems: List<ContentItem>) {
            batchUpdateCallCount.incrementAndGet()
            // Simulate batch update delay (much faster than N * 10ms)
            Thread.sleep(20)
            contentItems.forEach { items[it.id] = it }
        }

        override suspend fun deleteContentItem(contentItem: ContentItem) {}
        override suspend fun deleteContentItemById(id: String) {}
        override suspend fun getContentItemCountByStatus(status: ContentStatus): Int = 0
        override fun getContentItemsByType(type: ContentType): Flow<List<ContentItem>> = flowOf(emptyList())
        override fun getContentItemsByGenre(genre: String): Flow<List<ContentItem>> = flowOf(emptyList())
        override suspend fun getItemsReadyForReleaseNotification(status: ContentStatus, today: String): List<ContentItem> = emptyList()
        override suspend fun markReleaseNotificationSent(id: String) {}
    }
}
