package pl.ceranka.happypies.data.material

import androidx.paging.testing.asSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import pl.ceranka.happypies.core.DataException
import pl.ceranka.happypies.data.media.MediaFirestoreFields
import pl.ceranka.happypies.data.media.MediaItem
import pl.ceranka.happypies.data.media.MediaType
import pl.ceranka.happypies.firebase.firestore.CollectionQuery
import pl.ceranka.happypies.firebase.firestore.FakeFirestoreGateway
import pl.ceranka.happypies.firebase.firestore.FirestoreDocument
import pl.ceranka.happypies.firebase.firestore.FirestoreValue
import pl.ceranka.happypies.firebase.firestore.FirestoreValue.ArrayValue
import pl.ceranka.happypies.firebase.firestore.FirestoreValue.LongValue
import pl.ceranka.happypies.firebase.firestore.FirestoreValue.MapValue
import pl.ceranka.happypies.firebase.firestore.FirestoreValue.NullValue
import pl.ceranka.happypies.firebase.firestore.FirestoreValue.ServerTimestamp
import pl.ceranka.happypies.firebase.firestore.FirestoreValue.StringValue
import pl.ceranka.happypies.firebase.firestore.FirestoreValue.TimestampValue
import pl.ceranka.happypies.firebase.firestore.OrderBy
import pl.ceranka.happypies.firebase.firestore.WriteResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MaterialRepositoryImplTest {

    private val gateway = FakeFirestoreGateway()
    private val repository = MaterialRepositoryImpl(gateway)

    private val videoItem = MediaItem(MediaType.VIDEO, "trainers/trainer-1/materials/v1", "https://example.com/v1", 120_000_000)

    private val video = MapValue(
        mapOf(
            MediaFirestoreFields.TYPE to StringValue("VIDEO"),
            MediaFirestoreFields.STORAGE_PATH to StringValue("trainers/trainer-1/materials/v1"),
            MediaFirestoreFields.DOWNLOAD_URL to StringValue("https://example.com/v1"),
            MediaFirestoreFields.SIZE_BYTES to LongValue(120_000_000)
        )
    )

    private val validFields: Map<String, FirestoreValue> = mapOf(
        MaterialFirestoreFields.TRAINER_ID to StringValue("trainer-1"),
        MaterialFirestoreFields.TITLE to StringValue("Chodzenie przy nodze"),
        MaterialFirestoreFields.DESCRIPTION to StringValue("Pierwsze kroki"),
        MaterialFirestoreFields.MEDIA to ArrayValue(listOf(video)),
        MaterialFirestoreFields.CLIENT_IDS to ArrayValue(listOf(StringValue("client-1"), StringValue("client-2"))),
        MaterialFirestoreFields.CREATED_AT to TimestampValue(1_000),
        MaterialFirestoreFields.UPDATED_AT to TimestampValue(2_000)
    )

    private fun readMaterial(fields: Map<String, FirestoreValue>) = FirestoreDocument("m1", fields).toMaterial()

    @Test
    fun createMaterialWritesAllFieldsWithoutAccess() = runTest {
        val id = repository.createMaterial(NewMaterial("trainer-1", "Chodzenie przy nodze", description = null, media = listOf(videoItem)))

        val write = gateway.writes.single()
        assertEquals("new-id", id)
        assertEquals("add", write.operation)
        assertEquals("materials", write.collection)
        assertEquals(
            mapOf(
                MaterialFirestoreFields.TRAINER_ID to StringValue("trainer-1"),
                MaterialFirestoreFields.TITLE to StringValue("Chodzenie przy nodze"),
                MaterialFirestoreFields.DESCRIPTION to NullValue,
                MaterialFirestoreFields.MEDIA to ArrayValue(listOf(video)),
                MaterialFirestoreFields.CLIENT_IDS to ArrayValue(emptyList()),
                MaterialFirestoreFields.CREATED_AT to ServerTimestamp,
                MaterialFirestoreFields.UPDATED_AT to ServerTimestamp
            ),
            write.fields
        )
    }

    @Test
    fun createMaterialFailureBecomesDomainException() = runTest {
        gateway.writeResult = WriteResult.Failure(DataException.PermissionDenied("denied"))

        assertFailsWith<DataException.PermissionDenied> {
            repository.createMaterial(NewMaterial("trainer-1", "Siad", description = null, media = emptyList()))
        }
    }

    @Test
    fun mapsACompleteDocument() {
        assertEquals(
            Material(
                id = "m1",
                trainerId = "trainer-1",
                title = "Chodzenie przy nodze",
                description = "Pierwsze kroki",
                media = listOf(videoItem),
                clientIds = listOf("client-1", "client-2"),
                createdAt = 1_000,
                updatedAt = 2_000
            ),
            readMaterial(validFields)
        )
    }

    @Test
    fun missingDescriptionIsNull() {
        assertNull(readMaterial(validFields - MaterialFirestoreFields.DESCRIPTION).description)
    }

    @Test
    fun missingRequiredFieldIsMalformed() {
        val error = assertFailsWith<DataException.MalformedData> { readMaterial(validFields - MaterialFirestoreFields.TITLE) }
        assertTrue(error.message!!.contains("materials/m1"))
    }

    @Test
    fun missingClientIdsIsMalformed() {
        assertFailsWith<DataException.MalformedData> { readMaterial(validFields - MaterialFirestoreFields.CLIENT_IDS) }
    }

    @Test
    fun clientIdOfWrongTypeIsMalformed() {
        val error = assertFailsWith<DataException.MalformedData> {
            readMaterial(validFields + (MaterialFirestoreFields.CLIENT_IDS to ArrayValue(listOf(LongValue(1)))))
        }
        assertTrue(error.message!!.contains("clientIds[0]"))
    }

    private fun materialDocument(id: String, fields: Map<String, FirestoreValue> = validFields) = FirestoreDocument(id, fields)

    private fun <T> TestScope.collect(flow: Flow<T>): List<T> {
        val seen = mutableListOf<T>()
        flow.onEach { seen += it }.launchIn(backgroundScope + UnconfinedTestDispatcher(testScheduler))
        return seen
    }

    @Test
    fun loadsTheTrainersMaterialsNewestFirst() = runTest {
        gateway.pageDocuments = listOf(materialDocument("m1"), materialDocument("m2"))

        val loaded = repository.trainerMaterials("trainer-1").asSnapshot()

        assertEquals(listOf("m1", "m2"), loaded.map { it.id })
        assertEquals(
            listOf(
                CollectionQuery(
                    collection = "materials",
                    whereEqualTo = mapOf(MaterialFirestoreFields.TRAINER_ID to StringValue("trainer-1")),
                    orderBy = listOf(OrderBy(MaterialFirestoreFields.CREATED_AT, descending = true)),
                    limit = 20
                )
            ),
            gateway.pageQueries
        )
    }

    @Test
    fun malformedMaterialIsUnreadableAndTheOthersLoad() = runTest {
        gateway.pageDocuments = listOf(
            materialDocument("m1"),
            materialDocument("m2", validFields - MaterialFirestoreFields.TITLE),
            materialDocument("m3")
        )

        val loaded = repository.trainerMaterials("trainer-1").asSnapshot()

        assertIs<MaterialEntry.Readable>(loaded[0])
        assertEquals(MaterialEntry.Unreadable("m2"), loaded[1])
        assertIs<MaterialEntry.Readable>(loaded[2])
    }

    @Test
    fun createMaterialReloadsTheMaterials() = runTest {
        val generations = collect(repository.trainerMaterials("trainer-1"))

        repository.createMaterial(NewMaterial("trainer-1", "Siad", description = null, media = emptyList()))

        assertEquals(2, generations.size)
    }

    @Test
    fun failedCreateDoesNotReload() = runTest {
        val generations = collect(repository.trainerMaterials("trainer-1"))
        gateway.writeResult = WriteResult.Failure(DataException.Unavailable("offline"))

        assertFailsWith<DataException.Unavailable> {
            repository.createMaterial(NewMaterial("trainer-1", "Siad", description = null, media = emptyList()))
        }

        assertEquals(1, generations.size)
    }

    @Test
    fun invalidMediaEntryIsMalformed() {
        val withoutUrl = MapValue(video.fields - MediaFirestoreFields.DOWNLOAD_URL)
        assertFailsWith<DataException.MalformedData> {
            readMaterial(validFields + (MaterialFirestoreFields.MEDIA to ArrayValue(listOf(withoutUrl))))
        }
    }

    @Test
    fun getMaterialReadsTheDocument() = runTest {
        gateway.returnDocuments(materialDocument("m1"))

        val material = repository.getMaterial("m1")

        assertEquals("Chodzenie przy nodze", material.title)
        assertEquals(listOf("materials" to "m1"), gateway.gets)
    }

    @Test
    fun missingMaterialIsNotFound() = runTest {
        assertFailsWith<DataException.NotFound> { repository.getMaterial("m1") }
    }

    @Test
    fun malformedMaterialFailsToLoad() = runTest {
        gateway.returnDocuments(materialDocument("m1", validFields - MaterialFirestoreFields.TITLE))

        assertFailsWith<DataException.MalformedData> { repository.getMaterial("m1") }
    }

    @Test
    fun deleteMaterialDeletesTheDocumentReloadsAndAnnouncesTheDeletion() = runTest {
        val generations = collect(repository.trainerMaterials("trainer-1"))
        val deletions = collect(repository.materialDeletions)

        repository.deleteMaterial("m1")

        assertEquals(FakeFirestoreGateway.Write("delete", "materials", "m1", null), gateway.writes.single())
        assertEquals(2, generations.size)
        assertEquals(1, deletions.size)
    }

    @Test
    fun failedDeleteThrowsWithoutReloadOrDeletion() = runTest {
        val generations = collect(repository.trainerMaterials("trainer-1"))
        val deletions = collect(repository.materialDeletions)
        gateway.writeResult = WriteResult.Failure(DataException.Unavailable("offline"))

        assertFailsWith<DataException.Unavailable> { repository.deleteMaterial("m1") }

        assertEquals(1, generations.size)
        assertEquals(0, deletions.size)
    }

    @Test
    fun updateMaterialWritesTheEditableFieldsReloadsAndAnnouncesTheUpdate() = runTest {
        val generations = collect(repository.trainerMaterials("trainer-1"))
        val updates = collect(repository.materialUpdates)

        repository.updateMaterial("m1", "Siad przy nodze", description = null, media = listOf(videoItem))

        val write = gateway.writes.single()
        assertEquals("update", write.operation)
        assertEquals("m1", write.id)
        assertEquals(
            mapOf(
                MaterialFirestoreFields.TITLE to StringValue("Siad przy nodze"),
                MaterialFirestoreFields.DESCRIPTION to NullValue,
                MaterialFirestoreFields.MEDIA to ArrayValue(listOf(video)),
                MaterialFirestoreFields.UPDATED_AT to ServerTimestamp
            ),
            write.fields
        )
        assertEquals(2, generations.size)
        assertEquals(listOf("m1"), updates)
    }

    @Test
    fun failedUpdateThrowsWithoutReloadOrUpdate() = runTest {
        val generations = collect(repository.trainerMaterials("trainer-1"))
        val updates = collect(repository.materialUpdates)
        gateway.writeResult = WriteResult.Failure(DataException.Unavailable("offline"))

        assertFailsWith<DataException.Unavailable> { repository.updateMaterial("m1", "Siad", description = null, media = emptyList()) }

        assertEquals(1, generations.size)
        assertEquals(emptyList(), updates)
    }
}