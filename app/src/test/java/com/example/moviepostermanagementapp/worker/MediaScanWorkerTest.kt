package com.example.moviepostermanagementapp.worker

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.work.Data
import androidx.work.WorkerParameters
import androidx.work.ListenableWorker.Result
import com.example.moviepostermanagementapp.data.repository.ContentItemRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test

class MediaScanWorkerTest {

    private lateinit var context: Context
    private lateinit var workerParams: WorkerParameters
    private lateinit var repository: ContentItemRepository
    private lateinit var worker: MediaScanWorker

    @Before
    fun setup() {
        context = mockk(relaxed = true)
        workerParams = mockk(relaxed = true)
        repository = mockk(relaxed = true)

        every { repository.getAllContentItems() } returns flowOf(emptyList())

        // Mock Android statics
        mockkStatic(Uri::class)
        mockkStatic(DocumentFile::class)
        mockkStatic(android.util.Log::class)

        every { Uri.parse(any()) } returns mockk()
        every { android.util.Log.d(any(), any()) } returns 0
        every { android.util.Log.w(any(), any()) } returns 0
        every { android.util.Log.e(any(), any()) } returns 0
        every { android.util.Log.e(any(), any(), any()) } returns 0
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun `doWork should scan document tree when URI is provided`() = runTest {
        val inputData = Data.Builder()
            .putString(MediaScanWorker.KEY_SCAN_URI, "content://fake/uri")
            .build()

        every { workerParams.inputData } returns inputData

        val mockDocFile = mockk<DocumentFile>()
        every { DocumentFile.fromTreeUri(any(), any()) } returns mockDocFile
        every { mockDocFile.exists() } returns true
        every { mockDocFile.name } returns "TestFolder"

        // Mock directory structure
        // root -> [subDir, file1]
        // subDir -> [file2]

        val subDir = mockk<DocumentFile>()
        val file1 = mockk<DocumentFile>()
        val file2 = mockk<DocumentFile>()

        every { mockDocFile.listFiles() } returns arrayOf(subDir, file1)

        every { subDir.isDirectory } returns true
        every { subDir.listFiles() } returns arrayOf(file2)
        every { subDir.name } returns "SubDir"

        every { file1.isDirectory } returns false
        every { file1.name } returns "Movie.mkv"
        every { file1.uri } returns mockk<Uri> { every { toString() } returns "uri1" }

        every { file2.isDirectory } returns false
        every { file2.name } returns "Show.S01E01.mkv"
        every { file2.uri } returns mockk<Uri> { every { toString() } returns "uri2" }

        worker = MediaScanWorker(context, workerParams, repository)

        val result = worker.doWork()

        assert(result is Result.Success)
        verify(atLeast = 1) { mockDocFile.listFiles() }
        verify(atLeast = 1) { subDir.listFiles() }
    }
}
