package pl.ceranka.happypies.ui.screen.add_material

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.material_form_description_placeholder
import happypies.sharedui.generated.resources.material_form_save
import happypies.sharedui.generated.resources.add_material_title
import happypies.sharedui.generated.resources.material_form_video_size_hint
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import pl.ceranka.happypies.ui.media_form.MediaFormFields
import pl.ceranka.happypies.ui.media_form.MediaFormLayout
import pl.ceranka.happypies.ui.media_form.SaveBar

@Composable
fun AddMaterialScreen(
    onSaved: () -> Unit,
    onCancel: () -> Unit
) {
    val viewModel = koinViewModel<AddMaterialViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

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
    }
}