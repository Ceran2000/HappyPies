package pl.ceranka.happypies.ui.media_form

import pl.ceranka.happypies.data.media.MediaItem

suspend fun uploadCompressed(
    media: List<FormMedia>,
    upload: suspend (file: FormMedia.Compressed, onProgress: (uploadedBytes: Long) -> Unit) -> MediaItem,
    onProgress: (totalPercent: Int) -> Unit,
    onUploaded: (file: FormMedia.Compressed, item: MediaItem) -> Unit
) {
    val picked = media.compressedMedia()
    val totalBytes = picked.sumOf { it.sizeBytes }
    var doneBytes = 0L
    for (file in picked) {
        val item = upload(file) { uploadedBytes -> onProgress(percentOf(doneBytes + uploadedBytes, totalBytes)) }
        doneBytes += file.sizeBytes
        onUploaded(file, item)
    }
}

private fun percentOf(bytes: Long, totalBytes: Long): Int =
    if (totalBytes == 0L) 100 else (bytes * 100 / totalBytes).toInt().coerceIn(0, 100)