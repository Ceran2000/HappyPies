package pl.ceranka.happypies.ui.screen.edit_material

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.error_unavailable
import happypies.sharedui.generated.resources.material_form_title_required
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import pl.ceranka.happypies.core.DataException
import pl.ceranka.happypies.data.material.Material
import pl.ceranka.happypies.data.media.MediaItem
import pl.ceranka.happypies.data.media.MediaType
import pl.ceranka.happypies.fakes.FakeMaterialRepository
import pl.ceranka.happypies.fakes.FakeMediaRepository
import pl.ceranka.happypies.fakes.FakePhotoCompressor
import pl.ceranka.happypies.fakes.FakeVideoCompressor
import pl.ceranka.happypies.fakes.trainer
import pl.ceranka.happypies.fakes.uploadedVideo
import pl.ceranka.happypies.ui.media.PickedFile
import pl.ceranka.happypies.ui.media_form.FormMedia
import pl.ceranka.happypies.ui.media_form.FormMediaPreparer
import pl.ceranka.happypies.ui.media_form.MediaFormUiState
import pl.ceranka.happypies.ui.media_form.SaveStatus
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class EditMaterialViewModelTest {

    private val video = MediaItem(MediaType.VIDEO, "trainers/trainer-1/materials/v1", "https://example.com/v1", 120_000_000)
    private val photo = MediaItem(MediaType.PHOTO, "trainers/trainer-1/materials/p1", "https://example.com/p1", 500_000)

    private val existing = Material(
        id = "m1",
        trainerId = trainer.uid,
        title = "Siad",
        description = "Na komendę",
        media = listOf(video, photo),
        clientIds = listOf("client-1"),
        createdAt = 1_000,
        updatedAt = 1_000
    )
    private val materials = FakeMaterialRepository().apply { stored[existing.id] = existing }
    private val media = FakeMediaRepository()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.createViewModel() =
        EditMaterialViewModel(materials, media, FormMediaPreparer(FakePhotoCompressor(), FakeVideoCompressor()), existing.id).also {
            it.uiState.launchIn(backgroundScope + UnconfinedTestDispatcher(testScheduler))
        }

    private val EditMaterialViewModel.form: MediaFormUiState
        get() = assertIs<EditMaterialUiState.Editing>(uiState.value).form

    private fun EditMaterialViewModel.fill(title: String, description: String = "") {
        titleState.setTextAndPlaceCursorAtEnd(title)
        descriptionState.setTextAndPlaceCursorAtEnd(description)
    }

    private fun uploaded(item: MediaItem) = FormMedia.Uploaded(item, previewUri = item.downloadUrl)

    @Test
    fun fillsTheFormWithTheMaterial() = runTest {
        val viewModel = createViewModel()

        assertEquals("Siad", viewModel.titleState.text.toString())
        assertEquals("Na komendę", viewModel.descriptionState.text.toString())
        assertEquals(listOf(uploaded(video), uploaded(photo)), viewModel.form.media)
    }

    @Test
    fun failedLoadShowsTheErrorAndRetryLoadsTheMaterial() = runTest {
        materials.getError = DataException.Unavailable("offline")
        val viewModel = createViewModel()

        assertEquals(EditMaterialUiState.LoadError(Res.string.error_unavailable), viewModel.uiState.value)

        materials.getError = null
        viewModel.onRetryClick()

        assertEquals("Siad", viewModel.titleState.text.toString())
        assertIs<EditMaterialUiState.Editing>(viewModel.uiState.value)
    }

    @Test
    fun savingWithoutChangesClosesTheFormWithoutWriting() = runTest {
        val viewModel = createViewModel()
        viewModel.fill(title = "Siad ", description = " Na komendę")

        viewModel.onSaveClick()

        assertTrue(viewModel.form.isSaved)
        assertTrue(materials.updated.isEmpty())
    }

    @Test
    fun blankTitleIsRejected() = runTest {
        val viewModel = createViewModel()
        viewModel.fill(title = "  ")

        viewModel.onSaveClick()

        assertEquals(Res.string.material_form_title_required, viewModel.form.titleFieldErrorMessage)
        assertTrue(materials.updated.isEmpty())
    }

    @Test
    fun savesTheChangedFields() = runTest {
        val viewModel = createViewModel()
        viewModel.fill(title = " Siad przy nodze ", description = "")
        viewModel.onRemoveMediaClick(uploaded(photo))

        viewModel.onSaveClick()

        assertTrue(viewModel.form.isSaved)
        assertEquals(FakeMaterialRepository.Update("m1", "Siad przy nodze", null, listOf(video)), materials.updated.single())
    }

    @Test
    fun addedVideoIsUploadedToTheTrainersFolder() = runTest {
        val viewModel = createViewModel()
        viewModel.onMediaPicked(listOf(PickedFile("file:///new.mov", "video/mp4", 2_000)))

        viewModel.onSaveClick()

        assertEquals(trainer.uid, media.materialUploads.single().trainerId)
        assertEquals(listOf(video, photo, uploadedVideo("file:///new.mov", 1_000)), materials.updated.single().media)
    }

    @Test
    fun failedUpdateKeepsTheFormOpenWithTheError() = runTest {
        materials.updateError = DataException.Unavailable("offline")
        val viewModel = createViewModel()
        viewModel.fill(title = "Nowy tytuł")

        viewModel.onSaveClick()

        assertEquals(SaveStatus.Idle, viewModel.form.saveStatus)
        assertEquals(Res.string.error_unavailable, viewModel.form.saveErrorMessage)
        assertEquals("Nowy tytuł", viewModel.titleState.text.toString())
    }
}