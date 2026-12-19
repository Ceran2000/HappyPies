package pl.ceranka.happypies.ui.screen.edit_material

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.edit_material_title
import happypies.sharedui.generated.resources.material_form_description_placeholder
import happypies.sharedui.generated.resources.material_form_save
import happypies.sharedui.generated.resources.material_form_video_size_hint
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import pl.ceranka.happypies.ui.component.ErrorWithRetry
import pl.ceranka.happypies.ui.feature.media_form.MediaFormFields
import pl.ceranka.happypies.ui.feature.media_form.MediaFormLayout
import pl.ceranka.happypies.ui.feature.media_form.SaveBar

@Composable
fun EditMaterialScreen(
    materialId: String,
    onSaved: () -> Unit,
    onCancel: () -> Unit
) {
    val viewModel = koinViewModel<EditMaterialViewModel> { parametersOf(materialId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when (val state = uiState) {
        EditMaterialUiState.Loading -> LoadingContent(onCancel)
        is EditMaterialUiState.LoadError -> ErrorContent(state, onCancel, viewModel::onRetryClick)
        is EditMaterialUiState.Editing -> EditingContent(state, viewModel, onSaved, onCancel)
    }
}

@Composable
private fun LoadingContent(onCancel: () -> Unit) {
    MediaFormLayout(title = stringResource(Res.string.edit_material_title), cancelButtonEnabled = true, onCancel = onCancel, bottomBar = {}) {
        CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun ErrorContent(state: EditMaterialUiState.LoadError, onCancel: () -> Unit, onRetryClick: () -> Unit) {
    MediaFormLayout(title = stringResource(Res.string.edit_material_title), cancelButtonEnabled = true, onCancel = onCancel, bottomBar = {}) {
        ErrorWithRetry(stringResource(state.message), onRetry = onRetryClick)
    }
}

@Composable
private fun EditingContent(
    state: EditMaterialUiState.Editing,
    viewModel: EditMaterialViewModel,
    onSaved: () -> Unit,
    onCancel: () -> Unit
) {
    LaunchedEffect(state.form.isSaved) {
        if (state.form.isSaved) onSaved()
    }

    MediaFormLayout(
        title = stringResource(Res.string.edit_material_title),
        cancelButtonEnabled = state.form.cancelButtonEnabled,
        onCancel = onCancel,
        bottomBar = {
            SaveBar(text = stringResource(Res.string.material_form_save), saveStatus = state.form.saveStatus, enabled = state.form.saveButtonEnabled, onSaveClick = viewModel::onSaveClick)
        }
    ) {
        MediaFormFields(
            state = state.form,
            titleState = viewModel.titleState,
            descriptionState = viewModel.descriptionState,
            descriptionPlaceholder = stringResource(Res.string.material_form_description_placeholder),
            onMediaPicked = viewModel::onMediaPicked,
            onRemoveMediaClick = viewModel::onRemoveMediaClick
        )
        Text(
            text = stringResource(Res.string.material_form_video_size_hint, state.form.maxVideoMegabytes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}