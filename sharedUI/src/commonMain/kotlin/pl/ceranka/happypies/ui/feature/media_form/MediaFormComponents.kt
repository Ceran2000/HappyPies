package pl.ceranka.happypies.ui.feature.media_form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.media_form_description_label
import happypies.sharedui.generated.resources.media_form_title_label
import happypies.sharedui.generated.resources.media_form_uploading
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import pl.ceranka.happypies.ui.component.HappyPiesAppBar
import pl.ceranka.happypies.ui.component.ProgressButton
import pl.ceranka.happypies.ui.component.SignedInScreenScaffold
import pl.ceranka.happypies.ui.component.filledFieldColors
import pl.ceranka.happypies.ui.feature.media.PickedFile
import pl.ceranka.happypies.ui.util.clearFocusOnTap

@Composable
fun MediaFormLayout(
    title: String,
    cancelButtonEnabled: Boolean,
    onCancel: () -> Unit,
    bottomBar: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    SignedInScreenScaffold(
        topBar = {
            HappyPiesAppBar(
                title = { Text(title) },
                onBackClick = onCancel,
                backButtonEnabled = cancelButtonEnabled
            )
        },
        bottomBar = bottomBar
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .clearFocusOnTap()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            content = content
        )
    }
}

@Composable
fun MediaFormFields(
    state: MediaFormUiState,
    titleState: TextFieldState,
    descriptionState: TextFieldState,
    descriptionPlaceholder: String,
    onMediaPicked: (List<PickedFile>) -> Unit,
    onRemoveMediaClick: (FormMedia) -> Unit
) {
    TitleDescriptionFields(
        titleState = titleState,
        descriptionState = descriptionState,
        descriptionPlaceholder = descriptionPlaceholder,
        titleFieldErrorMessage = state.titleFieldErrorMessage,
        saveErrorMessage = state.saveErrorMessage,
        enabled = state.fieldsEnabled
    )
    FormMediaSection(
        media = state.media,
        limits = state.limits,
        showAddPhotosButton = state.showAddPhotosButton,
        showAddVideosButton = state.showAddVideosButton,
        photoPickerMaxItems = state.photoPickerMaxItems,
        videoPickerMaxItems = state.videoPickerMaxItems,
        addButtonEnabled = state.addMediaButtonEnabled,
        showRemoveButtons = state.showRemoveMediaButtons,
        showLimitError = state.showMediaLimitError,
        errorMessage = state.mediaErrorMessage,
        onMediaPicked = onMediaPicked,
        onRemoveClick = onRemoveMediaClick
    )
}

@Composable
private fun TitleDescriptionFields(
    titleState: TextFieldState,
    descriptionState: TextFieldState,
    descriptionPlaceholder: String,
    titleFieldErrorMessage: StringResource?,
    saveErrorMessage: StringResource?,
    enabled: Boolean
) {
    val colors = filledFieldColors()

    OutlinedTextField(
        state = titleState,
        label = { Text(stringResource(Res.string.media_form_title_label), fontWeight = FontWeight.Bold) },
        labelPosition = TextFieldLabelPosition.Above(),
        isError = titleFieldErrorMessage != null,
        supportingText = titleFieldErrorMessage?.let { error -> { Text(stringResource(error)) } },
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        enabled = enabled,
        colors = colors,
        modifier = Modifier.fillMaxWidth()
    )

    OutlinedTextField(
        state = descriptionState,
        label = { Text(stringResource(Res.string.media_form_description_label), fontWeight = FontWeight.Bold) },
        labelPosition = TextFieldLabelPosition.Above(),
        placeholder = { Text(descriptionPlaceholder) },
        lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 4),
        enabled = enabled,
        colors = colors,
        modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp)
    )

    saveErrorMessage?.let { error ->
        Text(text = stringResource(error), color = MaterialTheme.colorScheme.error)
    }
}

@Composable
fun SaveBar(text: String, saveStatus: SaveStatus, enabled: Boolean, onSaveClick: () -> Unit) {
    Box(
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        when (saveStatus) {
            is SaveStatus.Uploading -> ProgressButton(
                text = stringResource(Res.string.media_form_uploading, saveStatus.totalPercent),
                isLoading = false,
                enabled = false,
                onClick = onSaveClick
            )
            SaveStatus.Saving -> ProgressButton(
                text = text,
                isLoading = true,
                enabled = false,
                onClick = onSaveClick
            )
            SaveStatus.Idle, SaveStatus.Saved -> ProgressButton(
                text = text,
                isLoading = false,
                enabled = enabled,
                onClick = onSaveClick
            )
        }
    }
}