package pl.ceranka.happypies.ui.screen.trainer_material_details

enum class DeleteMaterialDialogUiState(
    val deleteButtonEnabled: Boolean,
    val showDialog: Boolean,
    val buttonsEnabled: Boolean,
    val dismissible: Boolean,
    val showProgress: Boolean
) {
    IDLE(deleteButtonEnabled = true, showDialog = false, buttonsEnabled = false, dismissible = false, showProgress = false),
    CONFIRMING(deleteButtonEnabled = false, showDialog = true, buttonsEnabled = true, dismissible = true, showProgress = false),
    DELETING(deleteButtonEnabled = false, showDialog = true, buttonsEnabled = false, dismissible = false, showProgress = true)
}