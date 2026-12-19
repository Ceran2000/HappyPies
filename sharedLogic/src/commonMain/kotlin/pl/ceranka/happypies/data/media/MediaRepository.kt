package pl.ceranka.happypies.data.media

interface MediaRepository {

    @Throws(Exception::class)
    suspend fun uploadReportMedia(
        clientId: String,
        type: MediaType,
        localFileUri: String,
        sizeBytes: Long,
        onProgress: (uploadedBytes: Long) -> Unit
    ): MediaItem

    @Throws(Exception::class)
    suspend fun uploadMaterialMedia(
        trainerId: String,
        type: MediaType,
        localFileUri: String,
        sizeBytes: Long,
        onProgress: (uploadedBytes: Long) -> Unit
    ): MediaItem
}