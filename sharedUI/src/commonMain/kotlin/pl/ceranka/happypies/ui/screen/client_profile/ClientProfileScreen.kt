package pl.ceranka.happypies.ui.screen.client_profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.client_profile_add_dog
import happypies.sharedui.generated.resources.client_profile_delete_account
import happypies.sharedui.generated.resources.client_profile_delete_account_message
import happypies.sharedui.generated.resources.client_profile_delete_account_title
import happypies.sharedui.generated.resources.client_profile_dog_breed_label
import happypies.sharedui.generated.resources.client_profile_dog_name_label
import happypies.sharedui.generated.resources.client_profile_dogs_hint
import happypies.sharedui.generated.resources.client_profile_dogs_title
import happypies.sharedui.generated.resources.client_profile_remove_dog
import happypies.sharedui.generated.resources.client_profile_title
import happypies.sharedui.generated.resources.common_cancel
import happypies.sharedui.generated.resources.common_delete
import happypies.sharedui.generated.resources.common_logout
import happypies.sharedui.generated.resources.common_logout_description
import happypies.sharedui.generated.resources.common_logout_dialog_title
import happypies.sharedui.generated.resources.common_save
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import pl.ceranka.happypies.ui.component.CenteredProgress
import pl.ceranka.happypies.ui.component.ErrorWithRetry
import pl.ceranka.happypies.ui.component.HappyPiesAppBar
import pl.ceranka.happypies.ui.component.InitialsAvatar
import pl.ceranka.happypies.ui.component.SectionLabel
import pl.ceranka.happypies.ui.component.SignedInScreenScaffold
import pl.ceranka.happypies.ui.component.dashedBorder
import pl.ceranka.happypies.ui.component.filledFieldColors
import pl.ceranka.happypies.ui.util.EventEffect
import pl.ceranka.happypies.ui.util.SnackbarEffect
import pl.ceranka.happypies.ui.util.clearFocusOnTap

@Composable
fun ClientProfileScreen(clientId: String, onClose: () -> Unit, onLogoutClick: () -> Unit) {
    val viewModel = koinViewModel<ClientProfileViewModel> { parametersOf(clientId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val deleteAccountDialogState by viewModel.deleteAccountDialogState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    EventEffect(viewModel.closeScreen) { onClose() }
    SnackbarEffect(viewModel.snackbarMessages, snackbarHostState)

    if (deleteAccountDialogState.showDialog) {
        DeleteAccountDialog(
            buttonsEnabled = deleteAccountDialogState.buttonsEnabled,
            dismissible = deleteAccountDialogState.dismissible,
            showProgress = deleteAccountDialogState.showProgress,
            onDismiss = viewModel::onDeleteAccountDismiss,
            onConfirmClick = viewModel::onDeleteAccountConfirmClick
        )
    }

    when (val state = uiState) {
        ClientProfileUiState.Loading -> ClientProfileLayout(snackbarHostState, onBackClick = onClose) {
            CenteredProgress()
        }
        is ClientProfileUiState.Error -> ClientProfileLayout(snackbarHostState, onBackClick = onClose) {
            ErrorWithRetry(stringResource(state.message), onRetry = viewModel::onRetryClick)
        }
        is ClientProfileUiState.ShowContent -> ClientProfileLayout(
            snackbarHostState = snackbarHostState,
            onBackClick = onClose,
            actions = { SaveAction(showProgress = state.showSaveProgress, enabled = state.saveButtonEnabled, onClick = viewModel::onSaveClick) }
        ) {
            ProfileContent(
                content = state,
                clientId = clientId,
                onAddDogClick = viewModel::onAddDogClick,
                onRemoveDogClick = viewModel::onRemoveDogClick,
                onLogoutClick = onLogoutClick,
                onDeleteAccountClick = viewModel::onDeleteAccountClick
            )
        }
    }
}

@Composable
private fun ClientProfileLayout(
    snackbarHostState: SnackbarHostState,
    onBackClick: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    SignedInScreenScaffold(
        topBar = {
            HappyPiesAppBar(
                title = { Text(stringResource(Res.string.client_profile_title)) },
                onBackClick = onBackClick,
                actions = actions
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .clearFocusOnTap()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content
        )
    }
}

@Composable
private fun SaveAction(showProgress: Boolean, enabled: Boolean, onClick: () -> Unit) {
    if (showProgress) {
        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.padding(horizontal = 16.dp).size(24.dp))
    } else {
        TextButton(onClick = onClick, enabled = enabled) {
            Text(stringResource(Res.string.common_save))
        }
    }
}

@Composable
private fun ProfileContent(
    content: ClientProfileUiState.ShowContent,
    clientId: String,
    onAddDogClick: () -> Unit,
    onRemoveDogClick: (key: Long) -> Unit,
    onLogoutClick: () -> Unit,
    onDeleteAccountClick: () -> Unit
) {
    ProfileCard(name = content.name, email = content.email, clientId = clientId)
    SectionLabel(Res.string.client_profile_dogs_title)
    content.dogRows.forEach { row ->
        key(row.key) {
            DogRowFields(row = row, nameErrorMessage = content.nameErrorMessage(row), onRemoveClick = { onRemoveDogClick(row.key) })
        }
    }
    AddDogButton(onClick = onAddDogClick)
    Text(
        text = stringResource(Res.string.client_profile_dogs_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.size(8.dp))
    LogoutButton(onLogoutClick = onLogoutClick)
    TextButton(onClick = onDeleteAccountClick, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(Res.string.client_profile_delete_account), color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun ProfileCard(name: String, email: String, clientId: String) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            InitialsAvatar(name = name, colorKey = clientId)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(text = name, style = MaterialTheme.typography.titleMedium)
                Text(text = email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun DogRowFields(row: DogRow, nameErrorMessage: StringResource?, onRemoveClick: () -> Unit) {
    val colors = filledFieldColors()
    val keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next)
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            state = row.nameState,
            label = { Text(stringResource(Res.string.client_profile_dog_name_label)) },
            isError = nameErrorMessage != null,
            supportingText = nameErrorMessage?.let { error -> { Text(stringResource(error)) } },
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = keyboardOptions,
            colors = colors,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            state = row.breedState,
            label = { Text(stringResource(Res.string.client_profile_dog_breed_label)) },
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = keyboardOptions,
            colors = colors,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onRemoveClick, modifier = Modifier.padding(top = 8.dp)) {
            Icon(Icons.Rounded.Remove, contentDescription = stringResource(Res.string.client_profile_remove_dog))
        }
    }
}

@Composable
private fun AddDogButton(onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(vertical = 14.dp),
        modifier = Modifier.fillMaxWidth().dashedBorder(MaterialTheme.colorScheme.outline, cornerRadius = 26.dp)
    ) {
        Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.size(8.dp))
        Text(stringResource(Res.string.client_profile_add_dog), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
    }
}

@Composable
private fun LogoutButton(onLogoutClick: () -> Unit) {
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text(stringResource(Res.string.common_logout_dialog_title)) },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutDialog = false
                    onLogoutClick()
                }) {
                    Text(stringResource(Res.string.common_logout))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(stringResource(Res.string.common_cancel))
                }
            }
        )
    }
    OutlinedButton(onClick = { showLogoutDialog = true }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(Res.string.common_logout_description))
    }
}

@Composable
private fun DeleteAccountDialog(
    buttonsEnabled: Boolean,
    dismissible: Boolean,
    showProgress: Boolean,
    onDismiss: () -> Unit,
    onConfirmClick: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = dismissible, dismissOnClickOutside = dismissible),
        title = { Text(stringResource(Res.string.client_profile_delete_account_title)) },
        text = { Text(stringResource(Res.string.client_profile_delete_account_message)) },
        confirmButton = {
            TextButton(onClick = onConfirmClick, enabled = buttonsEnabled) {
                if (showProgress) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(Res.string.common_delete), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = buttonsEnabled) {
                Text(stringResource(Res.string.common_cancel))
            }
        }
    )
}