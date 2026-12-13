package pl.ceranka.happypies.ui.screen.add_material

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.material_form_title_required
import happypies.sharedui.generated.resources.error_unavailable
import happypies.sharedui.generated.resources.media_form_session_expired
import happypies.sharedui.generated.resources.media_form_too_large
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import pl.ceranka.happypies.core.DataException
import pl.ceranka.happypies.data.material.NewMaterial
import pl.ceranka.happypies.data.media.MediaType
import pl.ceranka.happypies.fakes.FakeMaterialRepository
import pl.ceranka.happypies.fakes.FakeMediaRepository
import pl.ceranka.happypies.fakes.FakePhotoCompressor
import pl.ceranka.happypies.fakes.FakeVideoCompressor
import pl.ceranka.happypies.fakes.accountOf
import pl.ceranka.happypies.fakes.trainer
import pl.ceranka.happypies.fakes.uploadedMedia
import pl.ceranka.happypies.fakes.uploadedVideo
import pl.ceranka.happypies.ui.media.PickedFile
import pl.ceranka.happypies.ui.media_form.FormMedia
import pl.ceranka.happypies.ui.media_form.FormMediaPreparer
import pl.ceranka.happypies.ui.media_form.MediaFormUiState
import pl.ceranka.happypies.ui.media_form.MediaLimits
import pl.ceranka.happypies.ui.media_form.SaveStatus
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AddMaterialViewModelTest {

    private val materials = FakeMaterialRepository()
    private val media = FakeMediaRepository()
    private val photos = FakePhotoCompressor()
    private val videos = FakeVideoCompressor()
    private var account = accountOf(trainer)
    private val viewModel by lazy { AddMaterialViewModel(materials, media, account, FormMediaPreparer(photos, videos)) }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun fill(title: String, description: String = "") {
        viewModel.titleState.setTextAndPlaceCursorAtEnd(title)
        viewModel.descriptionState.setTextAndPlaceCursorAtEnd(description)
    }

    private fun videoFile(name: String, sizeBytes: Long = 1_000) = PickedFile("file:///$name.mov", "video/quicktime", sizeBytes)

    private fun photoFile(name: String) = PickedFile("file:///$name.heic", "image/heic", 3_000_000)

    private fun compressedVideo(name: String, sizeBytes: Long = 1_000) = FormMedia.Compressed("file:///$name.mov", "file:///$name.mov", sizeBytes, MediaType.VIDEO)

    @Test
    fun startsWithAnEmptyForm() {
        assertEquals(MediaFormUiState.initial(MediaLimits.MATERIAL), viewModel.uiState.value)
    }

    @Test
    fun blankTitleIsRejected() {
        fill(title = "   ")

        viewModel.onSaveClick()

        assertEquals(Res.string.material_form_title_required, viewModel.uiState.value.titleFieldErrorMessage)
        assertTrue(materials.created.isEmpty())
    }

    @Test
    fun savesAsTheSignedInTrainer() {
        fill(title = "  Siad  ", description = "  Pierwsze kroki ")

        viewModel.onSaveClick()

        assertTrue(viewModel.uiState.value.isSaved)
        assertEquals(NewMaterial(trainer.uid, "Siad", "Pierwsze kroki", media = emptyList()), materials.created.single())
    }

    @Test
    fun uploadsPickedMediaToTheTrainerFolderBeforeSaving() {
        fill(title = "Siad")
        viewModel.onMediaPicked(listOf(photoFile("p"), videoFile("a")))

        viewModel.onSaveClick()

        assertEquals(
            listOf(
                FakeMediaRepository.MaterialUpload(trainer.uid, MediaType.PHOTO, "file:///p.heic.jpg", 300_000),
                FakeMediaRepository.MaterialUpload(trainer.uid, MediaType.VIDEO, "file:///a.mov", 1_000)
            ),
            media.materialUploads
        )
        assertTrue(media.uploads.isEmpty())
        assertEquals(
            listOf(uploadedMedia(MediaType.PHOTO, "file:///p.heic.jpg", 300_000), uploadedVideo("file:///a.mov", 1_000)),
            materials.created.single().media
        )
    }

    @Test
    fun acceptsMoreFilesThanAReport() {
        fill(title = "Siad")
        val names = (1..12).map { "v$it" }
        viewModel.onMediaPicked(names.map { videoFile(it) })

        val state = viewModel.uiState.value
        assertEquals(names.map { compressedVideo(it) }, state.media)
        assertFalse(state.showMediaLimitError)
        assertTrue(state.saveButtonEnabled)
        assertTrue(state.showAddVideosButton)
    }

    @Test
    fun videosAreCompressedWithinTheMaterialLimit() {
        videos.compressedSizes["file:///a.mov"] = 120_000_000
        viewModel.onMediaPicked(listOf(videoFile("a", sizeBytes = 400_000_000)))

        assertEquals(listOf("file:///a.mov" to MediaLimits.MATERIAL.maxSizeBytesOf(MediaType.VIDEO)), videos.compressed)
        assertEquals(listOf(compressedVideo("a", sizeBytes = 120_000_000)), viewModel.uiState.value.media)
    }

    @Test
    fun videoOverTheMaterialLimitIsRejected() {
        videos.compressedSizes["file:///long.mov"] = MediaLimits.MATERIAL.maxSizeBytesOf(MediaType.VIDEO) + 1
        viewModel.onMediaPicked(listOf(videoFile("long")))

        assertTrue(viewModel.uiState.value.media.isEmpty())
        assertEquals(Res.string.media_form_too_large, viewModel.uiState.value.mediaErrorMessage)
    }

    @Test
    fun failedSaveShowsTheErrorAndAllowsRetry() {
        materials.createError = DataException.Unavailable("offline")
        fill(title = "Siad")

        viewModel.onSaveClick()

        val state = viewModel.uiState.value
        assertEquals(Res.string.error_unavailable, state.saveErrorMessage)
        assertEquals(SaveStatus.Idle, state.saveStatus)
        assertTrue(state.saveButtonEnabled)
    }

    @Test
    fun saveButtonIsDisabledWhileSaving() {
        val gate = CompletableDeferred<Unit>()
        materials.createGate = gate
        fill(title = "Siad")

        viewModel.onSaveClick()
        assertEquals(SaveStatus.Saving, viewModel.uiState.value.saveStatus)
        assertFalse(viewModel.uiState.value.saveButtonEnabled)
        gate.complete(Unit)

        assertTrue(viewModel.uiState.value.isSaved)
    }

    @Test
    fun missingProfileAsksToSignInAgain() {
        account = accountOf(null)
        fill(title = "Siad")

        viewModel.onSaveClick()

        assertEquals(Res.string.media_form_session_expired, viewModel.uiState.value.saveErrorMessage)
        assertTrue(materials.created.isEmpty())
    }

    @Test
    fun removedMediaIsNotUploaded() {
        fill(title = "Siad")
        viewModel.onMediaPicked(listOf(videoFile("a"), photoFile("p")))
        viewModel.onRemoveMediaClick(compressedVideo("a"))

        viewModel.onSaveClick()

        assertEquals(listOf("file:///p.heic.jpg"), media.materialUploads.map { it.localFileUri })
    }
}