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
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.client_home_empty_message
import happypies.sharedui.generated.resources.client_home_empty_title
import happypies.sharedui.generated.resources.client_home_reports_title
import happypies.sharedui.generated.resources.client_home_trainer
import happypies.sharedui.generated.resources.client_profile_title
import happypies.sharedui.generated.resources.common_greeting
import happypies.sharedui.generated.resources.common_new_report
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import pl.ceranka.happypies.ui.component.CenteredProgress
import pl.ceranka.happypies.ui.component.ErrorWithRetry
import pl.ceranka.happypies.ui.component.HappyPiesAppBar
import pl.ceranka.happypies.ui.component.SignedInScreenScaffold
import pl.ceranka.happypies.ui.component.paging.EmptyListCard
import pl.ceranka.happypies.ui.component.paging.PagingLazyColumn
import pl.ceranka.happypies.ui.feature.report.ReportListItem
import pl.ceranka.happypies.ui.feature.report.reportItems
import pl.ceranka.happypies.ui.util.SnackbarEffect

@Composable
fun ClientHomeScreen(
    clientId: String,
    onAddReport: () -> Unit,
    onReportClick: (reportId: String) -> Unit,
    onProfileClick: () -> Unit
) {
    val viewModel = koinViewModel<ClientHomeViewModel> { parametersOf(clientId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val reports = viewModel.reports.collectAsLazyPagingItems()
    val snackbarHostState = remember { SnackbarHostState() }

    SnackbarEffect(viewModel.snackbarMessages, snackbarHostState)

    ClientHomeContent(
        uiState = uiState,
        reports = reports,
        snackbarHostState = snackbarHostState,
        onAddReport = onAddReport,
        onReportClick = onReportClick,
        onProfileClick = onProfileClick,
        onRetry = viewModel::onRetry
    )
}

@Composable
private fun ClientHomeContent(
    uiState: ClientHomeUiState,
    reports: LazyPagingItems<ReportListItem>,
    snackbarHostState: SnackbarHostState,
    onAddReport: () -> Unit,
    onReportClick: (reportId: String) -> Unit,
    onProfileClick: () -> Unit,
    onRetry: () -> Unit
) {
    val content = uiState.showContentOrNull

    SignedInScreenScaffold(
        topBar = {
            HappyPiesAppBar(
                title = {},
                navigationIcon = null,
                actions = { content?.let { ProfileButton(it.initials, onClick = onProfileClick) } }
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
        EmptyListCard(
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
private fun ProfileButton(initials: String, onClick: () -> Unit) {
    val description = stringResource(Res.string.client_profile_title)
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .size(40.dp)
            .clearAndSetSemantics { contentDescription = description }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = initials, style = MaterialTheme.typography.labelLarge)
        }
    }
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