package pl.ceranka.happypies.ui.screen.material_access

import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.error_unavailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import pl.ceranka.happypies.core.DataException
import pl.ceranka.happypies.data.client.Client
import pl.ceranka.happypies.data.material.Material
import pl.ceranka.happypies.fakes.FakeClientRepository
import pl.ceranka.happypies.fakes.FakeMaterialRepository
import pl.ceranka.happypies.fakes.anna
import pl.ceranka.happypies.fakes.eventsOf
import pl.ceranka.happypies.fakes.trainer
import pl.ceranka.happypies.ui.component.material_access.ClientOption
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MaterialAccessViewModelTest {

    private val bartek = Client("client-2", "Bartek Nowak", "bartek@przyklad.pl", trainer.uid, dogs = emptyList())
    private val ola = Client("client-3", "Ola Zielińska", "ola@przyklad.pl", trainer.uid, dogs = emptyList())

    private val material = Material(
        id = "m1",
        trainerId = trainer.uid,
        title = "Siad",
        description = null,
        media = emptyList(),
        clientIds = listOf(ola.id, "deleted-client"),
        createdAt = 1_000,
        updatedAt = 1_000
    )
    private val materials = FakeMaterialRepository().apply { stored[material.id] = material }
    private val clients = FakeClientRepository().apply { this.clients = listOf(bartek, anna, ola) }
    private val viewModel by lazy { MaterialAccessViewModel(materials, clients, material.id) }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun content(): MaterialAccessUiState.ShowContent = assertIs(viewModel.uiState.value)

    @Test
    fun loadingShowsTheTrainersClientsWithThoseHavingAccessSelectedAndFirst() {
        assertEquals(
            listOf(
                ClientOption(ola.id, ola.name, dogNames = "", selected = true),
                ClientOption(anna.id, anna.name, dogNames = "Bala", selected = false),
                ClientOption(bartek.id, bartek.name, dogNames = "", selected = false)
            ),
            content().clients.clients
        )
        assertEquals("Siad", content().materialTitle)
        assertEquals(listOf(trainer.uid), clients.requestedTrainers)
    }

    @Test
    fun selectAllSelectsEveryClientAndASecondTapClearsThem() {
        viewModel.onSelectAllClick()
        assertTrue(content().clients.allSelected)

        viewModel.onSelectAllClick()
        assertEquals(0, content().clients.selectedCount)
    }

    @Test
    fun doneWritesTheSelectedClientIdsWithoutRemovedClientsAndClosesTheScreen() = runTest {
        val closed = eventsOf(viewModel.closed)
        viewModel.onClientClick(anna.id)

        viewModel.onDoneClick()

        assertEquals(listOf(material.id to listOf(ola.id, anna.id)), materials.accessUpdates)
        assertEquals(1, closed.size)
    }

    @Test
    fun doneWithAnUnchangedSelectionClosesWithoutWriting() = runTest {
        materials.stored[material.id] = material.copy(clientIds = listOf(ola.id))
        val closed = eventsOf(viewModel.closed)

        viewModel.onDoneClick()

        assertTrue(materials.accessUpdates.isEmpty())
        assertEquals(1, closed.size)
    }

    @Test
    fun failedSaveShowsAnErrorMessageAndKeepsTheSelection() = runTest {
        materials.accessError = DataException.Unavailable("offline")
        val messages = eventsOf(viewModel.snackbarMessages)
        val closed = eventsOf(viewModel.closed)
        viewModel.onClientClick(anna.id)

        viewModel.onDoneClick()

        assertEquals(listOf(Res.string.error_unavailable), messages)
        assertTrue(closed.isEmpty())
        assertEquals(2, content().clients.selectedCount)
        assertTrue(content().doneButtonEnabled)
    }
}