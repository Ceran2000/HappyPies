package pl.ceranka.happypies.ui.screen.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.login_email
import happypies.sharedui.generated.resources.login_forgot_password
import happypies.sharedui.generated.resources.login_have_invitation
import happypies.sharedui.generated.resources.login_password
import happypies.sharedui.generated.resources.login_sign_in
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import pl.ceranka.happypies.ui.component.AppLogo
import pl.ceranka.happypies.ui.component.ProgressButton
import pl.ceranka.happypies.ui.component.filledFieldColors
import pl.ceranka.happypies.ui.util.clearFocusOnTap

@Composable
fun LoginScreen(
    onForgotPasswordClick: (String) -> Unit,
    onHaveInvitationClick: () -> Unit
) {
    val viewModel = koinViewModel<LoginViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LoginContent(
        emailState = viewModel.emailState,
        passwordState = viewModel.passwordState,
        uiState = uiState,
        onSignIn = viewModel::onSignIn,
        onForgotPasswordClick = { onForgotPasswordClick(viewModel.emailState.text.toString()) },
        onHaveInvitationClick = onHaveInvitationClick
    )
}

@Composable
private fun LoginContent(
    emailState: TextFieldState,
    passwordState: TextFieldState,
    uiState: LoginUiState,
    onSignIn: () -> Unit,
    onForgotPasswordClick: () -> Unit,
    onHaveInvitationClick: () -> Unit
) {
    val isLoading = uiState is LoginUiState.Loading
    val fieldsFilled by remember(emailState, passwordState) {
        derivedStateOf { emailState.text.isNotEmpty() && passwordState.text.isNotEmpty() }
    }
    val signInButtonEnabled = !isLoading && fieldsFilled
    val forgotPasswordButtonEnabled = !isLoading
    val haveInvitationButtonEnabled = !isLoading
    val showError = uiState is LoginUiState.Error

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clearFocusOnTap()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 48.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        AppLogo(modifier = Modifier.align(Alignment.CenterHorizontally))
        OutlinedTextField(
            state = emailState,
            label = { Text(stringResource(Res.string.login_email), fontWeight = FontWeight.Bold) },
            labelPosition = TextFieldLabelPosition.Above(),
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            colors = filledFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedSecureTextField(
            state = passwordState,
            label = { Text(stringResource(Res.string.login_password), fontWeight = FontWeight.Bold) },
            labelPosition = TextFieldLabelPosition.Above(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            onKeyboardAction = { performDefaultAction ->
                if (signInButtonEnabled) onSignIn() else performDefaultAction()
            },
            colors = filledFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        TextButton(
            onClick = onForgotPasswordClick,
            enabled = forgotPasswordButtonEnabled,
            modifier = Modifier.align(Alignment.End)
        ) {
            Text(stringResource(Res.string.login_forgot_password))
        }
        if (showError) {
            Text(stringResource(uiState.message), color = MaterialTheme.colorScheme.error)
        }
        ProgressButton(
            text = stringResource(Res.string.login_sign_in),
            isLoading = isLoading,
            enabled = signInButtonEnabled,
            onClick = onSignIn
        )
        TextButton(
            onClick = onHaveInvitationClick,
            enabled = haveInvitationButtonEnabled,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(stringResource(Res.string.login_have_invitation))
        }
    }
}