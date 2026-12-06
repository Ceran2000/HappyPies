package pl.ceranka.happypies.ui.screen.client_details

data class DeleteClientDialogUiState(val status: DeletionStatus) {
    val menuEnabled: Boolean get() = status == DeletionStatus.IDLE
    val showDialog: Boolean get() = status == DeletionStatus.CONFIRMING || status == DeletionStatus.DELETING
    val buttonsEnabled: Boolean get() = status != DeletionStatus.DELETING
    val dismissible: Boolean get() = status != DeletionStatus.DELETING
    val showProgress: Boolean get() = status == DeletionStatus.DELETING
    val isClientDeleted: Boolean get() = status == DeletionStatus.DELETED

    companion object {
        val INITIAL = DeleteClientDialogUiState(DeletionStatus.IDLE)
    }
}

enum class DeletionStatus { IDLE, CONFIRMING, DELETING, DELETED }