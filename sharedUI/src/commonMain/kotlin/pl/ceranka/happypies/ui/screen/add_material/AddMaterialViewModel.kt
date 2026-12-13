package pl.ceranka.happypies.ui.screen.add_material

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.add_material_title_required
import happypies.sharedui.generated.resources.media_form_session_expired
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.ceranka.happypies.data.account.Account
import pl.ceranka.happypies.data.account.AccountRepository
import pl.ceranka.happypies.data.account.accountOrNull
import pl.ceranka.happypies.data.material.MaterialRepository
import pl.ceranka.happypies.data.material.NewMaterial
import pl.ceranka.happypies.data.media.MediaRepository
import pl.ceranka.happypies.ui.common.toUserMessage
import pl.ceranka.happypies.ui.media.PickedFile
import pl.ceranka.happypies.ui.media_form.FormFields
import pl.ceranka.happypies.ui.media_form.FormMedia
import pl.ceranka.happypies.ui.media_form.FormMediaPreparer
import pl.ceranka.happypies.ui.media_form.MediaLimits
import pl.ceranka.happypies.ui.media_form.PreparedMedia
import pl.ceranka.happypies.ui.media_form.SaveStatus
import pl.ceranka.happypies.ui.media_form.distinctFrom
import pl.ceranka.happypies.ui.media_form.pickErrorMessage
import pl.ceranka.happypies.ui.media_form.saveStartStatus
import pl.ceranka.happypies.ui.media_form.uploadCompressed
import pl.ceranka.happypies.ui.media_form.uploadedItems
import pl.ceranka.happypies.ui.media_form.withCompressionProgress
import pl.ceranka.happypies.ui.media_form.withPreparationResult
import pl.ceranka.happypies.ui.media_form.withUploaded

class AddMaterialViewModel(
    private val materialRepository: MaterialRepository,
    private val mediaRepository: MediaRepository,
    private val accountRepository: AccountRepository,
    private val mediaPreparer: FormMediaPreparer
) : ViewModel() {

    private val log = Logger.withTag("AddMaterial")

    private val formFields = FormFields()
    val titleState: TextFieldState get() = formFields.titleState
    val descriptionState: TextFieldState get() = formFields.descriptionState

    private val _uiState = MutableStateFlow(AddMaterialUiState.INITIAL)
    val uiState: StateFlow<AddMaterialUiState> = _uiState.asStateFlow()

    fun onMediaPicked(files: List<PickedFile>) {
        val newFiles = files.distinctFrom(uiState.value.media)
        val compressing = newFiles.mapNotNull { FormMedia.Compressing.fromPickedFileOrNull(it) }
        val rejected = List(newFiles.size - compressing.size) { PreparedMedia.Unreadable }

        _uiState.update { it.copy(media = it.media + compressing, mediaErrorMessage = null) }
        viewModelScope.launch {
            val prepared = mediaPreparer.prepare(
                media = compressing,
                limits = MediaLimits.MATERIAL,
                onProgress = { file, percent -> _uiState.update { it.copy(media = it.media.withCompressionProgress(file.sourceUri, percent)) } },
                onPrepared = { file, result -> _uiState.update { it.copy(media = it.media.withPreparationResult(file.sourceUri, result)) } }
            )
            _uiState.update { it.copy(mediaErrorMessage = pickErrorMessage(rejected + prepared)) }
        }
    }

    fun onRemoveMediaClick(media: FormMedia) {
        _uiState.update { it.copy(media = it.media - media, mediaErrorMessage = null) }
    }

    fun onSaveClick() {
        clearErrors()
        if (formFields.title.isEmpty()) return showTitleRequiredError()
        val viewer = accountRepository.state.value.accountOrNull ?: return showSessionExpiredError()
        createMaterial(viewer)
    }

    private fun clearErrors() {
        _uiState.update { it.copy(titleFieldErrorMessage = null, saveErrorMessage = null, mediaErrorMessage = null) }
    }

    private fun showTitleRequiredError() {
        _uiState.update { it.copy(titleFieldErrorMessage = Res.string.add_material_title_required) }
    }

    private fun showSessionExpiredError() {
        _uiState.update { it.copy(saveErrorMessage = Res.string.media_form_session_expired) }
    }

    private fun createMaterial(viewer: Account) {
        _uiState.update { it.copy(saveStatus = it.media.saveStartStatus()) }

        viewModelScope.launch {
            try {
                uploadPickedMedia(viewer.uid)
                _uiState.update { it.copy(saveStatus = SaveStatus.Saving) }
                materialRepository.createMaterial(
                    NewMaterial(
                        trainerId = viewer.uid,
                        title = formFields.title,
                        description = formFields.description,
                        media = uiState.value.media.uploadedItems()
                    )
                )
                _uiState.update { it.copy(saveStatus = SaveStatus.Saved) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.e(e) { "Saving a new material failed" }
                _uiState.update { it.copy(saveStatus = SaveStatus.Idle, saveErrorMessage = e.toUserMessage()) }
            }
        }
    }

    private suspend fun uploadPickedMedia(trainerId: String) {
        uploadCompressed(
            media = uiState.value.media,
            upload = { file, onProgress -> mediaRepository.uploadMaterialMedia(trainerId, file.type, file.localFileUri, file.sizeBytes, onProgress) },
            onProgress = { totalPercent -> _uiState.update { it.copy(saveStatus = SaveStatus.Uploading(totalPercent)) } },
            onUploaded = { file, item -> _uiState.update { it.copy(media = it.media.withUploaded(file.sourceUri, item)) } }
        )
    }
}