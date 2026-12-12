package pl.ceranka.happypies.ui.screen.forgot_password

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.forgot_password_send_failed
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import pl.ceranka.happypies.core.DataException
import pl.ceranka.happypies.fakes.FakeAuthManager
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ForgotPasswordViewModelTest {

    private val authManager = FakeAuthManager()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(email: String = EMAIL) = ForgotPasswordViewModel(authManager, email)

    private fun ForgotPasswordViewModel.type(email: String) {
        emailState.setTextAndPlaceCursorAtEnd(email)
        Snapshot.sendApplyNotifications()
    }

    @Test
    fun startsWithTheEmailFromTheLoginScreen() {
        val viewModel = viewModel()

        assertEquals(EMAIL, viewModel.emailState.text.toString())
        assertTrue(viewModel.uiState.value.sendButtonEnabled)
    }

    @Test
    fun disablesSendingWithoutAnEmail() {
        val viewModel = viewModel(email = "")

        assertFalse(viewModel.uiState.value.sendButtonEnabled)
    }

    @Test
    fun enablesSendingAfterTypingAnEmail() {
        val viewModel = viewModel(email = "")

        viewModel.type(EMAIL)

        assertTrue(viewModel.uiState.value.sendButtonEnabled)
    }

    @Test
    fun disablesSendingForBlankInput() {
        val viewModel = viewModel(email = "")

        viewModel.type("  ")

        assertFalse(viewModel.uiState.value.sendButtonEnabled)
    }

    @Test
    fun locksTheScreenWhileSending() {
        val sending = ForgotPasswordUiState.INITIAL.copy(sendStatus = SendStatus.SENDING, emailFilled = true)

        assertFalse(sending.sendButtonEnabled)
        assertTrue(sending.sendButtonLoading)
        assertFalse(sending.emailFieldEnabled)
        assertFalse(sending.backButtonEnabled)
    }

    @Test
    fun showsTheSendingStateUntilTheEmailIsSent() {
        authManager.pendingPasswordResetEmail = CompletableDeferred()
        val viewModel = viewModel()

        viewModel.onSendClick()

        assertEquals(SendStatus.SENDING, viewModel.uiState.value.sendStatus)
    }

    @Test
    fun sendsTheResetEmailToTheTrimmedAddress() {
        val viewModel = viewModel(email = "")
        viewModel.type(" $EMAIL ")

        viewModel.onSendClick()

        assertEquals(listOf(EMAIL), authManager.passwordResetEmails)
        assertTrue(viewModel.uiState.value.isSent)
        assertEquals(EMAIL, viewModel.email)
    }

    @Test
    fun showsAnErrorWhenSendingFails() {
        authManager.sendPasswordResetError = DataException.Unavailable("offline")
        val viewModel = viewModel()

        viewModel.onSendClick()

        val expected = ForgotPasswordUiState.INITIAL.copy(emailFilled = true, sendErrorMessage = Res.string.forgot_password_send_failed)
        assertEquals(expected, viewModel.uiState.value)
    }

    @Test
    fun clearsTheErrorOnTheNextAttempt() {
        authManager.sendPasswordResetError = DataException.Unavailable("offline")
        val viewModel = viewModel()
        viewModel.onSendClick()
        authManager.sendPasswordResetError = null

        viewModel.onSendClick()

        assertEquals(ForgotPasswordUiState.INITIAL.copy(sendStatus = SendStatus.SENT, emailFilled = true), viewModel.uiState.value)
    }

    private companion object {
        const val EMAIL = "anna@przyklad.pl"
    }
}