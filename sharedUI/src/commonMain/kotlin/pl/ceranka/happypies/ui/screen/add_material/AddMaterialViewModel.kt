package pl.ceranka.happypies.ui.screen.add_material

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.material_form_title_required
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import pl.ceranka.happypies.data.account.Account
import pl.ceranka.happypies.data.account.AccountRepository
import pl.ceranka.happypies.data.account.accountOrNull
import pl.ceranka.happypies.data.material.MaterialRepository
import pl.ceranka.happypies.data.material.NewMaterial
import pl.ceranka.happypies.data.media.MediaRepository
import pl.ceranka.happypies.ui.common.toUserMessage
import pl.ceranka.happypies.ui.media.PickedFile
import pl.ceranka.happypies.ui.media_form.FormMedia
import pl.ceranka.happypies.ui.media_form.FormMediaPreparer
import pl.ceranka.happypies.ui.media_form.MediaForm
import pl.ceranka.happypies.ui.media_form.MediaFormUiState
import pl.ceranka.happypies.ui.media_form.MediaLimits

class AddMaterialViewModel(
    private val materialRepository: MaterialRepository,
    private val mediaRepository: MediaRepository,
    private val accountRepository: AccountRepository,
    mediaPreparer: FormMediaPreparer
) : ViewModel() {

    private val log = Logger.withTag("AddMaterial")

    private val form = MediaForm(viewModelScope, mediaPreparer, MediaLimits.MATERIAL, Res.string.material_form_title_required)
    val titleState: TextFieldState get() = form.titleState
    val descriptionState: TextFieldState get() = form.descriptionState

    val uiState: StateFlow<MediaFormUiState> = form.state

    fun onMediaPicked(files: List<PickedFile>) {
        form.pickMedia(files)
    }

    fun onRemoveMediaClick(media: FormMedia) {
        form.removeMedia(media)
    }

    fun onSaveClick() {
        if (!form.validateForSave()) return
        val viewer = accountRepository.state.value.accountOrNull ?: return form.showSessionExpiredError()
        createMaterial(viewer)
    }

    private fun createMaterial(viewer: Account) {
        viewModelScope.launch {
            try {
                form.save(
                    upload = { file, onProgress -> mediaRepository.uploadMaterialMedia(viewer.uid, file.type, file.localFileUri, file.sizeBytes, onProgress) },
                    writeToRepository = { title, description, media ->
                        materialRepository.createMaterial(NewMaterial(trainerId = viewer.uid, title = title, description = description, media = media))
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