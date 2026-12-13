package pl.ceranka.happypies.ui.screen.client_home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.client_home_account_menu
import happypies.sharedui.generated.resources.client_home_delete_account
import happypies.sharedui.generated.resources.client_home_delete_account_message
import happypies.sharedui.generated.resources.client_home_delete_account_title
import happypies.sharedui.generated.resources.client_home_empty_message
import happypies.sharedui.generated.resources.client_home_empty_title
import happypies.sharedui.generated.resources.client_home_reports_title
import happypies.sharedui.generated.resources.client_home_trainer
import happypies.sharedui.generated.resources.common_cancel
import happypies.sharedui.generated.resources.common_delete
import happypies.sharedui.generated.resources.common_greeting
import happypies.sharedui.generated.resources.common_logout
import happypies.sharedui.generated.resources.common_logout_dialog_title
import happypies.sharedui.generated.resources.common_new_report
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import pl.ceranka.happypies.ui.common.CenteredProgress
import pl.ceranka.happypies.ui.common.EmptyReportsCard
import pl.ceranka.happypies.ui.common.ErrorWithRetry
import pl.ceranka.happypies.ui.common.HappyPiesAppBar
import pl.ceranka.happypies.ui.common.ReportListItem
import pl.ceranka.happypies.ui.common.SignedInScreenScaffold
import pl.ceranka.happypies.ui.common.reportItems
import pl.ceranka.happypies.ui.paging.PagingLazyColumn

@Composable
fun ClientHomeScreen(
    clientId: String,
    onAddReport: () -> Unit,
    onReportClick: (reportId: String) -> Unit,
    onLogout: () -> Unit
) {
    val viewModel = koinViewModel<ClientHomeViewModel> { parametersOf(clientId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val showOfflineMessage by viewModel.showOfflineMessage.collectAsStateWithLifecycle()
    val deleteAccountDialogState by viewModel.deleteAccountDialogState.collectAsStateWithLifecycle()
    val deleteAccountErrorMessage by viewModel.deleteAccountErrorMessage.collectAsStateWithLifecycle()
    val reports = viewModel.reports.collectAsLazyPagingItems()

    ClientHomeContent(
        uiState = uiState,
        deleteAccountDialogState = deleteAccountDialogState,
        reports = reports,
        showOfflineMessage = showOfflineMessage,
        deleteAccountErrorMessage = deleteAccountErrorMessage,
        onOfflineMessageShown = viewModel::onOfflineMessageShown,
        onDeleteAccountErrorShown = viewModel::onDeleteAccountErrorShown,
        onAddReport = onAddReport,
        onReportClick = onReportClick,
        onLogout = onLogout,
        onRetry = viewModel::onRetry,
        onDeleteAccountClick = viewModel::onDeleteAccountClick,
        onDeleteAccountDismiss = viewModel::onDeleteAccountDismiss,
        onDeleteAccountConfirmClick = viewModel::onDeleteAccountConfirmClick
    )
}

@Composable
private fun ClientHomeContent(
    uiState: ClientHomeUiState,
    deleteAccountDialogState: DeleteAccountDialogUiState,
    reports: LazyPagingItems<ReportListItem>,
    showOfflineMessage: Boolean,
    deleteAccountErrorMessage: StringResource?,
    onOfflineMessageShown: () -> Unit,
    onDeleteAccountErrorShown: () -> Unit,
    onAddReport: () -> Unit,
    onReportClick: (reportId: String) -> Unit,
    onLogout: () -> Unit,
    onRetry: () -> Unit,
    onDeleteAccountClick: () -> Unit,
    onDeleteAccountDismiss: () -> Unit,
    onDeleteAccountConfirmClick: () -> Unit
) {
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text(stringResource(Res.string.common_logout_dialog_title)) },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutDialog = false
                    onLogout()
                }) {
                    Text(stringResource(Res.string.common_logout))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(stringResource(Res.string.common_cancel))
                }
            }
        )
    }

    if (deleteAccountDialogState.showDialog) {
        DeleteAccountDialog(
            buttonsEnabled = deleteAccountDialogState.buttonsEnabled,
            dismissible = deleteAccountDialogState.dismissible,
            showProgress = deleteAccountDialogState.showProgress,
            onDismiss = onDeleteAccountDismiss,
            onConfirmClick = onDeleteAccountConfirmClick
        )
    }

    val snackbarHostState = remember { SnackbarHostState() }

    deleteAccountErrorMessage?.let { message ->
        val text = stringResource(message)
        LaunchedEffect(message) {
            try {
                snackbarHostState.showSnackbar(text)
            } finally {
                onDeleteAccountErrorShown()
            }
        }
    }

    val content = uiState.showContentOrNull

    SignedInScreenScaffold(
        topBar = {
            HappyPiesAppBar(
                title = {},
                navigationIcon = null,
                actions = { content?.let { AccountMenu(it.initials, onDeleteAccountClick = onDeleteAccountClick, onLogoutClick = { showLogoutDialog = true }) } }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddReport,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(stringResource(Res.string.common_new_report)) }
            )
        }
    ) { padding ->
        PagingLazyColumn(
            items = reports,
            snackbarHostState = snackbarHostState,
            showOfflineMessage = showOfflineMessage,
            onOfflineMessageShown = onOfflineMessageShown,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (uiState) {
                is ClientHomeUiState.ShowContent -> headerWithReports(uiState.firstName, uiState.dogNames, uiState.trainer.name, reports, onReportClick)
                ClientHomeUiState.Loading -> loading()
                is ClientHomeUiState.Error -> error(uiState.message, onRetry)
            }
        }
    }
}

private fun LazyListScope.headerWithReports(
    firstName: String?,
    dogNames: List<String>,
    trainerName: String,
    reports: LazyPagingItems<ReportListItem>,
    onReportClick: (reportId: String) -> Unit
) {
    item(key = "header", contentType = "header") { Header(firstName, dogNames, trainerName) }
    item(key = "reportsTitle", contentType = "reportsTitle") { ReportsTitle() }
    reportItems(reports, onReportClick, emptyContent = {
        EmptyReportsCard(
            title = stringResource(Res.string.client_home_empty_title),
            message = stringResource(Res.string.client_home_empty_message)
        )
    })
}

private fun LazyListScope.loading() {
    item(key = "progress", contentType = "progress") { CenteredProgress() }
}

private fun LazyListScope.error(message: StringResource, onRetry: () -> Unit) {
    item(key = "error", contentType = "error") {
        ErrorWithRetry(stringResource(message), onRetry)
    }
}

@Composable
private fun Header(firstName: String?, dogNames: List<String>, trainerName: String) {
    Column(modifier = Modifier.padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        firstName?.let { Text(text = stringResource(Res.string.common_greeting, it), style = MaterialTheme.typography.headlineLarge) }
        Text(
            text = (dogNames + stringResource(Res.string.client_home_trainer, trainerName)).joinToString(" · "),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AccountMenu(initials: String, onDeleteAccountClick: () -> Unit, onLogoutClick: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val menuDescription = stringResource(Res.string.client_home_account_menu)
    Box {
        Surface(
            onClick = { expanded = true },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .size(40.dp)
                .clearAndSetSemantics { contentDescription = menuDescription }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(text = initials, style = MaterialTheme.typography.labelLarge)
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.client_home_delete_account), color = MaterialTheme.colorScheme.error) },
                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                onClick = {
                    expanded = false
                    onDeleteAccountClick()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.common_logout)) },
                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null) },
                onClick = {
                    expanded = false
                    onLogoutClick()
                }
            )
        }
    }
}

@Composable
private fun DeleteAccountDialog(
    buttonsEnabled: Boolean,
    dismissible: Boolean,
    showProgress: Boolean,
    onDismiss: () -> Unit,
    onConfirmClick: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = dismissible, dismissOnClickOutside = dismissible),
        title = { Text(stringResource(Res.string.client_home_delete_account_title)) },
        text = { Text(stringResource(Res.string.client_home_delete_account_message)) },
        confirmButton = {
            TextButton(onClick = onConfirmClick, enabled = buttonsEnabled) {
                if (showProgress) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(Res.string.common_delete), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = buttonsEnabled) {
                Text(stringResource(Res.string.common_cancel))
            }
        }
    )
}

@Composable
private fun ReportsTitle() {
    Text(
        text = stringResource(Res.string.client_home_reports_title),
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp)
    )
}

private val ClientHomeUiState.showContentOrNull: ClientHomeUiState.ShowContent?
    get() = when (this) {
        is ClientHomeUiState.ShowContent -> this
        ClientHomeUiState.Loading, is ClientHomeUiState.Error -> null
    }