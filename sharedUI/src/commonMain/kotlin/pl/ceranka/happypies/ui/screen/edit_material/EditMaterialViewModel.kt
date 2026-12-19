package pl.ceranka.happypies.ui.screen.edit_material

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
import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.data.material.Material
import pl.ceranka.happypies.data.material.MaterialRepository
import pl.ceranka.happypies.data.media.MediaRepository
import pl.ceranka.happypies.ui.feature.media.PickedFile
import pl.ceranka.happypies.ui.feature.media_form.FormMedia
import pl.ceranka.happypies.ui.feature.media_form.FormMediaPreparer
import pl.ceranka.happypies.ui.feature.media_form.MediaForm
import pl.ceranka.happypies.ui.feature.media_form.MediaFormUiState
import pl.ceranka.happypies.ui.feature.media_form.MediaLimits
import pl.ceranka.happypies.ui.util.toUserMessage

class EditMaterialViewModel(
    private val materialRepository: MaterialRepository,
    private val mediaRepository: MediaRepository,
    mediaPreparer: FormMediaPreparer,
    private val materialId: String
) : ViewModel() {

    private val log = Logger.withTag("EditMaterial")

    private val form = MediaForm(viewModelScope, mediaPreparer, MediaLimits.MATERIAL, Res.string.material_form_title_required)
    val titleState: TextFieldState get() = form.titleState
    val descriptionState: TextFieldState get() = form.descriptionState

    private val loadStatus = MutableStateFlow<LoadStatus>(LoadStatus.Loading)

    val uiState: StateFlow<EditMaterialUiState> = combine(loadStatus, form.state) { status, formState -> toUiState(status, formState) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, EditMaterialUiState.Loading)

    fun onMediaPicked(files: List<PickedFile>) {
        form.pickMedia(files)
    }

    fun onRemoveMediaClick(media: FormMedia) {
        form.removeMedia(media)
    }

    fun onSaveClick() {
        val material = when (val status = loadStatus.value) {
            is LoadStatus.Loaded -> status.material
            LoadStatus.Loading, is LoadStatus.Failed -> return
        }
        if (!form.validateForSave()) return
        if (!form.differsFrom(material.title, material.description, material.media)) return form.markSaved()
        updateMaterial(material)
    }

    fun onRetryClick() {
        loadMaterial()
    }

    private fun updateMaterial(material: Material) {
        viewModelScope.launch {
            try {
                form.save(
                    upload = { file, onProgress -> mediaRepository.uploadMaterialMedia(material.trainerId, file.type, file.localFileUri, file.sizeBytes, onProgress) },
                    writeToRepository = { title, description, media -> materialRepository.updateMaterial(materialId, title, description, media) }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.e(e) { "Saving material $materialId failed" }
                form.showSaveError(e.toUserMessage())
            }
        }
    }

    private fun loadMaterial() {
        loadStatus.update { LoadStatus.Loading }
        viewModelScope.launch {
            try {
                val material = materialRepository.getMaterial(materialId)
                form.fill(material.title, material.description, material.media)
                loadStatus.update { LoadStatus.Loaded(material) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.e(e) { "Loading material $materialId for editing failed" }
                loadStatus.update { LoadStatus.Failed(e.toUserMessage()) }
            }
        }
    }

    init {
        loadMaterial()
    }
}

private sealed interface LoadStatus {
    data object Loading : LoadStatus
    data class Failed(val message: StringResource) : LoadStatus
    data class Loaded(val material: Material) : LoadStatus
}

private fun toUiState(status: LoadStatus, formState: MediaFormUiState): EditMaterialUiState = when (status) {
    LoadStatus.Loading -> EditMaterialUiState.Loading
    is LoadStatus.Failed -> EditMaterialUiState.LoadError(status.message)
    is LoadStatus.Loaded -> EditMaterialUiState.Editing(formState)
}