package pl.ceranka.happypies.ui.screen.add_material

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.material_form_title_required
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.ceranka.happypies.data.account.Account
import pl.ceranka.happypies.data.account.AccountRepository
import pl.ceranka.happypies.data.account.accountOrNull
import pl.ceranka.happypies.data.client.ClientRepository
import pl.ceranka.happypies.data.material.MaterialRepository
import pl.ceranka.happypies.data.material.NewMaterial
import pl.ceranka.happypies.data.media.MediaRepository
import pl.ceranka.happypies.ui.feature.material_access.ClientAccessSelection
import pl.ceranka.happypies.ui.feature.media.PickedFile
import pl.ceranka.happypies.ui.feature.media_form.FormMedia
import pl.ceranka.happypies.ui.feature.media_form.FormMediaPreparer
import pl.ceranka.happypies.ui.feature.media_form.MediaForm
import pl.ceranka.happypies.ui.feature.media_form.MediaFormUiState
import pl.ceranka.happypies.ui.feature.media_form.MediaLimits
import pl.ceranka.happypies.ui.util.toUserMessage

class AddMaterialViewModel(
    private val materialRepository: MaterialRepository,
    private val mediaRepository: MediaRepository,
    private val accountRepository: AccountRepository,
    mediaPreparer: FormMediaPreparer,
    clientRepository: ClientRepository
) : ViewModel() {

    private val log = Logger.withTag("AddMaterial")

    private val form = MediaForm(viewModelScope, mediaPreparer, MediaLimits.MATERIAL, Res.string.material_form_title_required)
    val titleState: TextFieldState get() = form.titleState
    val descriptionState: TextFieldState get() = form.descriptionState

    val uiState: StateFlow<MediaFormUiState> = form.state

    private val access = ClientAccessSelection(viewModelScope, clientRepository)
    private val grantedClientIds = MutableStateFlow(emptyList<String>())
    private val accessPickerOpen = MutableStateFlow(false)

    val accessUiState: StateFlow<AddMaterialAccessUiState> = combine(grantedClientIds, accessPickerOpen, access.state) { granted, open, picker ->
        AddMaterialAccessUiState(clientCount = granted.size, showPicker = open, picker = picker)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AddMaterialAccessUiState.INITIAL)

    fun onMediaPicked(files: List<PickedFile>) {
        form.pickMedia(files)
    }

    fun onRemoveMediaClick(media: FormMedia) {
        form.removeMedia(media)
    }

    fun onAccessClick() {
        openAccessPicker()
    }

    fun onAccessRetryClick() {
        openAccessPicker()
    }

    fun onClientClick(clientId: String) {
        access.toggle(clientId)
    }

    fun onSelectAllClick() {
        access.toggleAll()
    }

    fun onAccessDoneClick() {
        grantedClientIds.update { access.selectedIds }
        accessPickerOpen.update { false }
    }

    fun onAccessDismiss() {
        accessPickerOpen.update { false }
    }

    fun onSaveClick() {
        if (!form.validateForSave()) return
        val viewer = accountRepository.state.value.accountOrNull ?: return form.showSessionExpiredError()
        createMaterial(viewer)
    }

    private fun openAccessPicker() {
        val viewer = accountRepository.state.value.accountOrNull ?: return form.showSessionExpiredError()
        access.load(viewer.uid, grantedClientIds.value)
        accessPickerOpen.update { true }
    }

    private fun createMaterial(viewer: Account) {
        viewModelScope.launch {
            try {
                form.save(
                    upload = { file, onProgress -> mediaRepository.uploadMaterialMedia(viewer.uid, file.type, file.localFileUri, file.sizeBytes, onProgress) },
                    writeToRepository = { title, description, media ->
                        materialRepository.createMaterial(NewMaterial(trainerId = viewer.uid, title = title, description = description, media = media, clientIds = grantedClientIds.value))
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.e(e) { "Saving a new material failed" }
                form.showSaveError(e.toUserMessage())
            }
        }
    }
}