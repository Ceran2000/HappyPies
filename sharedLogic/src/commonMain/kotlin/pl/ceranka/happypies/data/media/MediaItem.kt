package pl.ceranka.happypies.data.media

import pl.ceranka.happypies.firebase.firestore.DocumentReader
import pl.ceranka.happypies.firebase.firestore.FirestoreValue
import pl.ceranka.happypies.firebase.firestore.FirestoreValue.ArrayValue
import pl.ceranka.happypies.firebase.firestore.FirestoreValue.LongValue
import pl.ceranka.happypies.firebase.firestore.FirestoreValue.MapValue
import pl.ceranka.happypies.firebase.firestore.FirestoreValue.StringValue

private typealias Fields = MediaFirestoreFields

enum class MediaType { PHOTO, VIDEO }

data class MediaItem(val type: MediaType, val storagePath: String, val downloadUrl: String, val sizeBytes: Long) {

    fun toFirestoreValue(): FirestoreValue = MapValue(
        mapOf(
            Fields.TYPE to StringValue(type.name),
            Fields.STORAGE_PATH to StringValue(storagePath),
            Fields.DOWNLOAD_URL to StringValue(downloadUrl),
            Fields.SIZE_BYTES to LongValue(sizeBytes)
        )
    )

    companion object {
        internal fun from(reader: DocumentReader): MediaItem = MediaItem(
            type = reader.requireEnum(Fields.TYPE, MediaType.entries),
            storagePath = reader.requireString(Fields.STORAGE_PATH),
            downloadUrl = reader.requireString(Fields.DOWNLOAD_URL),
            sizeBytes = reader.requireLong(Fields.SIZE_BYTES)
        )
    }
}

fun List<MediaItem>.toFirestoreValue(): FirestoreValue = ArrayValue(map { it.toFirestoreValue() })