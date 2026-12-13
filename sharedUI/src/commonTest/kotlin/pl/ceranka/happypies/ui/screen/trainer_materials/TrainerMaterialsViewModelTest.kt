package pl.ceranka.happypies.ui.screen.trainer_materials

import androidx.paging.testing.asSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import pl.ceranka.happypies.data.material.Material
import pl.ceranka.happypies.data.material.MaterialEntry
import pl.ceranka.happypies.fakes.FakeMaterialRepository
import pl.ceranka.happypies.fakes.accountOf
import pl.ceranka.happypies.fakes.trainer
import pl.ceranka.happypies.fakes.video
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class TrainerMaterialsViewModelTest {

    private val materials = FakeMaterialRepository()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun createViewModel() = TrainerMaterialsViewModel(materials, accountOf(trainer))

    private val material = Material(
        id = "m1",
        trainerId = trainer.uid,
        title = "Siad",
        description = null,
        media = listOf(video),
        clientIds = listOf("client-1"),
        createdAt = 1_000,
        updatedAt = 1_000
    )

    @Test
    fun showsTheSignedInTrainersMaterials() = runTest {
        materials.materials = listOf(MaterialEntry.Readable(material), MaterialEntry.Unreadable("m2"))

        val loaded = createViewModel().materials.asSnapshot()

        assertEquals(listOf(MaterialListItem.Readable.from(material), MaterialListItem.Unreadable("m2")), loaded)
        assertEquals(listOf(trainer.uid), materials.requestedTrainers)
    }

    @Test
    fun cachedReloadSendsAnOfflineMessageThatWaitsForTheScreen() = runTest {
        val viewModel = createViewModel()

        materials.cachedReloads.emit(Unit)

        assertEquals(Unit, viewModel.offlineMessages.first())
    }
}