package pl.ceranka.happypies.ui.screen.forgot_password

import org.jetbrains.compose.resources.StringResource

data class ForgotPasswordUiState(
    val sendStatus: SendStatus,
    val emailFilled: Boolean,
    val sendErrorMessage: StringResource?
) {
    val emailFieldEnabled: Boolean get() = sendStatus == SendStatus.IDLE

    val backButtonEnabled: Boolean get() = sendStatus != SendStatus.SENDING

    val sendButtonEnabled: Boolean get() = sendStatus == SendStatus.IDLE && emailFilled

    val sendButtonLoading: Boolean get() = sendStatus == SendStatus.SENDING

    val isSent: Boolean get() = sendStatus == SendStatus.SENT

    companion object {
        val INITIAL = ForgotPasswordUiState(
            sendStatus = SendStatus.IDLE,
            emailFilled = false,
            sendErrorMessage = null
        )
    }
}