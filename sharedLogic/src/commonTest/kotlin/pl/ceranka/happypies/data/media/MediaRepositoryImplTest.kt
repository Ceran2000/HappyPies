package pl.ceranka.happypies.data.media

import kotlinx.coroutines.test.runTest
import pl.ceranka.happypies.firebase.storage.DownloadUrlResult
import pl.ceranka.happypies.firebase.storage.StorageGateway
import pl.ceranka.happypies.firebase.storage.UploadEvent
import pl.ceranka.happypies.firebase.storage.UploadHandle
import pl.ceranka.happypies.firebase.storage.UploadListener
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MediaRepositoryImplTest {

    private val gateway = UploadingStorageGateway()
    private val repository = MediaRepositoryImpl(gateway)

    @Test
    fun reportMediaGoesToTheClientFolder() = runTest {
        val item = repository.uploadReportMedia("client-1", MediaType.VIDEO, "file:///v.mp4", 300) {}

        assertTrue(item.storagePath.startsWith("clients/client-1/media/"))
        assertEquals(MediaItem(MediaType.VIDEO, item.storagePath, "https://example.com/${item.storagePath}", 300), item)
    }

    @Test
    fun materialMediaGoesToTheTrainerFolder() = runTest {
        val item = repository.uploadMaterialMedia("trainer-1", MediaType.PHOTO, "file:///p.jpg", 200) {}

        assertTrue(item.storagePath.startsWith("trainers/trainer-1/materials/"))
        assertEquals(MediaItem(MediaType.PHOTO, item.storagePath, "https://example.com/${item.storagePath}", 200), item)
    }

    @Test
    fun everyUploadGetsANewPath() = runTest {
        val first = repository.uploadMaterialMedia("trainer-1", MediaType.PHOTO, "file:///p.jpg", 200) {}
        val second = repository.uploadMaterialMedia("trainer-1", MediaType.PHOTO, "file:///p.jpg", 200) {}

        assertTrue(first.storagePath != second.storagePath)
    }

    @Test
    fun progressReportsUploadedBytes() = runTest {
        val progress = mutableListOf<Long>()

        repository.uploadMaterialMedia("trainer-1", MediaType.VIDEO, "file:///v.mp4", 300) { progress += it }

        assertEquals(300L, progress.last())
    }
}

private class UploadingStorageGateway : StorageGateway {

    override fun startUpload(localFileUri: String, storagePath: String, listener: UploadListener): UploadHandle {
        listener.onUploadEvent(UploadEvent.Progress(uploadedBytes = 150, totalBytes = 300))
        listener.onUploadEvent(UploadEvent.Progress(uploadedBytes = 300, totalBytes = 300))
        listener.onUploadEvent(UploadEvent.Success)
        return UploadHandle {}
    }

    override suspend fun getDownloadUrl(storagePath: String): DownloadUrlResult = DownloadUrlResult.Success("https://example.com/$storagePath")
}