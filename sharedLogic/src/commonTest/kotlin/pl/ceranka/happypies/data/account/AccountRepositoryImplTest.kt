package pl.ceranka.happypies.data.account

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import pl.ceranka.happypies.core.DataException
import pl.ceranka.happypies.core.ListenerHandle
import pl.ceranka.happypies.data.user.UserFirestoreFields
import pl.ceranka.happypies.data.user.UserRole
import pl.ceranka.happypies.firebase.auth.AuthManager
import pl.ceranka.happypies.firebase.auth.AuthStateListener
import pl.ceranka.happypies.firebase.auth.AuthUser
import pl.ceranka.happypies.firebase.firestore.FakeFirestoreGateway
import pl.ceranka.happypies.firebase.firestore.FirestoreDocument
import pl.ceranka.happypies.firebase.firestore.FirestoreValue
import pl.ceranka.happypies.firebase.firestore.FirestoreValue.StringValue
import pl.ceranka.happypies.firebase.firestore.DocumentResult
import pl.ceranka.happypies.firebase.functions.FakeFunctionsGateway
import pl.ceranka.happypies.firebase.functions.FunctionCallResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Notifies listeners at once on every change of [authUser], like Firebase Auth. */
private class FakeAuthManager : AuthManager {
    var signOutCount = 0
    private val listeners = mutableListOf<AuthStateListener>()

    override var authUser: AuthUser? = null
        set(value) {
            field = value
            if (!listenersPaused) listeners.toList().forEach { it.onAuthStateChanged() }
        }

    /** Changes the user before the listeners hear about it, as when Firebase notifies them on another thread. */
    fun changeUserUnnoticed(user: AuthUser?) {
        listenersPaused = true
        authUser = user
        listenersPaused = false
    }

    private var listenersPaused = false

    override suspend fun signIn(email: String, password: String) {
        authUser = AuthUser("uid-1", email)
    }

    override suspend fun signOut() {
        signOutCount++
        authUser = null
    }

    override suspend fun sendPasswordResetEmail(email: String) = Unit

    override suspend fun verifyPasswordResetCode(code: String) = "uid-1@przyklad.pl"

    override suspend fun confirmPasswordReset(code: String, newPassword: String) = Unit

    override fun addAuthStateListener(listener: AuthStateListener): ListenerHandle {
        listeners += listener
        listener.onAuthStateChanged()
        return ListenerHandle { listeners -= listener }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AccountRepositoryImplTest {

    private val auth = FakeAuthManager()
    private val gateway = FakeFirestoreGateway()
    private val functions = FakeFunctionsGateway()
    private val jan = AuthUser("uid-1", "jan@przyklad.pl")
    private val account = Account("uid-1", "jan@przyklad.pl", "Jan Trener", UserRole.TRAINER)

    private val trainerFields: Map<String, FirestoreValue> = mapOf(
        UserFirestoreFields.ROLE to StringValue("TRAINER"),
        UserFirestoreFields.NAME to StringValue("Jan Trener"),
        UserFirestoreFields.EMAIL to StringValue("jan@przyklad.pl")
    )

    private fun TestScope.repository() =
        AccountRepositoryImpl(auth, gateway, functions, backgroundScope + UnconfinedTestDispatcher(testScheduler))

    private fun userDocument(fields: Map<String, FirestoreValue> = trainerFields) {
        val document = FirestoreDocument("uid-1", fields)
        gateway.emitDocument(DocumentResult.Success(document))
    }

    private fun noUserDocument() {
        gateway.emitDocument(DocumentResult.Success(null))
    }

    private fun userDocumentUnavailable() {
        gateway.emitDocument(DocumentResult.Failure(DataException.Unavailable("offline")))
    }

    private fun TestScope.rejectedWith(fields: Map<String, FirestoreValue>) {
        auth.authUser = jan
        userDocument(fields)

        assertEquals(AccountState.SignedOut(rejected = true), repository().state.value)
        assertEquals(1, auth.signOutCount)
    }

    @Test
    fun withoutAFirebaseUserIsSignedOut() = runTest {
        assertEquals(AccountState.SignedOut(), repository().state.value)
    }

    @Test
    fun aRememberedUserWithADocumentIsSignedIn() = runTest {
        auth.authUser = jan
        userDocument()

        assertEquals(AccountState.SignedIn(account), repository().state.value)
        assertEquals("users" to "uid-1", gateway.listenedDocuments.single())
    }

    @Test
    fun emailComesFromFirebaseAuth() = runTest {
        auth.authUser = jan
        userDocument(trainerFields + (UserFirestoreFields.EMAIL to StringValue("old@przyklad.pl")))

        assertEquals("jan@przyklad.pl", repository().state.value.accountOrNull?.email)
    }

    @Test
    fun missingDocumentIsRejected() = runTest {
        auth.authUser = jan
        noUserDocument()

        assertEquals(AccountState.SignedOut(rejected = true), repository().state.value)
        assertEquals(1, auth.signOutCount)
    }

    @Test
    fun missingNameIsRejected() = runTest {
        rejectedWith(trainerFields - UserFirestoreFields.NAME)
    }

    @Test
    fun invalidRoleIsRejected() = runTest {
        rejectedWith(trainerFields + (UserFirestoreFields.ROLE to StringValue("ADMIN")))
    }

    @Test
    fun deletedDocumentSignsOutAndStopsListening() = runTest {
        auth.authUser = jan
        userDocument()
        val repository = repository()

        noUserDocument()

        assertEquals(AccountState.SignedOut(rejected = true), repository.state.value)
        assertEquals(1, auth.signOutCount)
        assertTrue(gateway.documentListeners.isEmpty())
    }

    @Test
    fun changedNameUpdatesTheAccount() = runTest {
        auth.authUser = jan
        userDocument()
        val repository = repository()

        userDocument(trainerFields + (UserFirestoreFields.NAME to StringValue("Jan Kowalski")))

        assertEquals(AccountState.SignedIn(account.copy(name = "Jan Kowalski")), repository.state.value)
    }

    @Test
    fun permissionLostOnSignOutIsNotARejection() = runTest {
        auth.authUser = jan
        userDocument()
        val repository = repository()

        auth.changeUserUnnoticed(null)
        gateway.emitDocument(DocumentResult.Failure(DataException.PermissionDenied("signed out")))

        assertEquals(0, auth.signOutCount)
        auth.authUser = null
        assertEquals(AccountState.SignedOut(), repository.state.value)
    }

    @Test
    fun offlineKeepsTheFirebaseUserAndRetryListensAgain() = runTest {
        auth.authUser = jan
        userDocumentUnavailable()
        val repository = repository()
        assertIs<DataException.Unavailable>(assertIs<AccountState.Unavailable>(repository.state.value).error)
        assertEquals(0, auth.signOutCount)

        userDocument()
        repository.retry()

        assertEquals(AccountState.SignedIn(account), repository.state.value)
        assertEquals(2, gateway.listenedDocuments.size)
    }

    @Test
    fun retryAfterTheUserSignedOutChangesNothing() = runTest {
        auth.authUser = jan
        userDocumentUnavailable()
        val repository = repository()
        auth.authUser = null

        userDocument()
        repository.retry()

        assertEquals(AccountState.SignedOut(), repository.state.value)
    }

    @Test
    fun signingInMakesTheAccountSignedIn() = runTest {
        val repository = repository()
        userDocument()

        auth.authUser = jan

        assertEquals(AccountState.SignedIn(account), repository.state.value)
    }

    @Test
    fun signingOutEndsSignedOutAndStopsListening() = runTest {
        auth.authUser = jan
        userDocument()
        val repository = repository()

        auth.authUser = null

        assertEquals(AccountState.SignedOut(), repository.state.value)
        assertTrue(gateway.documentListeners.isEmpty())
    }

    @Test
    fun signingInAfterARejectionClearsIt() = runTest {
        auth.authUser = jan
        noUserDocument()
        val repository = repository()
        assertEquals(AccountState.SignedOut(rejected = true), repository.state.value)

        userDocument()
        auth.authUser = jan

        assertEquals(AccountState.SignedIn(account), repository.state.value)
    }

    @Test
    fun deleteAccountCallsTheFunctionWithoutData() = runTest {
        repository().deleteAccount()

        assertEquals(listOf(FakeFunctionsGateway.Call("deleteAccount", emptyMap())), functions.calls)
    }

    @Test
    fun rejectedDeleteAccountIsAnUnknownError() = runTest {
        functions.result = FunctionCallResult.Rejected("something-new")

        assertFailsWith<DataException.Unknown> { repository().deleteAccount() }
    }
}