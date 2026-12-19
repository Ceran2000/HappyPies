package pl.ceranka.happypies.ui.screen.trainer_materials

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.materials_add
import happypies.sharedui.generated.resources.materials_client_count
import happypies.sharedui.generated.resources.materials_no_access
import happypies.sharedui.generated.resources.materials_title
import happypies.sharedui.generated.resources.materials_trainer_empty_message
import happypies.sharedui.generated.resources.materials_trainer_empty_title
import happypies.sharedui.generated.resources.materials_trainer_subtitle
import org.jetbrains.compose.resources.pluralStringResource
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
fun TrainerMaterialsScreen(onAddMaterialClick: () -> Unit, onMaterialClick: (materialId: String) -> Unit) {
    val viewModel = koinViewModel<TrainerMaterialsViewModel>()
    val materials = viewModel.materials.collectAsLazyPagingItems()
    val snackbarHostState = remember { SnackbarHostState() }

    SnackbarEffect(viewModel.snackbarMessages, snackbarHostState)

    TrainerMaterialsContent(
        materials = materials,
        snackbarHostState = snackbarHostState,
        onAddMaterialClick = onAddMaterialClick,
        onMaterialClick = onMaterialClick
    )
}

@Composable
private fun TrainerMaterialsContent(
    materials: LazyPagingItems<MaterialListItem>,
    snackbarHostState: SnackbarHostState,
    onAddMaterialClick: () -> Unit,
    onMaterialClick: (materialId: String) -> Unit
) {
    SignedInScreenScaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddMaterialClick,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(stringResource(Res.string.materials_add)) }
            )
        }
    ) { padding ->
        PagingLazyColumn(
            items = materials,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 96.dp),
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
                text = stringResource(Res.string.materials_trainer_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun LazyListScope.materialItems(materials: LazyPagingItems<MaterialListItem>, onMaterialClick: (materialId: String) -> Unit) {
    pagingItems(
        items = materials,
        key = { it.id },
        contentType = { it.contentType },
        emptyContent = {
            EmptyListCard(
                title = stringResource(Res.string.materials_trainer_empty_title),
                message = stringResource(Res.string.materials_trainer_empty_message)
            )
        }
    ) { material ->
        when (material) {
            is MaterialListItem.Readable -> MaterialCard(material, onClick = { onMaterialClick(material.id) })
            is MaterialListItem.Unreadable -> UnreadableMaterialCard()
        }
    }
}

private val MaterialListItem.contentType: String get() = when (this) {
    is MaterialListItem.Readable -> "material"
    is MaterialListItem.Unreadable -> "unreadableMaterial"
}

@Composable
private fun MaterialCard(material: MaterialListItem.Readable, onClick: () -> Unit) {
    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        MaterialCardContent(
            title = material.title,
            description = material.description,
            mediaCounts = material.mediaCounts,
            showMediaSummary = material.showMediaSummary
        ) {
            AccessChip(clientCount = material.clientCount, showNoAccessLabel = material.showNoAccessLabel)
        }
    }
}

@Composable
private fun AccessChip(clientCount: Int, showNoAccessLabel: Boolean) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
    ) {
        Text(
            text = if (showNoAccessLabel) {
                stringResource(Res.string.materials_no_access)
            } else {
                pluralStringResource(Res.plurals.materials_client_count, clientCount, clientCount)
            },
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
