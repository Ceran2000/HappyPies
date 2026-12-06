package pl.ceranka.happypies.data.account

import kotlinx.coroutines.flow.StateFlow

interface AccountRepository {

    val state: StateFlow<AccountState>

    fun retry()

    /** Deletes the signed-in client's account with all their data; the account then ends as signed out. */
    @Throws(Exception::class)
    suspend fun deleteAccount()
}