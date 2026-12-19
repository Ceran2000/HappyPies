package pl.ceranka.happypies.data.client

import kotlinx.coroutines.flow.Flow

interface ClientRepository {

    /** Emits after this app deleted a client. */
    val clientDeletions: Flow<Unit>

    /** Emits after this app updated a client. */
    val clientUpdates: Flow<Unit>

    @Throws(Exception::class)
    suspend fun getClients(trainerId: String): List<Client>

    @Throws(Exception::class)
    suspend fun getClient(clientId: String): Client

    @Throws(Exception::class)
    suspend fun updateDogs(clientId: String, dogs: List<Dog>)

    @Throws(Exception::class)
    suspend fun delete(clientId: String)
}