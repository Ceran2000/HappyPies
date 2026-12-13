package pl.ceranka.happypies.data.media

import pl.ceranka.happypies.firebase.storage.StorageGateway
import pl.ceranka.happypies.firebase.storage.downloadUrlOrThrow
import pl.ceranka.happypies.firebase.storage.uploadFlow
import kotlin.uuid.Uuid

class MediaRepositoryImpl(private val gateway: StorageGateway) : MediaRepository {

    override suspend fun uploadReportMedia(
        clientId: String,
        type: MediaType,
        localFileUri: String,
        sizeBytes: Long,
        onProgress: (uploadedBytes: Long) -> Unit
    ): MediaItem = upload("clients/$clientId/media/${Uuid.random()}", type, localFileUri, sizeBytes, onProgress)

    override suspend fun uploadMaterialMedia(
        trainerId: String,
        type: MediaType,
        localFileUri: String,
        sizeBytes: Long,
        onProgress: (uploadedBytes: Long) -> Unit
    ): MediaItem = upload("trainers/$trainerId/materials/${Uuid.random()}", type, localFileUri, sizeBytes, onProgress)

    private suspend fun upload(
        storagePath: String,
        type: MediaType,
        localFileUri: String,
        sizeBytes: Long,
        onProgress: (uploadedBytes: Long) -> Unit
    ): MediaItem {
        gateway.uploadFlow(localFileUri, storagePath).collect { onProgress(it.uploadedBytes) }
        val downloadUrl = gateway.downloadUrlOrThrow(storagePath)
        return MediaItem(type, storagePath, downloadUrl, sizeBytes)
    }
}