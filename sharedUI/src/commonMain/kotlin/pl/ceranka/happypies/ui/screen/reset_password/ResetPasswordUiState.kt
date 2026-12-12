package pl.ceranka.happypies.ui.screen.reset_password

import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.common_password_too_short
import happypies.sharedui.generated.resources.common_passwords_differ
import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.ui.common.PasswordsCheck

sealed interface ResetPasswordUiState {
    data object Loading : ResetPasswordUiState

    data class LoadError(val message: StringResource) : ResetPasswordUiState

    data class Ready(
        val email: String,
        val form: NewPasswordForm,
        val passwordsCheck: PasswordsCheck
    ) : ResetPasswordUiState {
        val passwordFieldsEnabled: Boolean get() = !form.isSaving

        val backButtonEnabled: Boolean get() = !form.isSaving

        val saveButtonEnabled: Boolean get() = !form.isSaving && passwordsCheck == PasswordsCheck.MATCH

        val saveButtonLoading: Boolean get() = form.isSaving

        val repeatPasswordErrorMessage: StringResource? get() = when {
            passwordsCheck == PasswordsCheck.DIFFER -> Res.string.common_passwords_differ
            form.isPasswordTooShort -> Res.string.common_password_too_short
            else -> null
        }

        val saveErrorMessage: StringResource? get() = form.saveErrorMessage
    }
}

data class NewPasswordForm(
    val isSaving: Boolean,
    val isPasswordTooShort: Boolean,
    val saveErrorMessage: StringResource?
) {
    companion object {
        val INITIAL = NewPasswordForm(
            isSaving = false,
            isPasswordTooShort = false,
            saveErrorMessage = null
        )
    }
}