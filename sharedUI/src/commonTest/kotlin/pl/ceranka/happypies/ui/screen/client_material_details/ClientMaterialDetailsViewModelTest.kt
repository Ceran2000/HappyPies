package pl.ceranka.happypies.ui.screen.client_material_details

import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.error_unavailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.TimeZone
import pl.ceranka.happypies.core.DataException
import pl.ceranka.happypies.data.material.Material
import pl.ceranka.happypies.fakes.FakeMaterialRepository
import pl.ceranka.happypies.fakes.trainer
import pl.ceranka.happypies.fakes.video
import pl.ceranka.happypies.ui.feature.material.MaterialMedia
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ClientMaterialDetailsViewModelTest {

    private val materials = FakeMaterialRepository()

    // 2026-12-10 23:30 UTC, already 11 December in Warsaw.
    private val material = Material(
        id = "m1",
        trainerId = trainer.uid,
        title = "Siad",
        description = "Na komendę",
        media = listOf(video),
        clientIds = listOf("client-1"),
        createdAt = 1_796_945_400_000,
        updatedAt = 1_796_945_400_000
    )

    private val content = ClientMaterialDetailsUiState.ShowContent(
        title = "Siad",
        description = "Na komendę",
        media = MaterialMedia.from(listOf(video)),
        addedDate = "11.12.2026"
    )

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.createViewModel() = ClientMaterialDetailsViewModel(materials, "m1", TimeZone.of("Europe/Warsaw")).also {
        it.uiState.launchIn(backgroundScope + UnconfinedTestDispatcher(testScheduler))
    }

    @Test
    fun showsTheMaterialWithTheDateItWasAdded() = runTest {
        materials.stored["m1"] = material

        val viewModel = createViewModel()

        assertEquals(content, viewModel.uiState.value)
    }

    @Test
    fun loadErrorShowsTheMessageAndRetryLoadsAgain() = runTest {
        materials.getError = DataException.Unavailable("offline")
        val viewModel = createViewModel()

        assertEquals(ClientMaterialDetailsUiState.Error(Res.string.error_unavailable), viewModel.uiState.value)

        materials.getError = null
        materials.stored["m1"] = material
        viewModel.onRetryClick()

        assertEquals(content, viewModel.uiState.value)
    }
}