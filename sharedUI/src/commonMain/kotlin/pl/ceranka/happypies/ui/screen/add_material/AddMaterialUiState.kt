package pl.ceranka.happypies.ui.screen.add_material

import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.data.media.MediaType
import pl.ceranka.happypies.ui.media_form.FormMedia
import pl.ceranka.happypies.ui.media_form.MediaLimits
import pl.ceranka.happypies.ui.media_form.SaveStatus
import pl.ceranka.happypies.ui.media_form.allowsMoreOf
import pl.ceranka.happypies.ui.media_form.exceedsLimits
import pl.ceranka.happypies.ui.media_form.isCompressing
import pl.ceranka.happypies.ui.media_form.pickerMaxItemsOf

data class AddMaterialUiState(
    val saveStatus: SaveStatus,
    val titleFieldErrorMessage: StringResource?,
    val saveErrorMessage: StringResource?,
    val media: List<FormMedia>,
    val mediaErrorMessage: StringResource?
) {
    val fieldsEnabled: Boolean get() = saveStatus == SaveStatus.Idle

    val saveButtonEnabled: Boolean get() = saveStatus == SaveStatus.Idle && !media.isCompressing() && !showMediaLimitError

    val showMediaLimitError: Boolean get() = media.exceedsLimits(MediaLimits.MATERIAL)

    val cancelButtonEnabled: Boolean get() = saveStatus == SaveStatus.Idle || saveStatus == SaveStatus.Saved

    val isSaved: Boolean get() = saveStatus == SaveStatus.Saved

    val showAddPhotosButton: Boolean get() = fieldsEnabled && media.allowsMoreOf(MediaType.PHOTO, MediaLimits.MATERIAL)

    val showAddVideosButton: Boolean get() = fieldsEnabled && media.allowsMoreOf(MediaType.VIDEO, MediaLimits.MATERIAL)

    val photoPickerMaxItems: Int? get() = media.pickerMaxItemsOf(MediaType.PHOTO, MediaLimits.MATERIAL)

    val videoPickerMaxItems: Int? get() = media.pickerMaxItemsOf(MediaType.VIDEO, MediaLimits.MATERIAL)

    val addMediaButtonEnabled: Boolean get() = !media.isCompressing()

    val showRemoveMediaButtons: Boolean get() = fieldsEnabled

    val maxVideoMegabytes: Long get() = MediaLimits.MATERIAL.maxVideoMegabytes

    companion object {
        val INITIAL = AddMaterialUiState(
            saveStatus = SaveStatus.Idle,
            titleFieldErrorMessage = null,
            saveErrorMessage = null,
            media = emptyList(),
            mediaErrorMessage = null
        )
    }
}