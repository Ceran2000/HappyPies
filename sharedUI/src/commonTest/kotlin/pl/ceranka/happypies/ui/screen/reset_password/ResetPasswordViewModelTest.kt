package pl.ceranka.happypies.ui.screen.reset_password

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.common_password_too_short
import happypies.sharedui.generated.resources.common_passwords_differ
import happypies.sharedui.generated.resources.reset_password_load_failed
import happypies.sharedui.generated.resources.reset_password_save_failed
import happypies.sharedui.generated.resources.reset_password_sign_in_failed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.core.DataException
import pl.ceranka.happypies.fakes.FakeAuthManager
import pl.ceranka.happypies.ui.common.PasswordsCheck
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ResetPasswordViewModelTest {

    private val authManager = FakeAuthManager().apply { passwordResetAccountEmail = EMAIL }

    private val ready = ResetPasswordUiState.Ready(
        email = EMAIL,
        form = NewPasswordForm.INITIAL,
        passwordsCheck = PasswordsCheck.INCOMPLETE
    )

    private val filled = ready.copy(passwordsCheck = PasswordsCheck.MATCH)

    private val saving = filled.copy(form = NewPasswordForm.INITIAL.copy(isSaving = true))

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel() = ResetPasswordViewModel(authManager, CODE).also { viewModel ->
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun ResetPasswordViewModel.fillPasswords(password: String = PASSWORD, repeated: String = password) {
        passwordState.setTextAndPlaceCursorAtEnd(password)
        repeatPasswordState.setTextAndPlaceCursorAtEnd(repeated)
        Snapshot.sendApplyNotifications()
    }

    private fun failedToSave(message: StringResource) =
        filled.copy(form = NewPasswordForm.INITIAL.copy(saveErrorMessage = message))

    @Test
    fun verifiesTheCodeAndShowsTheAccountEmail() = runTest {
        val viewModel = viewModel()

        assertEquals(ready, viewModel.uiState.value)
        assertEquals(listOf(CODE), authManager.verifiedPasswordResetCodes)
    }

    @Test
    fun showsAnErrorForALinkThatDoesNotWork() = runTest {
        authManager.verifyPasswordResetCodeError = IllegalStateException("expired action code")

        assertEquals(ResetPasswordUiState.LoadError(Res.string.reset_password_load_failed), viewModel().uiState.value)
    }

    @Test
    fun retriesAfterALoadError() = runTest {
        authManager.verifyPasswordResetCodeError = DataException.Unavailable("offline")
        val viewModel = viewModel()
        authManager.verifyPasswordResetCodeError = null

        viewModel.onRetryClick()

        assertEquals(ready, viewModel.uiState.value)
    }

    @Test
    fun disablesSavingWhilePasswordsAreEmpty() {
        assertFalse(ready.saveButtonEnabled)
        assertNull(ready.repeatPasswordErrorMessage)
    }

    @Test
    fun enablesSavingWhenPasswordsMatch() = runTest {
        val viewModel = viewModel()

        viewModel.fillPasswords()

        assertEquals(filled, viewModel.uiState.value)
        assertTrue(filled.saveButtonEnabled)
    }

    @Test
    fun showsThatPasswordsDiffer() = runTest {
        val viewModel = viewModel()
        val differ = ready.copy(passwordsCheck = PasswordsCheck.DIFFER)

        viewModel.fillPasswords(repeated = "inne-haslo")

        assertEquals(differ, viewModel.uiState.value)
        assertFalse(differ.saveButtonEnabled)
        assertEquals(Res.string.common_passwords_differ, differ.repeatPasswordErrorMessage)
    }

    @Test
    fun locksTheFormWhileSaving() {
        assertFalse(saving.saveButtonEnabled)
        assertTrue(saving.saveButtonLoading)
        assertFalse(saving.passwordFieldsEnabled)
        assertFalse(saving.backButtonEnabled)
    }

    @Test
    fun rejectsAShortPassword() = runTest {
        val viewModel = viewModel()
        val tooShort = filled.copy(form = NewPasswordForm.INITIAL.copy(isPasswordTooShort = true))
        viewModel.fillPasswords(password = "1234567")

        viewModel.onSaveClick()

        assertEquals(tooShort, viewModel.uiState.value)
        assertEquals(Res.string.common_password_too_short, tooShort.repeatPasswordErrorMessage)
        assertEquals(emptyList(), authManager.confirmedPasswordResets)
    }

    @Test
    fun savesTheNewPasswordAndSignsIn() = runTest {
        val viewModel = viewModel()
        viewModel.fillPasswords()

        viewModel.onSaveClick()

        assertEquals(listOf(CODE to PASSWORD), authManager.confirmedPasswordResets)
        assertEquals(listOf(EMAIL to PASSWORD), authManager.signIns)
        assertEquals(saving, viewModel.uiState.value)
    }

    @Test
    fun showsAnErrorWhenTheCodeStopsWorkingBeforeSaving() = runTest {
        val viewModel = viewModel()
        viewModel.fillPasswords()
        authManager.verifyPasswordResetCodeError = IllegalStateException("expired action code")

        viewModel.onSaveClick()

        assertEquals(failedToSave(Res.string.reset_password_save_failed), viewModel.uiState.value)
        assertEquals(emptyList(), authManager.confirmedPasswordResets)
    }

    @Test
    fun showsAnErrorWhenSavingFails() = runTest {
        authManager.confirmPasswordResetError = DataException.Unavailable("offline")
        val viewModel = viewModel()
        viewModel.fillPasswords()

        viewModel.onSaveClick()

        assertEquals(failedToSave(Res.string.reset_password_save_failed), viewModel.uiState.value)
        assertEquals(emptyList(), authManager.signIns)
    }

    @Test
    fun asksToSignInWhenSigningInFailsAfterSaving() = runTest {
        authManager.signInError = DataException.Unavailable("offline")
        val viewModel = viewModel()
        viewModel.fillPasswords()

        viewModel.onSaveClick()

        assertEquals(failedToSave(Res.string.reset_password_sign_in_failed), viewModel.uiState.value)
    }

    private companion object {
        const val CODE = "oob-code-123"
        const val EMAIL = "ewa@przyklad.pl"
        const val PASSWORD = "nowe-haslo"
    }
}