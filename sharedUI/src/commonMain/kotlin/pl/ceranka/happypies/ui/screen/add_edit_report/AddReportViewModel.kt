package pl.ceranka.happypies.ui.screen.add_edit_report

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.report_form_title_required
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import pl.ceranka.happypies.data.account.Account
import pl.ceranka.happypies.data.account.AccountRepository
import pl.ceranka.happypies.data.account.accountOrNull
import pl.ceranka.happypies.data.media.MediaRepository
import pl.ceranka.happypies.data.report.NewReport
import pl.ceranka.happypies.data.report.ReportRepository
import pl.ceranka.happypies.ui.feature.media.PickedFile
import pl.ceranka.happypies.ui.feature.media_form.FormMedia
import pl.ceranka.happypies.ui.feature.media_form.FormMediaPreparer
import pl.ceranka.happypies.ui.feature.media_form.MediaForm
import pl.ceranka.happypies.ui.feature.media_form.MediaFormUiState
import pl.ceranka.happypies.ui.feature.media_form.MediaLimits
import pl.ceranka.happypies.ui.util.toUserMessage

class AddReportViewModel(
    private val reportRepository: ReportRepository,
    private val mediaRepository: MediaRepository,
    private val accountRepository: AccountRepository,
    mediaPreparer: FormMediaPreparer,
    private val clientId: String
) : ViewModel() {

    private val log = Logger.withTag("AddReport")

    private val form = MediaForm(viewModelScope, mediaPreparer, MediaLimits.REPORT, Res.string.report_form_title_required)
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
        createReport(viewer)
    }

    private fun createReport(viewer: Account) {
        viewModelScope.launch {
            try {
                form.save(
                    upload = { file, onProgress -> mediaRepository.uploadReportMedia(clientId, file.type, file.localFileUri, file.sizeBytes, onProgress) },
                    writeToRepository = { title, description, media ->
                        reportRepository.createReport(NewReport(clientId, title, description, authorId = viewer.uid, authorRole = viewer.role, media = media))
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.e(e) { "Saving a new report for client $clientId failed" }
                form.showSaveError(e.toUserMessage())
            }
        }
    }
}