package pl.ceranka.happypies.ui.screen.reset_password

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
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.common_password_hint
import happypies.sharedui.generated.resources.reset_password_message
import happypies.sharedui.generated.resources.reset_password_password_label
import happypies.sharedui.generated.resources.reset_password_repeat_password_label
import happypies.sharedui.generated.resources.reset_password_save
import happypies.sharedui.generated.resources.reset_password_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import pl.ceranka.happypies.ui.component.CenteredProgress
import pl.ceranka.happypies.ui.component.ErrorWithRetry
import pl.ceranka.happypies.ui.component.HappyPiesAppBar
import pl.ceranka.happypies.ui.component.ProgressButton
import pl.ceranka.happypies.ui.component.filledFieldColors
import pl.ceranka.happypies.ui.util.clearFocusOnTap

@Composable
fun ResetPasswordScreen(code: String, onBack: () -> Unit) {
    val viewModel = koinViewModel<ResetPasswordViewModel> { parametersOf(code) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when (val state = uiState) {
        ResetPasswordUiState.Loading -> ResetPasswordStatusLayout(onBack = onBack) {
            CenteredProgress()
        }
        is ResetPasswordUiState.LoadError -> ResetPasswordStatusLayout(onBack = onBack) {
            ErrorWithRetry(message = stringResource(state.message), onRetry = viewModel::onRetryClick)
        }
        is ResetPasswordUiState.Ready -> NewPasswordLayout(
            state = state,
            passwordState = viewModel.passwordState,
            repeatPasswordState = viewModel.repeatPasswordState,
            onSaveClick = viewModel::onSaveClick,
            onBack = onBack
        )
    }
}

@Composable
private fun ResetPasswordStatusLayout(onBack: () -> Unit, content: @Composable () -> Unit) {
    Scaffold(
        topBar = { HappyPiesAppBar(title = { Text(stringResource(Res.string.reset_password_title)) }, onBackClick = onBack) }
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
private fun NewPasswordLayout(
    state: ResetPasswordUiState.Ready,
    passwordState: TextFieldState,
    repeatPasswordState: TextFieldState,
    onSaveClick: () -> Unit,
    onBack: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val onSave = {
        focusManager.clearFocus()
        onSaveClick()
    }
    val colors = filledFieldColors()

    Scaffold(
        topBar = {
            HappyPiesAppBar(
                title = { Text(stringResource(Res.string.reset_password_title)) },
                onBackClick = onBack,
                backButtonEnabled = state.backButtonEnabled
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                ProgressButton(
                    text = stringResource(Res.string.reset_password_save),
                    isLoading = state.saveButtonLoading,
                    enabled = state.saveButtonEnabled,
                    onClick = onSave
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
                text = stringResource(Res.string.reset_password_message, state.email),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedSecureTextField(
                state = passwordState,
                label = { Text(stringResource(Res.string.reset_password_password_label), fontWeight = FontWeight.Bold) },
                labelPosition = TextFieldLabelPosition.Above(),
                supportingText = { Text(stringResource(Res.string.common_password_hint)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                enabled = state.passwordFieldsEnabled,
                colors = colors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedSecureTextField(
                state = repeatPasswordState,
                label = { Text(stringResource(Res.string.reset_password_repeat_password_label), fontWeight = FontWeight.Bold) },
                labelPosition = TextFieldLabelPosition.Above(),
                isError = state.repeatPasswordErrorMessage != null,
                supportingText = state.repeatPasswordErrorMessage?.let { error -> { Text(stringResource(error)) } },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                onKeyboardAction = { performDefaultAction ->
                    if (state.saveButtonEnabled) onSave() else performDefaultAction()
                },
                enabled = state.passwordFieldsEnabled,
                colors = colors,
                modifier = Modifier.fillMaxWidth()
            )
            state.saveErrorMessage?.let { error ->
                Text(text = stringResource(error), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}