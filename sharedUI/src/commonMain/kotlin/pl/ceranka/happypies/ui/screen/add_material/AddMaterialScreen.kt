package pl.ceranka.happypies.ui.screen.add_material

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.add_material_title
import happypies.sharedui.generated.resources.client_access_title
import happypies.sharedui.generated.resources.material_form_access
import happypies.sharedui.generated.resources.material_form_access_change
import happypies.sharedui.generated.resources.material_form_description_placeholder
import happypies.sharedui.generated.resources.material_form_save
import happypies.sharedui.generated.resources.material_form_video_size_hint
import happypies.sharedui.generated.resources.materials_client_count
import happypies.sharedui.generated.resources.materials_no_access
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import pl.ceranka.happypies.ui.component.CenteredProgress
import pl.ceranka.happypies.ui.component.ErrorWithRetry
import pl.ceranka.happypies.ui.component.HappyPiesAppBar
import pl.ceranka.happypies.ui.component.SignedInScreenScaffold
import pl.ceranka.happypies.ui.feature.material_access.ClientAccessDoneBar
import pl.ceranka.happypies.ui.feature.material_access.ClientAccessList
import pl.ceranka.happypies.ui.feature.material_access.ClientAccessUiState
import pl.ceranka.happypies.ui.feature.media_form.MediaFormFields
import pl.ceranka.happypies.ui.feature.media_form.MediaFormLayout
import pl.ceranka.happypies.ui.feature.media_form.SaveBar

@Composable
fun AddMaterialScreen(
    onSaved: () -> Unit,
    onCancel: () -> Unit
) {
    val viewModel = koinViewModel<AddMaterialViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val accessUiState by viewModel.accessUiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onSaved()
    }

    MediaFormLayout(
        title = stringResource(Res.string.add_material_title),
        cancelButtonEnabled = uiState.cancelButtonEnabled,
        onCancel = onCancel,
        bottomBar = {
            SaveBar(text = stringResource(Res.string.material_form_save), saveStatus = uiState.saveStatus, enabled = uiState.saveButtonEnabled, onSaveClick = viewModel::onSaveClick)
        }
    ) {
        MediaFormFields(
            state = uiState,
            titleState = viewModel.titleState,
            descriptionState = viewModel.descriptionState,
            descriptionPlaceholder = stringResource(Res.string.material_form_description_placeholder),
            onMediaPicked = viewModel::onMediaPicked,
            onRemoveMediaClick = viewModel::onRemoveMediaClick
        )
        Text(
            text = stringResource(Res.string.material_form_video_size_hint, uiState.maxVideoMegabytes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        AccessSection(
            clientCount = accessUiState.clientCount,
            showNoAccessLabel = accessUiState.showNoAccessLabel,
            enabled = uiState.cancelButtonEnabled,
            onClick = viewModel::onAccessClick
        )
    }

    if (accessUiState.showPicker) {
        AccessPickerDialog(
            state = accessUiState.picker,
            onDismiss = viewModel::onAccessDismiss,
            onRetryClick = viewModel::onAccessRetryClick,
            onClientClick = viewModel::onClientClick,
            onSelectAllClick = viewModel::onSelectAllClick,
            onDoneClick = viewModel::onAccessDoneClick
        )
    }
}

@Composable
private fun AccessSection(clientCount: Int, showNoAccessLabel: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = stringResource(Res.string.material_form_access), style = MaterialTheme.typography.titleSmall)
        ElevatedCard(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Rounded.Group, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text(
                    text = if (showNoAccessLabel) {
                        stringResource(Res.string.materials_no_access)
                    } else {
                        pluralStringResource(Res.plurals.materials_client_count, clientCount, clientCount)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stringResource(Res.string.material_form_access_change),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun AccessPickerDialog(
    state: ClientAccessUiState,
    onDismiss: () -> Unit,
    onRetryClick: () -> Unit,
    onClientClick: (clientId: String) -> Unit,
    onSelectAllClick: () -> Unit,
    onDoneClick: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            SignedInScreenScaffold(
                topBar = {
                    HappyPiesAppBar(title = { Text(stringResource(Res.string.client_access_title)) }, onBackClick = onDismiss)
                },
                bottomBar = {
                    when (state) {
                        ClientAccessUiState.Loading, is ClientAccessUiState.LoadError -> Unit
                        is ClientAccessUiState.ShowContent -> ClientAccessDoneBar(isSaving = false, enabled = true, onDoneClick = onDoneClick)
                    }
                }
            ) { padding ->
                Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                    when (state) {
                        ClientAccessUiState.Loading -> CenteredProgress()
                        is ClientAccessUiState.LoadError -> ErrorWithRetry(stringResource(state.message), onRetryClick)
                        is ClientAccessUiState.ShowContent -> ClientAccessList(
                            state = state,
                            onClientClick = onClientClick,
                            onSelectAllClick = onSelectAllClick
                        )
                    }
                }
            }
        }
    }
}