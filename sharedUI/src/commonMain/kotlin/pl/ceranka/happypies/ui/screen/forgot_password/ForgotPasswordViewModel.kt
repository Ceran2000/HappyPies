package pl.ceranka.happypies.ui.screen.forgot_password

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.forgot_password_send_failed
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.ceranka.happypies.firebase.auth.AuthManager

class ForgotPasswordViewModel(
    private val authManager: AuthManager,
    initialEmail: String
) : ViewModel() {

    private val log = Logger.withTag("ForgotPassword")

    val emailState = TextFieldState(initialEmail)

    val email: String get() = emailState.text.trim().toString()

    private val _uiState = MutableStateFlow(ForgotPasswordUiState.INITIAL)
    val uiState: StateFlow<ForgotPasswordUiState> = _uiState.asStateFlow()

    fun onSendClick() {
        _uiState.update { it.copy(sendStatus = SendStatus.SENDING, sendErrorMessage = null) }

        viewModelScope.launch {
            try {
                authManager.sendPasswordResetEmail(email)
                _uiState.update { it.copy(sendStatus = SendStatus.SENT) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.e(e) { "Sending the password reset email failed" }
                _uiState.update { it.copy(sendStatus = SendStatus.IDLE, sendErrorMessage = Res.string.forgot_password_send_failed) }
            }
        }
    }

    init {
        snapshotFlow { email.isNotEmpty() }
            .onEach { filled -> _uiState.update { it.copy(emailFilled = filled) } }
            .launchIn(viewModelScope)
    }
}