package pl.ceranka.happypies.ui.feature.media_form

import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.data.media.MediaType

data class MediaFormUiState(
    val limits: MediaLimits,
    val saveStatus: SaveStatus,
    val titleFieldErrorMessage: StringResource?,
    val saveErrorMessage: StringResource?,
    val media: List<FormMedia>,
    val mediaErrorMessage: StringResource?
) {
    val fieldsEnabled: Boolean get() = saveStatus == SaveStatus.Idle

    val saveButtonEnabled: Boolean get() = saveStatus == SaveStatus.Idle && !media.isCompressing() && !showMediaLimitError

    val showMediaLimitError: Boolean get() = media.exceedsLimits(limits)

    val cancelButtonEnabled: Boolean get() = saveStatus == SaveStatus.Idle || saveStatus == SaveStatus.Saved

    val isSaved: Boolean get() = saveStatus == SaveStatus.Saved

    val showAddPhotosButton: Boolean get() = fieldsEnabled && media.allowsMoreOf(MediaType.PHOTO, limits)

    val showAddVideosButton: Boolean get() = fieldsEnabled && media.allowsMoreOf(MediaType.VIDEO, limits)

    val photoPickerMaxItems: Int? get() = media.pickerMaxItemsOf(MediaType.PHOTO, limits)

    val videoPickerMaxItems: Int? get() = media.pickerMaxItemsOf(MediaType.VIDEO, limits)

    val addMediaButtonEnabled: Boolean get() = !media.isCompressing()

    val showRemoveMediaButtons: Boolean get() = fieldsEnabled

    val maxVideoMegabytes: Long get() = limits.maxVideoMegabytes

    companion object {
        fun initial(limits: MediaLimits) = MediaFormUiState(
            limits = limits,
            saveStatus = SaveStatus.Idle,
            titleFieldErrorMessage = null,
            saveErrorMessage = null,
            media = emptyList(),
            mediaErrorMessage = null
        )
    }
}