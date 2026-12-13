package pl.ceranka.happypies.ui.screen.client_material_details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.client_material_details_added
import happypies.sharedui.generated.resources.material_details_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import pl.ceranka.happypies.ui.component.CenteredProgress
import pl.ceranka.happypies.ui.component.ErrorWithRetry
import pl.ceranka.happypies.ui.component.HappyPiesAppBar
import pl.ceranka.happypies.ui.component.SignedInScreenScaffold
import pl.ceranka.happypies.ui.feature.material.MaterialMediaCard
import pl.ceranka.happypies.ui.feature.media.rememberVideoPlayerLauncher

@Composable
fun ClientMaterialDetailsScreen(materialId: String, onBack: () -> Unit) {
    val viewModel = koinViewModel<ClientMaterialDetailsViewModel> { parametersOf(materialId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val videoPlayer = rememberVideoPlayerLauncher()

    ClientMaterialDetailsContent(
        uiState = uiState,
        onBack = onBack,
        onRetryClick = viewModel::onRetryClick,
        onVideoClick = videoPlayer::play
    )
}

@Composable
private fun ClientMaterialDetailsContent(
    uiState: ClientMaterialDetailsUiState,
    onBack: () -> Unit,
    onRetryClick: () -> Unit,
    onVideoClick: (url: String) -> Unit
) {
    SignedInScreenScaffold(
        topBar = {
            HappyPiesAppBar(
                title = { Text(stringResource(Res.string.material_details_title)) },
                onBackClick = onBack
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (uiState) {
                ClientMaterialDetailsUiState.Loading -> CenteredProgress()
                is ClientMaterialDetailsUiState.Error -> ErrorWithRetry(stringResource(uiState.message), onRetryClick)
                is ClientMaterialDetailsUiState.ShowContent -> MaterialContent(uiState, onVideoClick)
            }
        }
    }
}

@Composable
private fun MaterialContent(material: ClientMaterialDetailsUiState.ShowContent, onVideoClick: (url: String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(text = material.title, style = MaterialTheme.typography.headlineSmall)
        material.description?.let { Text(text = it, style = MaterialTheme.typography.bodyLarge) }
        if (material.media.showMediaCard) {
            MaterialMediaCard(material.media, onVideoClick)
        }
        Text(
            text = stringResource(Res.string.client_material_details_added, material.addedDate),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}