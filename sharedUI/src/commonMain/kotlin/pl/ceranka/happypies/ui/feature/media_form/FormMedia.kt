package pl.ceranka.happypies.ui.feature.media_form

import pl.ceranka.happypies.data.media.MediaItem
import pl.ceranka.happypies.data.media.MediaType
import pl.ceranka.happypies.ui.feature.media.PickedFile

sealed interface FormMedia {
    val type: MediaType

    data class Compressing(val sourceUri: String, override val type: MediaType, val percent: Int) : FormMedia {
        companion object {
            fun fromPickedFileOrNull(file: PickedFile): Compressing? {
                val type = file.mediaTypeOrNull ?: return null
                return if (file.sizeBytes < 0) null else Compressing(file.uri, type, percent = 0)
            }
        }
    }

    data class Compressed(val sourceUri: String, val localFileUri: String, val sizeBytes: Long, override val type: MediaType) : FormMedia

    data class Uploaded(val item: MediaItem, val previewUri: String) : FormMedia {
        override val type: MediaType get() = item.type
    }
}

fun List<MediaItem>.toFormMedia(): List<FormMedia> = map { FormMedia.Uploaded(it, previewUri = it.downloadUrl) }

fun List<PickedFile>.distinctFrom(mediaInForm: List<FormMedia>): List<PickedFile> {
    val formMediaSourceUris = mediaInForm.mapNotNull { it.sourceUriOrNull() }.toSet()
    return distinctBy { it.uri }.filterNot { it.uri in formMediaSourceUris }
}

fun List<FormMedia>.withCompressionProgress(sourceUri: String, percent: Int): List<FormMedia> =
    replaceCompressing(sourceUri) { it.copy(percent = percent) }

fun List<FormMedia>.withPreparationResult(sourceUri: String, result: PreparedMedia): List<FormMedia> =
    replaceCompressing(sourceUri) {
        when (result) {
            is PreparedMedia.Ready -> result.media
            PreparedMedia.Unreadable, PreparedMedia.TooLarge -> null
        }
    }

fun List<FormMedia>.isCompressing(): Boolean = any { it is FormMedia.Compressing }

fun List<FormMedia>.countOf(type: MediaType): Int = count { it.type == type }

fun List<FormMedia>.exceedsLimitOf(type: MediaType, limits: MediaLimits): Boolean = limits.countLimitOf(type).isExceededBy(countOf(type))

fun List<FormMedia>.exceedsLimits(limits: MediaLimits): Boolean = MediaType.entries.any { exceedsLimitOf(it, limits) }

fun List<FormMedia>.allowsMoreOf(type: MediaType, limits: MediaLimits): Boolean = limits.countLimitOf(type).allowsMoreThan(countOf(type))

fun List<FormMedia>.pickerMaxItemsOf(type: MediaType, limits: MediaLimits): Int? = limits.countLimitOf(type).pickerMaxItemsAfter(countOf(type))

fun List<FormMedia>.saveStartStatus(): SaveStatus =
    if (compressedMedia().isEmpty()) SaveStatus.Saving else SaveStatus.Uploading(totalPercent = 0)

fun List<FormMedia>.compressedMedia(): List<FormMedia.Compressed> = filterIsInstance<FormMedia.Compressed>()

fun List<FormMedia>.withUploaded(sourceUri: String, item: MediaItem): List<FormMedia> = map {
    if (it is FormMedia.Compressed && it.sourceUri == sourceUri) FormMedia.Uploaded(item, previewUri = it.localFileUri) else it
}

fun List<FormMedia>.uploadedItems(): List<MediaItem> = filterIsInstance<FormMedia.Uploaded>().map { it.item }

private fun List<FormMedia>.replaceCompressing(
    sourceUri: String,
    replacement: (FormMedia.Compressing) -> FormMedia?
): List<FormMedia> = mapNotNull {
    if (it is FormMedia.Compressing && it.sourceUri == sourceUri) replacement(it) else it
}

private fun FormMedia.sourceUriOrNull(): String? = when (this) {
    is FormMedia.Compressing -> sourceUri
    is FormMedia.Compressed -> sourceUri
    is FormMedia.Uploaded -> null
}