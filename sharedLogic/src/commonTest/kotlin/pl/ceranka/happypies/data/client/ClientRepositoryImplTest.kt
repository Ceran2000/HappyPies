package pl.ceranka.happypies.data.client

import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import pl.ceranka.happypies.core.DataException
import pl.ceranka.happypies.data.user.UserFirestoreFields
import pl.ceranka.happypies.firebase.firestore.CollectionQuery
import pl.ceranka.happypies.firebase.firestore.FakeFirestoreGateway
import pl.ceranka.happypies.firebase.firestore.FirestoreDocument
import pl.ceranka.happypies.firebase.firestore.FirestoreValue
import pl.ceranka.happypies.firebase.firestore.FirestoreValue.ArrayValue
import pl.ceranka.happypies.firebase.firestore.FirestoreValue.MapValue
import pl.ceranka.happypies.firebase.firestore.FirestoreValue.StringValue
import pl.ceranka.happypies.firebase.functions.FakeFunctionsGateway
import pl.ceranka.happypies.firebase.functions.FunctionCallResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ClientRepositoryImplTest {

    private val gateway = FakeFirestoreGateway()
    private val functions = FakeFunctionsGateway()
    private val repository = ClientRepositoryImpl(gateway, functions)

    private val bala = MapValue(mapOf(UserFirestoreFields.DOG_NAME to StringValue("Bala"), UserFirestoreFields.DOG_BREED to StringValue("border collie")))

    private val validFields: Map<String, FirestoreValue> = mapOf(
        UserFirestoreFields.ROLE to StringValue("CLIENT"),
        UserFirestoreFields.TRAINER_ID to StringValue("trainer-1"),
        UserFirestoreFields.NAME to StringValue("Anna Kowalska"),
        UserFirestoreFields.EMAIL to StringValue("anna@przyklad.pl"),
        UserFirestoreFields.DOGS to ArrayValue(listOf(bala)),
    )

    private suspend fun readClient(fields: Map<String, FirestoreValue>): Client {
        gateway.returnDocuments(FirestoreDocument("client-1", fields))
        return repository.getClient("client-1")
    }

    @Test
    fun mapsAClientWithDogs() = runTest {
        assertEquals(
            Client("client-1", "Anna Kowalska", "anna@przyklad.pl", trainerId = "trainer-1", listOf(Dog("Bala", "border collie"))),
            readClient(validFields),
        )
        assertEquals("users" to "client-1", gateway.gets.single())
    }

    @Test
    fun queriesClientUsersOfTheTrainer() = runTest {
        repository.getClients("trainer-1")

        assertEquals(
            CollectionQuery(
                collection = "users",
                whereEqualTo = mapOf(UserFirestoreFields.TRAINER_ID to StringValue("trainer-1"), UserFirestoreFields.ROLE to StringValue("CLIENT")),
            ),
            gateway.queries.single(),
        )
    }

    @Test
    fun trainerIsNotAClient() = runTest {
        assertFailsWith<DataException.NotFound> { readClient(validFields + (UserFirestoreFields.ROLE to StringValue("TRAINER"))) }
    }

    @Test
    fun missingTrainerIsMalformed() = runTest {
        assertFailsWith<DataException.MalformedData> { readClient(validFields - UserFirestoreFields.TRAINER_ID) }
    }

    @Test
    fun missingClientIsNotFound() = runTest {
        assertFailsWith<DataException.NotFound> { repository.getClient("client-1") }
    }

    @Test
    fun updateDogsWritesOnlyTheDogsAndAnnouncesTheUpdate() = runTest {
        val updates = mutableListOf<Unit>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { repository.clientUpdates.collect { updates += it } }

        repository.updateDogs("client-1", listOf(Dog("Bala", "border collie"), Dog("Rex", "")))

        val write = gateway.writes.single()
        assertEquals("update", write.operation)
        assertEquals("users" to "client-1", write.collection to write.id)
        val rex = MapValue(mapOf(UserFirestoreFields.DOG_NAME to StringValue("Rex"), UserFirestoreFields.DOG_BREED to StringValue("")))
        assertEquals(mapOf(UserFirestoreFields.DOGS to ArrayValue(listOf(bala, rex))), write.fields)
        assertEquals(listOf(Unit), updates)
    }

    @Test
    fun deleteCallsTheFunctionWithTheClientIdAndSignalsTheDeletion() = runTest {
        val deletions = mutableListOf<Unit>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { repository.clientDeletions.collect { deletions += it } }

        repository.delete("client-1")

        assertEquals(listOf(FakeFunctionsGateway.Call("deleteClient", mapOf("clientId" to "client-1"))), functions.calls)
        assertEquals(listOf(Unit), deletions)
    }

    @Test
    fun failedDeleteThrowsTheGatewayErrorAndSignalsNothing() = runTest {
        val deletions = mutableListOf<Unit>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { repository.clientDeletions.collect { deletions += it } }
        val error = DataException.Unavailable("offline")
        functions.result = FunctionCallResult.Failure(error)

        assertSame(error, assertFailsWith<DataException.Unavailable> { repository.delete("client-1") })
        assertTrue(deletions.isEmpty())
    }

    @Test
    fun rejectedDeleteIsAnUnknownError() = runTest {
        functions.result = FunctionCallResult.Rejected("something-new")

        assertFailsWith<DataException.Unknown> { repository.delete("client-1") }
    }
}