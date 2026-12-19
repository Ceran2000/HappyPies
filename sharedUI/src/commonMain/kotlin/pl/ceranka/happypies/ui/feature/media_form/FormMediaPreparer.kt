package pl.ceranka.happypies.ui.feature.media_form

import co.touchlab.kermit.Logger
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.media_form_too_large
import happypies.sharedui.generated.resources.media_form_unreadable
import kotlinx.coroutines.CancellationException
import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.data.media.MediaType
import pl.ceranka.happypies.infrastructure.media.PhotoCompressor
import pl.ceranka.happypies.infrastructure.media.VideoCompressor

private val log = Logger.withTag("FormMediaPreparer")

sealed interface PreparedMedia {
    data class Ready(val media: FormMedia.Compressed) : PreparedMedia
    data object Unreadable : PreparedMedia
    data object TooLarge : PreparedMedia
}

class FormMediaPreparer(private val photoCompressor: PhotoCompressor, private val videoCompressor: VideoCompressor) {

    suspend fun prepare(
        media: List<FormMedia.Compressing>,
        limits: MediaLimits,
        onProgress: (file: FormMedia.Compressing, percent: Int) -> Unit,
        onPrepared: (file: FormMedia.Compressing, result: PreparedMedia) -> Unit
    ): List<PreparedMedia> = media.map { file ->
        prepare(file, limits) { percent -> onProgress(file, percent) }.also { onPrepared(file, it) }
    }

    private suspend fun prepare(file: FormMedia.Compressing, limits: MediaLimits, onProgress: (percent: Int) -> Unit): PreparedMedia =
        try {
            when (file.type) {
                MediaType.PHOTO -> photoCompressor.compress(file.sourceUri).let { readyOrTooLarge(file, limits, it.uri, it.sizeBytes) }
                MediaType.VIDEO -> videoCompressor.compress(file.sourceUri, limits.maxSizeBytesOf(file.type), onProgress)
                    .let { readyOrTooLarge(file, limits, it.uri, it.sizeBytes) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.e(e) { "Preparing ${file.sourceUri} failed" }
            PreparedMedia.Unreadable
        }

    private fun readyOrTooLarge(file: FormMedia.Compressing, limits: MediaLimits, uri: String, sizeBytes: Long): PreparedMedia =
        if (sizeBytes > limits.maxSizeBytesOf(file.type)) {
            PreparedMedia.TooLarge
        } else {
            PreparedMedia.Ready(FormMedia.Compressed(file.sourceUri, uri, sizeBytes, file.type))
        }
}

fun pickErrorMessage(prepared: List<PreparedMedia>): StringResource? = when {
    PreparedMedia.Unreadable in prepared -> Res.string.media_form_unreadable
    PreparedMedia.TooLarge in prepared -> Res.string.media_form_too_large
    else -> null
}