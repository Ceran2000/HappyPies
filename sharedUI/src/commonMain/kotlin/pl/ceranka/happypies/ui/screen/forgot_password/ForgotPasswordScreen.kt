package pl.ceranka.happypies.ui.screen.forgot_password

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.common_back_to_login
import happypies.sharedui.generated.resources.forgot_password_email_label
import happypies.sharedui.generated.resources.forgot_password_info
import happypies.sharedui.generated.resources.forgot_password_send
import happypies.sharedui.generated.resources.forgot_password_sent_message
import happypies.sharedui.generated.resources.forgot_password_sent_title
import happypies.sharedui.generated.resources.forgot_password_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import pl.ceranka.happypies.ui.component.HappyPiesAppBar
import pl.ceranka.happypies.ui.component.MessageScreen
import pl.ceranka.happypies.ui.component.ProgressButton
import pl.ceranka.happypies.ui.component.filledFieldColors
import pl.ceranka.happypies.ui.util.clearFocusOnTap

@Composable
fun ForgotPasswordScreen(
    email: String,
    onBack: () -> Unit,
    onBackToLogin: () -> Unit
) {
    val viewModel = koinViewModel<ForgotPasswordViewModel> { parametersOf(email) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    if (uiState.isSent) {
        MessageScreen(
            icon = Icons.Rounded.MarkEmailRead,
            title = stringResource(Res.string.forgot_password_sent_title),
            message = stringResource(Res.string.forgot_password_sent_message, viewModel.email),
            buttonText = stringResource(Res.string.common_back_to_login),
            onButtonClick = onBackToLogin,
            onBack = onBack
        )
    } else {
        ForgotPasswordContent(
            emailState = viewModel.emailState,
            uiState = uiState,
            onSendClick = viewModel::onSendClick,
            onBack = onBack
        )
    }
}

@Composable
private fun ForgotPasswordContent(
    emailState: TextFieldState,
    uiState: ForgotPasswordUiState,
    onSendClick: () -> Unit,
    onBack: () -> Unit
) {
    val focusManager = LocalFocusManager.current

    Scaffold(
        topBar = {
            HappyPiesAppBar(
                title = { Text(stringResource(Res.string.forgot_password_title)) },
                onBackClick = onBack,
                backButtonEnabled = uiState.backButtonEnabled
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                ProgressButton(
                    text = stringResource(Res.string.forgot_password_send),
                    isLoading = uiState.sendButtonLoading,
                    enabled = uiState.sendButtonEnabled,
                    onClick = onSendClick
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .clearFocusOnTap()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = stringResource(Res.string.forgot_password_info),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                state = emailState,
                label = { Text(stringResource(Res.string.forgot_password_email_label), fontWeight = FontWeight.Bold) },
                labelPosition = TextFieldLabelPosition.Above(),
                lineLimits = TextFieldLineLimits.SingleLine,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
                onKeyboardAction = { if (uiState.sendButtonEnabled) onSendClick() else focusManager.clearFocus() },
                enabled = uiState.emailFieldEnabled,
                colors = filledFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            uiState.sendErrorMessage?.let { error ->
                Text(text = stringResource(error), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}