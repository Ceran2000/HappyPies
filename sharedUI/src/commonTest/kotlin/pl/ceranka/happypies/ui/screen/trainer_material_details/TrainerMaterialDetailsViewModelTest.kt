package pl.ceranka.happypies.ui.screen.trainer_material_details

import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.error_not_found
import happypies.sharedui.generated.resources.error_unavailable
import kotlinx.coroutines.CompletableDeferred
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
import pl.ceranka.happypies.fakes.FakeMaterialRepository
import pl.ceranka.happypies.fakes.eventsOf
import pl.ceranka.happypies.fakes.trainer
import pl.ceranka.happypies.fakes.video
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class TrainerMaterialDetailsViewModelTest {

    private val materials = FakeMaterialRepository()

    private val material = Material(
        id = "m1",
        trainerId = trainer.uid,
        title = "Siad",
        description = "Na komendę",
        media = listOf(video),
        clientIds = listOf("client-1"),
        createdAt = 1_000,
        updatedAt = 1_000
    )

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.createViewModel() = TrainerMaterialDetailsViewModel(materials, "m1").also {
        it.uiState.launchIn(backgroundScope + UnconfinedTestDispatcher(testScheduler))
    }

    @Test
    fun showsTheMaterial() = runTest {
        materials.stored["m1"] = material

        val viewModel = createViewModel()

        assertEquals(TrainerMaterialDetailsUiState.ShowContent.from(material), viewModel.uiState.value)
        assertEquals(listOf("m1"), materials.loadedIds)
    }

    @Test
    fun loadErrorShowsTheMessageAndRetryLoadsAgain() = runTest {
        materials.getError = DataException.Unavailable("offline")
        val viewModel = createViewModel()

        assertEquals(TrainerMaterialDetailsUiState.Error(Res.string.error_unavailable), viewModel.uiState.value)

        materials.getError = null
        materials.stored["m1"] = material
        viewModel.onRetryClick()

        assertEquals(TrainerMaterialDetailsUiState.ShowContent.from(material), viewModel.uiState.value)
    }

    @Test
    fun missingMaterialShowsNotFound() = runTest {
        val viewModel = createViewModel()

        assertEquals(TrainerMaterialDetailsUiState.Error(Res.string.error_not_found), viewModel.uiState.value)
    }

    @Test
    fun deletingAsksForConfirmationAndCanBeDismissed() = runTest {
        materials.stored["m1"] = material
        val viewModel = createViewModel()

        viewModel.onDeleteClick()
        assertEquals(DeleteMaterialDialogUiState.CONFIRMING, viewModel.deleteDialogState.value)

        viewModel.onDeleteDismiss()
        assertEquals(DeleteMaterialDialogUiState.IDLE, viewModel.deleteDialogState.value)
        assertEquals(emptyList(), materials.deleted)
    }

    @Test
    fun confirmedDeletionDeletesTheMaterialAndClosesTheScreen() = runTest {
        materials.stored["m1"] = material
        val gate = CompletableDeferred<Unit>()
        materials.deleteGate = gate
        val viewModel = createViewModel()
        val closed = eventsOf(viewModel.materialDeleted)

        viewModel.onDeleteClick()
        viewModel.onDeleteConfirmClick()
        assertEquals(DeleteMaterialDialogUiState.DELETING, viewModel.deleteDialogState.value)
        assertEquals(emptyList(), closed)

        gate.complete(Unit)
        assertEquals(listOf("m1"), materials.deleted)
        assertEquals(listOf(Unit), closed)
    }

    @Test
    fun failedDeletionClosesTheDialogAndShowsTheError() = runTest {
        materials.stored["m1"] = material
        materials.deleteError = DataException.Unavailable("offline")
        val viewModel = createViewModel()
        val messages = eventsOf(viewModel.snackbarMessages)
        val closed = eventsOf(viewModel.materialDeleted)

        viewModel.onDeleteClick()
        viewModel.onDeleteConfirmClick()

        assertEquals(DeleteMaterialDialogUiState.IDLE, viewModel.deleteDialogState.value)
        assertEquals(listOf(Res.string.error_unavailable), messages)
        assertEquals(emptyList(), closed)
    }

    @Test
    fun updatedMaterialIsLoadedAgain() = runTest {
        materials.stored["m1"] = material
        val viewModel = createViewModel()

        val edited = material.copy(title = "Siad przy nodze")
        materials.stored["m1"] = edited
        materials.updateMaterial("m1", edited.title, edited.description, edited.media)

        assertEquals(TrainerMaterialDetailsUiState.ShowContent.from(edited), viewModel.uiState.value)
        assertEquals(listOf("m1", "m1"), materials.loadedIds)
    }

    @Test
    fun updateOfAnotherMaterialIsIgnored() = runTest {
        materials.stored["m1"] = material
        createViewModel()

        materials.updateMaterial("m2", "Waruj", null, emptyList())

        assertEquals(listOf("m1"), materials.loadedIds)
    }
}