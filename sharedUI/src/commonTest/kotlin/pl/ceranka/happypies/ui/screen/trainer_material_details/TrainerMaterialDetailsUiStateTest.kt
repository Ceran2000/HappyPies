package pl.ceranka.happypies.ui.screen.trainer_material_details

import pl.ceranka.happypies.data.material.Material
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TrainerMaterialDetailsUiStateTest {

    private fun material(clientIds: List<String>) = Material(
        id = "m1",
        trainerId = "t1",
        title = "Siad",
        description = null,
        media = emptyList(),
        clientIds = clientIds,
        createdAt = 1_000,
        updatedAt = 1_000
    )

    @Test
    fun accessLabelFollowsTheClientCount() {
        assertTrue(TrainerMaterialDetailsUiState.ShowContent.from(material(emptyList())).showNoAccessLabel)

        val shared = TrainerMaterialDetailsUiState.ShowContent.from(material(clientIds = listOf("c1", "c2")))
        assertFalse(shared.showNoAccessLabel)
        assertEquals(2, shared.clientCount)
    }
}