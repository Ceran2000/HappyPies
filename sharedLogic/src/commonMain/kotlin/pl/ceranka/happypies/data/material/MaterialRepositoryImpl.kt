package pl.ceranka.happypies.data.material

import androidx.paging.InvalidatingPagingSourceFactory
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import co.touchlab.kermit.Logger
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import pl.ceranka.happypies.core.DataException
import pl.ceranka.happypies.data.media.MediaItem
import pl.ceranka.happypies.data.media.toFirestoreValue
import pl.ceranka.happypies.firebase.firestore.ArrayContains
import pl.ceranka.happypies.firebase.firestore.CollectionQuery
import pl.ceranka.happypies.firebase.firestore.DocumentReader
import pl.ceranka.happypies.firebase.firestore.FirestoreDocument
import pl.ceranka.happypies.firebase.firestore.FirestoreGateway
import pl.ceranka.happypies.firebase.firestore.FirestorePagingSource
import pl.ceranka.happypies.firebase.firestore.FirestoreValue
import pl.ceranka.happypies.firebase.firestore.FirestoreValue.ArrayValue
import pl.ceranka.happypies.firebase.firestore.FirestoreValue.ServerTimestamp
import pl.ceranka.happypies.firebase.firestore.FirestoreValue.StringValue
import pl.ceranka.happypies.firebase.firestore.OrderBy
import pl.ceranka.happypies.firebase.firestore.documentIdOrThrow
import pl.ceranka.happypies.firebase.firestore.documentOrThrow
import pl.ceranka.happypies.firebase.firestore.toFirestoreValue

private typealias Fields = MaterialFirestoreFields

private val pagingConfig = PagingConfig(pageSize = 10, initialLoadSize = 20, enablePlaceholders = false)

class MaterialRepositoryImpl(private val gateway: FirestoreGateway) : MaterialRepository {

    private val log = Logger.withTag("MaterialRepository")

    private val materialsChanged = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    private val cachedRefreshes = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val cachedReloads: Flow<Unit> = cachedRefreshes

    private val deleted = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val materialDeletions: Flow<Unit> = deleted

    private val updated = MutableSharedFlow<String>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val materialUpdates: Flow<String> = updated

    override fun trainerMaterials(trainerId: String): Flow<PagingData<MaterialEntry>> =
        materials { limit -> trainerMaterialsQuery(trainerId, limit) }

    override fun clientMaterials(clientId: String): Flow<PagingData<MaterialEntry>> =
        materials { limit -> clientMaterialsQuery(clientId, limit) }

    private fun materials(firstPageQuery: (limit: Int) -> CollectionQuery): Flow<PagingData<MaterialEntry>> = channelFlow {
        val sources = InvalidatingPagingSourceFactory {
            FirestorePagingSource(
                gateway = gateway,
                firstPageQuery = firstPageQuery,
                toItem = { it.toMaterialEntry() },
                onCachedRefresh = { cachedRefreshes.tryEmit(Unit) }
            )
        }
        materialsChanged.onEach { sources.invalidate() }.launchIn(this)
        Pager(pagingConfig) { sources() }.flow.collect { send(it) }
    }

    override suspend fun getMaterial(materialId: String): Material =
        gateway.getDocument(Fields.COLLECTION, materialId).documentOrThrow { "Material $materialId does not exist" }.toMaterial()

    override suspend fun createMaterial(material: NewMaterial): String {
        val id = gateway.add(Fields.COLLECTION, material.toFields()).documentIdOrThrow()
        materialsChanged.tryEmit(Unit)
        return id
    }

    override suspend fun updateMaterial(materialId: String, title: String, description: String?, media: List<MediaItem>) {
        val fields = mapOf(
            Fields.TITLE to StringValue(title),
            Fields.DESCRIPTION to description.toFirestoreValue(),
            Fields.MEDIA to media.toFirestoreValue(),
            Fields.UPDATED_AT to ServerTimestamp
        )
        gateway.update(Fields.COLLECTION, materialId, fields).documentIdOrThrow()
        materialsChanged.tryEmit(Unit)
        updated.tryEmit(materialId)
    }

    override suspend fun updateMaterialAccess(materialId: String, clientIds: List<String>) {
        gateway.update(Fields.COLLECTION, materialId, mapOf(Fields.CLIENT_IDS to ArrayValue(clientIds.map { StringValue(it) }))).documentIdOrThrow()
        materialsChanged.tryEmit(Unit)
        updated.tryEmit(materialId)
    }

    override suspend fun deleteMaterial(materialId: String) {
        gateway.delete(Fields.COLLECTION, materialId).documentIdOrThrow()
        materialsChanged.tryEmit(Unit)
        deleted.tryEmit(Unit)
    }

    private fun FirestoreDocument.toMaterialEntry(): MaterialEntry = try {
        MaterialEntry.Readable(toMaterial())
    } catch (e: DataException.MalformedData) {
        log.e(e) { "Material $id is unreadable" }
        MaterialEntry.Unreadable(id)
    }
}

private fun trainerMaterialsQuery(trainerId: String, limit: Int) = CollectionQuery(
    collection = Fields.COLLECTION,
    whereEqualTo = mapOf(Fields.TRAINER_ID to StringValue(trainerId)),
    orderBy = listOf(OrderBy(Fields.CREATED_AT, descending = true)),
    limit = limit
)

private fun clientMaterialsQuery(clientId: String, limit: Int) = CollectionQuery(
    collection = Fields.COLLECTION,
    whereArrayContains = ArrayContains(Fields.CLIENT_IDS, StringValue(clientId)),
    orderBy = listOf(OrderBy(Fields.CREATED_AT, descending = true)),
    limit = limit
)

private fun NewMaterial.toFields(): Map<String, FirestoreValue> = mapOf(
    Fields.TRAINER_ID to StringValue(trainerId),
    Fields.TITLE to StringValue(title),
    Fields.DESCRIPTION to description.toFirestoreValue(),
    Fields.MEDIA to media.toFirestoreValue(),
    Fields.CLIENT_IDS to ArrayValue(clientIds.map { StringValue(it) }),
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