package pl.ceranka.happypies.data.account

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import pl.ceranka.happypies.core.DataException
import pl.ceranka.happypies.data.user.UserFirestoreFields
import pl.ceranka.happypies.data.user.UserRole
import pl.ceranka.happypies.firebase.auth.AuthManager
import pl.ceranka.happypies.firebase.auth.AuthUser
import pl.ceranka.happypies.firebase.auth.authUserFlow
import pl.ceranka.happypies.firebase.firestore.DocumentReader
import pl.ceranka.happypies.firebase.firestore.FirestoreDocument
import pl.ceranka.happypies.firebase.firestore.FirestoreGateway
import pl.ceranka.happypies.firebase.firestore.documentFlow
import pl.ceranka.happypies.firebase.functions.FunctionCallResult
import pl.ceranka.happypies.firebase.functions.FunctionsGateway

private typealias Fields = UserFirestoreFields

@OptIn(ExperimentalCoroutinesApi::class)
class AccountRepositoryImpl(
    private val authManager: AuthManager,
    private val gateway: FirestoreGateway,
    private val functions: FunctionsGateway,
    scope: CoroutineScope
) : AccountRepository {

    private val log = Logger.withTag("Account")

    private val retries = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    override val state: StateFlow<AccountState> =
        combine(
            authManager.authUserFlow,
            retries.onStart { emit(Unit) }
        ) { user, _ -> user }
            .flatMapLatest { user -> if (user == null) flowOf(AccountState.SignedOut()) else accountStateOf(user) }
            // The sign-out after a rejection must not replace SignedOut(rejected).
            .distinctUntilChanged { old, new -> old is AccountState.SignedOut && new is AccountState.SignedOut }
            .stateIn(scope, SharingStarted.Eagerly, AccountState.Loading)

    override fun retry() {
        retries.tryEmit(Unit)
    }

    override suspend fun deleteAccount() {
        when (val result = functions.call(AccountFunctions.DELETE_ACCOUNT, emptyMap())) {
            is FunctionCallResult.Success -> Unit
            is FunctionCallResult.Rejected -> throw DataException.Unknown("${AccountFunctions.DELETE_ACCOUNT} rejected with an unknown reason '${result.reason}'")
            is FunctionCallResult.Failure -> throw result.error
        }
    }

    // Listens, so a client deleted by the trainer is signed out at once.
    private fun accountStateOf(user: AuthUser): Flow<AccountState> =
        gateway.documentFlow(Fields.COLLECTION, user.uid)
            .map<FirestoreDocument?, AccountState> { document ->
                AccountState.SignedIn(
                    account = accountOf(
                        user = user,
                        document = document ?: throw DataException.NotFound("User ${user.uid} does not exist"))
                )
            }
            .onStart { emit(AccountState.Loading) }
            .catch { e ->
                if (e !is Exception) throw e
                // The session ended meanwhile, e.g. the listener lost its permission on sign-out.
                if (user != authManager.authUser) return@catch
                log.w(e) { "Loading the account of ${user.uid} failed" }
                if (e.unusable) {
                    emit(AccountState.SignedOut(rejected = true))
                    signOutOfFirebase()
                } else {
                    emit(AccountState.Unavailable(e))
                }
            }

    private fun accountOf(user: AuthUser, document: FirestoreDocument): Account {
        val reader = DocumentReader(Fields.COLLECTION, document)
        return Account(
            uid = user.uid,
            email = user.email,
            name = reader.requireString(Fields.NAME),
            role = reader.requireEnum(Fields.ROLE, UserRole.entries)
        )
    }

    private suspend fun signOutOfFirebase() {
        try {
            authManager.signOut()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.w(e) { "Firebase sign-out failed" }
        }
    }
}

private val Exception.unusable: Boolean get() = this is DataException.NotFound || this is DataException.MalformedData || this is DataException.PermissionDenied