package pl.ceranka.happypies.ui.screen.add_edit_report

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.common_new_report
import happypies.sharedui.generated.resources.report_form_description_placeholder
import happypies.sharedui.generated.resources.report_form_save
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import pl.ceranka.happypies.ui.media_form.FormMediaSection
import pl.ceranka.happypies.ui.media_form.MediaFormLayout
import pl.ceranka.happypies.ui.media_form.MediaLimits
import pl.ceranka.happypies.ui.media_form.SaveBar
import pl.ceranka.happypies.ui.media_form.TitleDescriptionFields

@Composable
fun AddReportScreen(
    clientId: String,
    onSaved: () -> Unit,
    onCancel: () -> Unit
) {
    val viewModel = koinViewModel<AddReportViewModel> { parametersOf(clientId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onSaved()
    }

    MediaFormLayout(
        title = stringResource(Res.string.common_new_report),
        cancelButtonEnabled = uiState.cancelButtonEnabled,
        onCancel = onCancel,
        bottomBar = {
            SaveBar(text = stringResource(Res.string.report_form_save), saveStatus = uiState.saveStatus, enabled = uiState.saveButtonEnabled, onSaveClick = viewModel::onSaveClick)
        }
    ) {
        TitleDescriptionFields(
            titleState = viewModel.titleState,
            descriptionState = viewModel.descriptionState,
            descriptionPlaceholder = stringResource(Res.string.report_form_description_placeholder),
            titleFieldErrorMessage = uiState.titleFieldErrorMessage,
            saveErrorMessage = uiState.saveErrorMessage,
            enabled = uiState.fieldsEnabled
        )
        FormMediaSection(
            media = uiState.media,
            limits = MediaLimits.REPORT,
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
    }
}