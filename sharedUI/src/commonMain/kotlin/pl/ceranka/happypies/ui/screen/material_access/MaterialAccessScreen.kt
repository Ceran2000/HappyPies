package pl.ceranka.happypies.ui.screen.material_access

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.client_access_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import pl.ceranka.happypies.ui.component.CenteredProgress
import pl.ceranka.happypies.ui.component.ErrorWithRetry
import pl.ceranka.happypies.ui.component.HappyPiesAppBar
import pl.ceranka.happypies.ui.component.SignedInScreenScaffold
import pl.ceranka.happypies.ui.feature.material_access.ClientAccessDoneBar
import pl.ceranka.happypies.ui.feature.material_access.ClientAccessList
import pl.ceranka.happypies.ui.util.EventEffect
import pl.ceranka.happypies.ui.util.SnackbarEffect

@Composable
fun MaterialAccessScreen(materialId: String, onClose: () -> Unit) {
    val viewModel = koinViewModel<MaterialAccessViewModel> { parametersOf(materialId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    SnackbarEffect(viewModel.snackbarMessages, snackbarHostState)
    EventEffect(viewModel.closed) { onClose() }

    MaterialAccessContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onBack = onClose,
        onRetryClick = viewModel::onRetryClick,
        onClientClick = viewModel::onClientClick,
        onSelectAllClick = viewModel::onSelectAllClick,
        onDoneClick = viewModel::onDoneClick
    )
}

@Composable
private fun MaterialAccessContent(
    uiState: MaterialAccessUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onRetryClick: () -> Unit,
    onClientClick: (clientId: String) -> Unit,
    onSelectAllClick: () -> Unit,
    onDoneClick: () -> Unit
) {
    SignedInScreenScaffold(
        topBar = {
            HappyPiesAppBar(title = { Text(stringResource(Res.string.client_access_title)) }, onBackClick = onBack)
        },
        bottomBar = {
            when (uiState) {
                MaterialAccessUiState.Loading, is MaterialAccessUiState.LoadError -> Unit
                is MaterialAccessUiState.ShowContent ->
                    ClientAccessDoneBar(isSaving = uiState.isSaving, enabled = uiState.doneButtonEnabled, onDoneClick = onDoneClick)
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (uiState) {
                MaterialAccessUiState.Loading -> CenteredProgress()
                is MaterialAccessUiState.LoadError -> ErrorWithRetry(stringResource(uiState.message), onRetryClick)
                is MaterialAccessUiState.ShowContent -> ClientAccessList(
                    state = uiState.clients,
                    onClientClick = onClientClick,
                    onSelectAllClick = onSelectAllClick,
                    header = {
                        Text(
                            text = uiState.materialTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                        )
                    }
                )
            }
        }
    }
}