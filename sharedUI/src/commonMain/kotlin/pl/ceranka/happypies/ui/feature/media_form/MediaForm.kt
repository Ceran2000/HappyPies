package pl.ceranka.happypies.ui.feature.media_form

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.media_form_session_expired
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.data.media.MediaItem
import pl.ceranka.happypies.ui.feature.media.PickedFile

class MediaForm(
    private val scope: CoroutineScope,
    private val preparer: FormMediaPreparer,
    private val limits: MediaLimits,
    private val titleRequiredMessage: StringResource
) {
    private val fields = FormFields()
    val titleState: TextFieldState get() = fields.titleState
    val descriptionState: TextFieldState get() = fields.descriptionState

    private val _state = MutableStateFlow(MediaFormUiState.initial(limits))
    val state: StateFlow<MediaFormUiState> = _state.asStateFlow()

    fun pickMedia(files: List<PickedFile>) {
        val newFiles = files.distinctFrom(state.value.media)
        val compressing = newFiles.mapNotNull { FormMedia.Compressing.fromPickedFileOrNull(it) }
        val rejected = List(newFiles.size - compressing.size) { PreparedMedia.Unreadable }

        _state.update { it.copy(media = it.media + compressing, mediaErrorMessage = null) }
        scope.launch {
            val prepared = preparer.prepare(
                media = compressing,
                limits = limits,
                onProgress = { file, percent -> _state.update { it.copy(media = it.media.withCompressionProgress(file.sourceUri, percent)) } },
                onPrepared = { file, result -> _state.update { it.copy(media = it.media.withPreparationResult(file.sourceUri, result)) } }
            )
            _state.update { it.copy(mediaErrorMessage = pickErrorMessage(rejected + prepared)) }
        }
    }

    fun removeMedia(media: FormMedia) {
        _state.update { it.copy(media = it.media - media, mediaErrorMessage = null) }
    }

    fun fill(title: String, description: String?, media: List<MediaItem>) {
        fields.titleState.setTextAndPlaceCursorAtEnd(title)
        fields.descriptionState.setTextAndPlaceCursorAtEnd(description.orEmpty())
        _state.update { it.copy(media = media.toFormMedia()) }
    }

    fun differsFrom(title: String, description: String?, media: List<MediaItem>): Boolean =
        fields.title != title || fields.description != description || state.value.media != media.toFormMedia()

    /** Clears earlier errors and shows the title error when the title is blank; true when the form may be saved. */
    fun validateForSave(): Boolean {
        _state.update { it.copy(titleFieldErrorMessage = null, saveErrorMessage = null, mediaErrorMessage = null) }
        if (fields.title.isNotEmpty()) return true
        _state.update { it.copy(titleFieldErrorMessage = titleRequiredMessage) }
        return false
    }

    fun showSessionExpiredError() {
        _state.update { it.copy(saveErrorMessage = Res.string.media_form_session_expired) }
    }

    fun showSaveError(message: StringResource) {
        _state.update { it.copy(saveStatus = SaveStatus.Idle, saveErrorMessage = message) }
    }

    fun markSaved() {
        _state.update { it.copy(saveStatus = SaveStatus.Saved) }
    }

    suspend fun save(
        upload: suspend (file: FormMedia.Compressed, onProgress: (uploadedBytes: Long) -> Unit) -> MediaItem,
        writeToRepository: suspend (title: String, description: String?, media: List<MediaItem>) -> Unit
    ) {
        _state.update { it.copy(saveStatus = it.media.saveStartStatus()) }
        uploadCompressed(upload)
        _state.update { it.copy(saveStatus = SaveStatus.Saving) }
        writeToRepository(fields.title, fields.description, state.value.media.uploadedItems())
        _state.update { it.copy(saveStatus = SaveStatus.Saved) }
    }

    private suspend fun uploadCompressed(upload: suspend (file: FormMedia.Compressed, onProgress: (uploadedBytes: Long) -> Unit) -> MediaItem) {
        val picked = state.value.media.compressedMedia()
        val totalBytes = picked.sumOf { it.sizeBytes }
        var doneBytes = 0L
        for (file in picked) {
            val item = upload(file) { uploadedBytes ->
                _state.update { it.copy(saveStatus = SaveStatus.Uploading(percentOf(doneBytes + uploadedBytes, totalBytes))) }
            }
            doneBytes += file.sizeBytes
            _state.update { it.copy(media = it.media.withUploaded(file.sourceUri, item)) }
        }
    }
}

private fun percentOf(bytes: Long, totalBytes: Long): Int =
    if (totalBytes == 0L) 100 else (bytes * 100 / totalBytes).toInt().coerceIn(0, 100)