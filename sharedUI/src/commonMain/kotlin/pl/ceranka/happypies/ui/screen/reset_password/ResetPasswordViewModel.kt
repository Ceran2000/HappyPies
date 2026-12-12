package pl.ceranka.happypies.ui.screen.reset_password

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.reset_password_load_failed
import happypies.sharedui.generated.resources.reset_password_save_failed
import happypies.sharedui.generated.resources.reset_password_sign_in_failed
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.firebase.auth.AuthManager
import pl.ceranka.happypies.ui.common.MIN_PASSWORD_LENGTH
import pl.ceranka.happypies.ui.common.PasswordsCheck

class ResetPasswordViewModel(
    private val authManager: AuthManager,
    private val code: String
) : ViewModel() {

    private val log = Logger.withTag("ResetPassword")

    val passwordState = TextFieldState()
    val repeatPasswordState = TextFieldState()

    private val password: String get() = passwordState.text.toString()

    private val codeStatus = MutableStateFlow<CodeStatus>(CodeStatus.Loading)
    private val form = MutableStateFlow(NewPasswordForm.INITIAL)
    private val passwordsCheck = snapshotFlow { PasswordsCheck.of(passwordState.text, repeatPasswordState.text) }

    val uiState: StateFlow<ResetPasswordUiState> =
        combine(codeStatus, form, passwordsCheck) { codeStatus, form, passwordsCheck ->
            codeStatus.toUiState(form, passwordsCheck)
        }
            .stateIn(viewModelScope, SharingStarted.Lazily, ResetPasswordUiState.Loading)

    fun onRetryClick() {
        verifyCode()
    }

    private fun verifyCode() {
        codeStatus.update { CodeStatus.Loading }
        viewModelScope.launch {
            val status = try {
                CodeStatus.Valid(authManager.verifyPasswordResetCode(code))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.e(e) { "Verifying the password reset code failed" }
                CodeStatus.LoadError(Res.string.reset_password_load_failed)
            }
            codeStatus.update { status }
        }
    }

    fun onSaveClick() {
        if (password.length < MIN_PASSWORD_LENGTH) {
            form.update { it.copy(isPasswordTooShort = true, saveErrorMessage = null) }
            return
        }
        form.update { it.copy(isSaving = true, isPasswordTooShort = false, saveErrorMessage = null) }
        viewModelScope.launch {
            val email = resetPassword() ?: return@launch
            signIn(email)
        }
    }

    // Returns the email from the code (not from the screen state); null when the reset failed and the error is shown.
    private suspend fun resetPassword(): String? =
        try {
            val email = authManager.verifyPasswordResetCode(code)
            authManager.confirmPasswordReset(code, password)
            email
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.e(e) { "Resetting the password failed" }
            showSaveError(Res.string.reset_password_save_failed)
            null
        }

    private suspend fun signIn(email: String) {
        try {
            authManager.signIn(email, password)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.e(e) { "Signing in after resetting the password failed" }
            showSaveError(Res.string.reset_password_sign_in_failed)
        }
    }

    private fun showSaveError(message: StringResource) {
        form.update { it.copy(isSaving = false, saveErrorMessage = message) }
    }

    init {
        verifyCode()
    }
}

private sealed interface CodeStatus {
    data object Loading : CodeStatus

    data class LoadError(val message: StringResource) : CodeStatus

    data class Valid(val email: String) : CodeStatus
}

private fun CodeStatus.toUiState(form: NewPasswordForm, passwordsCheck: PasswordsCheck) = when (this) {
    CodeStatus.Loading -> ResetPasswordUiState.Loading
    is CodeStatus.LoadError -> ResetPasswordUiState.LoadError(message)
    is CodeStatus.Valid -> ResetPasswordUiState.Ready(email, form, passwordsCheck)
}