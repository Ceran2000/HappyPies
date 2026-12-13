package pl.ceranka.happypies.ui.screen.client_materials

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.materials_client_empty_message
import happypies.sharedui.generated.resources.materials_client_empty_title
import happypies.sharedui.generated.resources.materials_client_subtitle
import happypies.sharedui.generated.resources.materials_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import pl.ceranka.happypies.ui.component.SignedInScreenScaffold
import pl.ceranka.happypies.ui.component.paging.EmptyListCard
import pl.ceranka.happypies.ui.component.paging.PagingLazyColumn
import pl.ceranka.happypies.ui.component.paging.pagingItems
import pl.ceranka.happypies.ui.feature.material.MaterialCardContent
import pl.ceranka.happypies.ui.feature.material.UnreadableMaterialCard
import pl.ceranka.happypies.ui.util.SnackbarEffect

@Composable
fun ClientMaterialsScreen(onMaterialClick: (materialId: String) -> Unit) {
    val viewModel = koinViewModel<ClientMaterialsViewModel>()
    val materials = viewModel.materials.collectAsLazyPagingItems()
    val snackbarHostState = remember { SnackbarHostState() }

    SnackbarEffect(viewModel.snackbarMessages, snackbarHostState)

    ClientMaterialsContent(materials = materials, snackbarHostState = snackbarHostState, onMaterialClick = onMaterialClick)
}

@Composable
private fun ClientMaterialsContent(
    materials: LazyPagingItems<ClientMaterialListItem>,
    snackbarHostState: SnackbarHostState,
    onMaterialClick: (materialId: String) -> Unit
) {
    SignedInScreenScaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        PagingLazyColumn(
            items = materials,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            header()
            materialItems(materials, onMaterialClick)
        }
    }
}

private fun LazyListScope.header() {
    item(contentType = "header") {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(bottom = 4.dp)
        ) {
            Text(text = stringResource(Res.string.materials_title), style = MaterialTheme.typography.headlineLarge)
            Text(
                text = stringResource(Res.string.materials_client_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun LazyListScope.materialItems(materials: LazyPagingItems<ClientMaterialListItem>, onMaterialClick: (materialId: String) -> Unit) {
    pagingItems(
        items = materials,
        key = { it.id },
        contentType = { it.contentType },
        emptyContent = {
            EmptyListCard(
                title = stringResource(Res.string.materials_client_empty_title),
                message = stringResource(Res.string.materials_client_empty_message)
            )
        }
    ) { material ->
        when (material) {
            is ClientMaterialListItem.Readable -> MaterialCard(material, onClick = { onMaterialClick(material.id) })
            is ClientMaterialListItem.Unreadable -> UnreadableMaterialCard()
        }
    }
}

private val ClientMaterialListItem.contentType: String get() = when (this) {
    is ClientMaterialListItem.Readable -> "material"
    is ClientMaterialListItem.Unreadable -> "unreadableMaterial"
}

@Composable
private fun MaterialCard(material: ClientMaterialListItem.Readable, onClick: () -> Unit) {
    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        MaterialCardContent(
            title = material.title,
            description = material.description,
            mediaCounts = material.mediaCounts,
            showMediaSummary = material.showMediaSummary,
            trailing = {}
        )
    }
}