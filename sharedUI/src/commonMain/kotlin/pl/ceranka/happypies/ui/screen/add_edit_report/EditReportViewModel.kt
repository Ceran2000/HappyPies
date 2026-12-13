package pl.ceranka.happypies.ui.screen.add_edit_report

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.media_form_session_expired
import happypies.sharedui.generated.resources.report_form_title_required
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.ceranka.happypies.data.account.Account
import pl.ceranka.happypies.data.account.AccountRepository
import pl.ceranka.happypies.data.account.accountOrNull
import pl.ceranka.happypies.data.media.MediaRepository
import pl.ceranka.happypies.data.report.Report
import pl.ceranka.happypies.data.report.ReportRepository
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
import pl.ceranka.happypies.ui.media_form.toFormMedia
import pl.ceranka.happypies.ui.media_form.uploadCompressed
import pl.ceranka.happypies.ui.media_form.uploadedItems
import pl.ceranka.happypies.ui.media_form.withCompressionProgress
import pl.ceranka.happypies.ui.media_form.withPreparationResult
import pl.ceranka.happypies.ui.media_form.withUploaded

class EditReportViewModel(
    private val reportRepository: ReportRepository,
    private val mediaRepository: MediaRepository,
    private val accountRepository: AccountRepository,
    private val mediaPreparer: FormMediaPreparer,
    private val reportId: String
) : ViewModel() {

    private val log = Logger.withTag("EditReport")

    private val formFields = FormFields()
    val titleState: TextFieldState get() = formFields.titleState
    val descriptionState: TextFieldState get() = formFields.descriptionState

    private val _uiState = MutableStateFlow<EditReportUiState>(EditReportUiState.Loading)
    val uiState: StateFlow<EditReportUiState> = _uiState.asStateFlow()

    fun onMediaPicked(files: List<PickedFile>) {
        val newFiles = files.distinctFrom(uiState.value.editingOrNull?.media.orEmpty())
        val compressing = newFiles.mapNotNull { FormMedia.Compressing.fromPickedFileOrNull(it) }
        val rejected = List(newFiles.size - compressing.size) { PreparedMedia.Unreadable }

        updateEditing { it.copy(media = it.media + compressing, mediaErrorMessage = null) }
        viewModelScope.launch {
            val prepared = mediaPreparer.prepare(
                media = compressing,
                limits = MediaLimits.REPORT,
                onProgress = { file, percent ->
                    updateEditing {
                        it.copy(media = it.media.withCompressionProgress(file.sourceUri, percent))
                    }
                },
                onPrepared = { file, result ->
                    updateEditing {
                        it.copy(media = it.media.withPreparationResult(file.sourceUri, result))
                    }
                }
            )
            updateEditing { it.copy(mediaErrorMessage = pickErrorMessage(rejected + prepared)) }
        }
    }

    fun onRemoveMediaClick(media: FormMedia) {
        updateEditing { it.copy(media = it.media - media, mediaErrorMessage = null) }
    }

    fun onSaveClick() {
        val state = uiState.value.editingOrNull ?: return
        clearErrors()
        if (formFields.title.isEmpty()) return showTitleRequiredError()
        val viewer = accountRepository.state.value.accountOrNull ?: return showSessionExpiredError()

        if (!fieldsDifferFrom(state.report, state.media)) {
            return updateEditing { it.copy(saveStatus = SaveStatus.Saved) }
        }
        updateReport(state.report, viewer)
    }

    private fun updateReport(report: Report, viewer: Account) {
        updateEditing { it.copy(saveStatus = it.media.saveStartStatus()) }
        viewModelScope.launch {
            try {
                uploadPickedMedia(report.clientId)
                updateEditing { it.copy(saveStatus = SaveStatus.Saving) }
                val media = uiState.value.editingOrNull?.media.orEmpty().uploadedItems()
                reportRepository.updateReport(reportId, formFields.title, formFields.description, media, editorId = viewer.uid)
                updateEditing { it.copy(saveStatus = SaveStatus.Saved) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.e(e) { "Saving report $reportId failed" }
                updateEditing { it.copy(saveStatus = SaveStatus.Idle, saveErrorMessage = e.toUserMessage()) }
            }
        }
    }


    //tu
    private suspend fun uploadPickedMedia(clientId: String) {
        uploadCompressed(
            media = uiState.value.editingOrNull?.media.orEmpty(),
            upload = { file, onProgress -> mediaRepository.uploadReportMedia(clientId, file.type, file.localFileUri, file.sizeBytes, onProgress) },
            onProgress = { totalPercent ->
                updateEditing { it.copy(saveStatus = SaveStatus.Uploading(totalPercent)) }
            },
            onUploaded = { file, item -> updateEditing { it.copy(media = it.media.withUploaded(file.sourceUri, item)) } }
        )
    }

    fun onRetryClick() {
        loadReport()
    }


    private fun loadReport() {
        _uiState.update { EditReportUiState.Loading }

        viewModelScope.launch {
            try {
                val report = reportRepository.getReport(reportId)
                fillFields(report)
                _uiState.update {
                    EditReportUiState.Editing(
                        report = report,
                        saveStatus = SaveStatus.Idle,
                        titleFieldErrorMessage = null,
                        saveErrorMessage = null,
                        media = report.media.toFormMedia(),
                        mediaErrorMessage = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.e(e) { "Loading report $reportId for editing failed" }
                _uiState.update { EditReportUiState.LoadError(e.toUserMessage()) }
            }
        }
    }

    private fun fillFields(report: Report) {
        formFields.titleState.setTextAndPlaceCursorAtEnd(report.title)
        formFields.descriptionState.setTextAndPlaceCursorAtEnd(report.description.orEmpty())
    }

    private fun fieldsDifferFrom(report: Report, media: List<FormMedia>): Boolean =
        formFields.title != report.title ||
            formFields.description != report.description ||
            media != report.media.toFormMedia()

    private fun clearErrors() {
        updateEditing { it.copy(titleFieldErrorMessage = null, saveErrorMessage = null, mediaErrorMessage = null) }
    }

    private fun showTitleRequiredError() {
        updateEditing { it.copy(titleFieldErrorMessage = Res.string.report_form_title_required) }
    }

    private fun showSessionExpiredError() {
        updateEditing { it.copy(saveErrorMessage = Res.string.media_form_session_expired) }
    }

    private fun updateEditing(transform: (EditReportUiState.Editing) -> EditReportUiState.Editing) {
        _uiState.update { state ->
            when (state) {
                is EditReportUiState.Editing -> transform(state)
                EditReportUiState.Loading, is EditReportUiState.LoadError -> state
            }
        }
    }

    init {
        loadReport()
    }
}

private val EditReportUiState.editingOrNull: EditReportUiState.Editing?
    get() = when (this) {
        is EditReportUiState.Editing -> this
        EditReportUiState.Loading, is EditReportUiState.LoadError -> null
    }