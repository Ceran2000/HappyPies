package pl.ceranka.happypies.data.client

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import pl.ceranka.happypies.core.DataException
import pl.ceranka.happypies.data.user.UserFirestoreFields
import pl.ceranka.happypies.data.user.UserRole
import pl.ceranka.happypies.firebase.firestore.CollectionQuery
import pl.ceranka.happypies.firebase.firestore.DocumentReader
import pl.ceranka.happypies.firebase.firestore.FirestoreDocument
import pl.ceranka.happypies.firebase.firestore.FirestoreGateway
import pl.ceranka.happypies.firebase.firestore.FirestoreValue.ArrayValue
import pl.ceranka.happypies.firebase.firestore.FirestoreValue.MapValue
import pl.ceranka.happypies.firebase.firestore.FirestoreValue.StringValue
import pl.ceranka.happypies.firebase.firestore.documentIdOrThrow
import pl.ceranka.happypies.firebase.firestore.documentOrThrow
import pl.ceranka.happypies.firebase.firestore.documentsOrThrow
import pl.ceranka.happypies.firebase.functions.FunctionCallResult
import pl.ceranka.happypies.firebase.functions.FunctionsGateway

private typealias Fields = UserFirestoreFields
private typealias Functions = ClientFunctions

class ClientRepositoryImpl(
    private val gateway: FirestoreGateway,
    private val functions: FunctionsGateway
) : ClientRepository {

    private val deleted = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val clientDeletions: Flow<Unit> = deleted

    private val updated = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val clientUpdates: Flow<Unit> = updated

    override suspend fun getClients(trainerId: String): List<Client> {
        val query = CollectionQuery(
            collection = Fields.COLLECTION,
            whereEqualTo = mapOf(
                Fields.TRAINER_ID to StringValue(trainerId),
                Fields.ROLE to StringValue(UserRole.CLIENT.name),
            ),
        )
        return gateway.query(query).documentsOrThrow().map { it.toClient() }
    }

    override suspend fun getClient(clientId: String): Client {
        val document = gateway.getDocument(Fields.COLLECTION, clientId).documentOrThrow { "Client $clientId does not exist" }
        if (DocumentReader(Fields.COLLECTION, document).requireEnum(Fields.ROLE, UserRole.entries) != UserRole.CLIENT) {
            throw DataException.NotFound("User $clientId is not a client")
        }
        return document.toClient()
    }

    override suspend fun updateDogs(clientId: String, dogs: List<Dog>) {
        val value = ArrayValue(dogs.map {
            MapValue(
                mapOf(
                    Fields.DOG_NAME to StringValue(it.name),
                    Fields.DOG_BREED to StringValue(it.breed)
                )
            )
        })
        gateway.update(Fields.COLLECTION, clientId, mapOf(Fields.DOGS to value)).documentIdOrThrow()
        updated.tryEmit(Unit)
    }

    override suspend fun delete(clientId: String) {
        when (val result = functions.call(Functions.DELETE_CLIENT, mapOf(Functions.CLIENT_ID to clientId))) {
            is FunctionCallResult.Success -> deleted.tryEmit(Unit)
            is FunctionCallResult.Rejected -> throw DataException.Unknown("${Functions.DELETE_CLIENT} rejected with an unknown reason '${result.reason}'")
            is FunctionCallResult.Failure -> throw result.error
        }
    }
}

internal fun FirestoreDocument.toClient(): Client {
    val reader = DocumentReader(Fields.COLLECTION, this)
    return Client(
        id = id,
        name = reader.requireString(Fields.NAME),
        email = reader.requireString(Fields.EMAIL),
        trainerId = reader.requireString(Fields.TRAINER_ID),
        dogs = reader.requireMapArray(Fields.DOGS).map { dog ->
            Dog(name = dog.requireString(Fields.DOG_NAME), breed = dog.requireString(Fields.DOG_BREED))
        },
    )
}