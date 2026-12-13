package pl.ceranka.happypies.ui.screen.add_material

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.add_material_description_placeholder
import happypies.sharedui.generated.resources.add_material_save
import happypies.sharedui.generated.resources.add_material_title
import happypies.sharedui.generated.resources.add_material_video_size_hint
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import pl.ceranka.happypies.ui.media_form.FormMediaSection
import pl.ceranka.happypies.ui.media_form.MediaFormLayout
import pl.ceranka.happypies.ui.media_form.MediaLimits
import pl.ceranka.happypies.ui.media_form.SaveBar
import pl.ceranka.happypies.ui.media_form.TitleDescriptionFields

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
            SaveBar(text = stringResource(Res.string.add_material_save), saveStatus = uiState.saveStatus, enabled = uiState.saveButtonEnabled, onSaveClick = viewModel::onSaveClick)
        }
    ) {
        TitleDescriptionFields(
            titleState = viewModel.titleState,
            descriptionState = viewModel.descriptionState,
            descriptionPlaceholder = stringResource(Res.string.add_material_description_placeholder),
            titleFieldErrorMessage = uiState.titleFieldErrorMessage,
            saveErrorMessage = uiState.saveErrorMessage,
            enabled = uiState.fieldsEnabled
        )
        FormMediaSection(
            media = uiState.media,
            limits = MediaLimits.MATERIAL,
            showAddPhotosButton = uiState.showAddPhotosButton,
            showAddVideosButton = uiState.showAddVideosButton,
            photoPickerMaxItems = uiState.photoPickerMaxItems,
            videoPickerMaxItems = uiState.videoPickerMaxItems,
            addButtonEnabled = uiState.addMediaButtonEnabled,
            showRemoveButtons = uiState.showRemoveMediaButtons,
            showLimitError = uiState.showMediaLimitError,
            errorMessage = uiState.mediaErrorMessage,
            onMediaPicked = viewModel::onMediaPicked,
            onRemoveClick = viewModel::onRemoveMediaClick
        )
        Text(
            text = stringResource(Res.string.add_material_video_size_hint, uiState.maxVideoMegabytes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}