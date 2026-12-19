package pl.ceranka.happypies.ui.screen.client_profile

data class DeleteAccountDialogUiState(val status: AccountDeletionStatus) {
    val showDialog: Boolean get() = status != AccountDeletionStatus.IDLE
    val buttonsEnabled: Boolean get() = status != AccountDeletionStatus.DELETING
    val dismissible: Boolean get() = status != AccountDeletionStatus.DELETING
    val showProgress: Boolean get() = status == AccountDeletionStatus.DELETING

    companion object {
        val INITIAL = DeleteAccountDialogUiState(AccountDeletionStatus.IDLE)
    }
}

enum class AccountDeletionStatus { IDLE, CONFIRMING, DELETING }