package pl.ceranka.happypies.ui.screen.add_edit_report

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.report_form_title_required
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.data.account.Account
import pl.ceranka.happypies.data.account.AccountRepository
import pl.ceranka.happypies.data.account.accountOrNull
import pl.ceranka.happypies.data.media.MediaRepository
import pl.ceranka.happypies.data.report.Report
import pl.ceranka.happypies.data.report.ReportRepository
import pl.ceranka.happypies.ui.feature.media.PickedFile
import pl.ceranka.happypies.ui.feature.media_form.FormMedia
import pl.ceranka.happypies.ui.feature.media_form.FormMediaPreparer
import pl.ceranka.happypies.ui.feature.media_form.MediaForm
import pl.ceranka.happypies.ui.feature.media_form.MediaFormUiState
import pl.ceranka.happypies.ui.feature.media_form.MediaLimits
import pl.ceranka.happypies.ui.util.toUserMessage

class EditReportViewModel(
    private val reportRepository: ReportRepository,
    private val mediaRepository: MediaRepository,
    private val accountRepository: AccountRepository,
    mediaPreparer: FormMediaPreparer,
    private val reportId: String
) : ViewModel() {

    private val log = Logger.withTag("EditReport")

    private val form = MediaForm(viewModelScope, mediaPreparer, MediaLimits.REPORT, Res.string.report_form_title_required)
    val titleState: TextFieldState get() = form.titleState
    val descriptionState: TextFieldState get() = form.descriptionState

    private val loadStatus = MutableStateFlow<LoadStatus>(LoadStatus.Loading)

    val uiState: StateFlow<EditReportUiState> = combine(loadStatus, form.state) { status, formState -> toUiState(status, formState) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, EditReportUiState.Loading)

    fun onMediaPicked(files: List<PickedFile>) {
        form.pickMedia(files)
    }

    fun onRemoveMediaClick(media: FormMedia) {
        form.removeMedia(media)
    }

    fun onSaveClick() {
        val report = when (val status = loadStatus.value) {
            is LoadStatus.Loaded -> status.report
            LoadStatus.Loading, is LoadStatus.Failed -> return
        }
        if (!form.validateForSave()) return
        val viewer = accountRepository.state.value.accountOrNull ?: return form.showSessionExpiredError()
        if (!form.differsFrom(report.title, report.description, report.media)) return form.markSaved()
        updateReport(report, viewer)
    }

    fun onRetryClick() {
        loadReport()
    }

    private fun updateReport(report: Report, viewer: Account) {
        viewModelScope.launch {
            try {
                form.save(
                    upload = { file, onProgress -> mediaRepository.uploadReportMedia(report.clientId, file.type, file.localFileUri, file.sizeBytes, onProgress) },
                    writeToRepository = { title, description, media -> reportRepository.updateReport(reportId, title, description, media, editorId = viewer.uid) }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.e(e) { "Saving report $reportId failed" }
                form.showSaveError(e.toUserMessage())
            }
        }
    }

    private fun loadReport() {
        loadStatus.update { LoadStatus.Loading }
        viewModelScope.launch {
            try {
                val report = reportRepository.getReport(reportId)
                form.fill(report.title, report.description, report.media)
                loadStatus.update { LoadStatus.Loaded(report) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.e(e) { "Loading report $reportId for editing failed" }
                loadStatus.update { LoadStatus.Failed(e.toUserMessage()) }
            }
        }
    }

    private fun toUiState(status: LoadStatus, formState: MediaFormUiState): EditReportUiState = when (status) {
        LoadStatus.Loading -> EditReportUiState.Loading
        is LoadStatus.Failed -> EditReportUiState.LoadError(status.message)
        is LoadStatus.Loaded -> EditReportUiState.Editing(formState)
    }

    init {
        loadReport()
    }
}

private sealed interface LoadStatus {
    data object Loading : LoadStatus
    data class Failed(val message: StringResource) : LoadStatus
    data class Loaded(val report: Report) : LoadStatus
}