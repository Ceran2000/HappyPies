package pl.ceranka.happypies.data.material

import pl.ceranka.happypies.data.media.MediaItem
import pl.ceranka.happypies.data.media.toFirestoreValue
import pl.ceranka.happypies.firebase.firestore.DocumentReader
import pl.ceranka.happypies.firebase.firestore.FirestoreDocument
import pl.ceranka.happypies.firebase.firestore.FirestoreGateway
import pl.ceranka.happypies.firebase.firestore.FirestoreValue
import pl.ceranka.happypies.firebase.firestore.FirestoreValue.ArrayValue
import pl.ceranka.happypies.firebase.firestore.FirestoreValue.ServerTimestamp
import pl.ceranka.happypies.firebase.firestore.FirestoreValue.StringValue
import pl.ceranka.happypies.firebase.firestore.documentIdOrThrow
import pl.ceranka.happypies.firebase.firestore.toFirestoreValue

private typealias Fields = MaterialFirestoreFields

class MaterialRepositoryImpl(private val gateway: FirestoreGateway) : MaterialRepository {

    override suspend fun createMaterial(material: NewMaterial): String =
        gateway.add(Fields.COLLECTION, material.toFields()).documentIdOrThrow()
}

private fun NewMaterial.toFields(): Map<String, FirestoreValue> = mapOf(
    Fields.TRAINER_ID to StringValue(trainerId),
    Fields.TITLE to StringValue(title),
    Fields.DESCRIPTION to description.toFirestoreValue(),
    Fields.MEDIA to media.toFirestoreValue(),
    Fields.CLIENT_IDS to ArrayValue(emptyList()),
    Fields.CREATED_AT to ServerTimestamp,
    Fields.UPDATED_AT to ServerTimestamp
)

internal fun FirestoreDocument.toMaterial(): Material {
    val reader = DocumentReader(Fields.COLLECTION, this)
    return Material(
        id = id,
        trainerId = reader.requireString(Fields.TRAINER_ID),
        title = reader.requireString(Fields.TITLE),
        description = reader.optionalString(Fields.DESCRIPTION),
        media = reader.requireMapArray(Fields.MEDIA).map { MediaItem.from(it) },
        clientIds = reader.requireStringArray(Fields.CLIENT_IDS),
        createdAt = reader.requireMillis(Fields.CREATED_AT),
        updatedAt = reader.requireMillis(Fields.UPDATED_AT)
    )
}