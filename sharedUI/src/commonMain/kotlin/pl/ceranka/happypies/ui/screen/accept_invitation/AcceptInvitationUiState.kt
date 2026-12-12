package pl.ceranka.happypies.ui.screen.accept_invitation

import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.common_password_too_short
import happypies.sharedui.generated.resources.common_passwords_differ
import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.ui.common.PasswordsCheck
import pl.ceranka.happypies.ui.common.firstNameOf

sealed interface AcceptInvitationUiState {
    data object Loading : AcceptInvitationUiState

    data class LoadError(val message: StringResource) : AcceptInvitationUiState

    data object Expired : AcceptInvitationUiState

    data object NotCurrent : AcceptInvitationUiState

    data class Ready(
        val invitation: InvitationDetails,
        val form: RegistrationForm,
        val passwordsCheck: PasswordsCheck
    ) : AcceptInvitationUiState {
        val passwordFieldsEnabled: Boolean get() = !form.isCreating

        val backButtonEnabled: Boolean get() = !form.isCreating

        val createButtonEnabled: Boolean get() = !form.isCreating && passwordsCheck == PasswordsCheck.MATCH

        val createButtonLoading: Boolean get() = form.isCreating

        val repeatPasswordErrorMessage: StringResource? get() = when {
            passwordsCheck == PasswordsCheck.DIFFER -> Res.string.common_passwords_differ
            form.isPasswordTooShort -> Res.string.common_password_too_short
            else -> null
        }

        val createErrorMessage: StringResource? get() = form.createErrorMessage
    }
}

data class InvitationDetails(
    val name: String,
    val email: String,
    val trainerName: String,
    val expiryDate: String
) {
    val greetingName: String get() = firstNameOf(name) ?: name
}

data class RegistrationForm(
    val isCreating: Boolean,
    val isPasswordTooShort: Boolean,
    val createErrorMessage: StringResource?
) {
    companion object {
        val INITIAL = RegistrationForm(
            isCreating = false,
            isPasswordTooShort = false,
            createErrorMessage = null
        )
    }
}