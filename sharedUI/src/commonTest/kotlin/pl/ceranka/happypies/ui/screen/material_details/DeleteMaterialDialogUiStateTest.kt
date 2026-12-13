package pl.ceranka.happypies.ui.screen.material_details

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DeleteMaterialDialogUiStateTest {

    @Test
    fun idleShowsOnlyTheDeleteButton() {
        val state = DeleteMaterialDialogUiState.IDLE
        assertTrue(state.deleteButtonEnabled)
        assertFalse(state.showDialog)
    }

    @Test
    fun confirmingShowsAnActiveDialog() {
        val state = DeleteMaterialDialogUiState.CONFIRMING
        assertFalse(state.deleteButtonEnabled)
        assertTrue(state.showDialog)
        assertTrue(state.buttonsEnabled)
        assertTrue(state.dismissible)
        assertFalse(state.showProgress)
    }

    @Test
    fun deletingLocksTheDialogWithProgress() {
        val state = DeleteMaterialDialogUiState.DELETING
        assertFalse(state.deleteButtonEnabled)
        assertTrue(state.showDialog)
        assertFalse(state.buttonsEnabled)
        assertFalse(state.dismissible)
        assertTrue(state.showProgress)
    }
}