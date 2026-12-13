package pl.ceranka.happypies.ui.screen.trainer_materials

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Videocam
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.materials_add
import happypies.sharedui.generated.resources.materials_client_count
import happypies.sharedui.generated.resources.materials_no_access
import happypies.sharedui.generated.resources.materials_photo_count
import happypies.sharedui.generated.resources.materials_title
import happypies.sharedui.generated.resources.materials_trainer_empty_message
import happypies.sharedui.generated.resources.materials_trainer_empty_title
import happypies.sharedui.generated.resources.materials_trainer_subtitle
import happypies.sharedui.generated.resources.materials_unreadable
import happypies.sharedui.generated.resources.materials_video_count
import happypies.sharedui.generated.resources.paging_offline_stale
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import pl.ceranka.happypies.data.media.MediaType
import pl.ceranka.happypies.ui.common.EventEffect
import pl.ceranka.happypies.ui.common.SignedInScreenScaffold
import pl.ceranka.happypies.ui.paging.EmptyListCard
import pl.ceranka.happypies.ui.paging.PagingLazyColumn
import pl.ceranka.happypies.ui.paging.pagingItems

@Composable
fun TrainerMaterialsScreen(onAddMaterialClick: () -> Unit) {
    val viewModel = koinViewModel<TrainerMaterialsViewModel>()
    val materials = viewModel.materials.collectAsLazyPagingItems()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val offlineMessage = stringResource(Res.string.paging_offline_stale)

    EventEffect(viewModel.offlineMessages) {
        scope.launch { snackbarHostState.showSnackbar(offlineMessage) }
    }

    TrainerMaterialsContent(
        materials = materials,
        snackbarHostState = snackbarHostState,
        onAddMaterialClick = onAddMaterialClick
    )
}

@Composable
private fun TrainerMaterialsContent(
    materials: LazyPagingItems<MaterialListItem>,
    snackbarHostState: SnackbarHostState,
    onAddMaterialClick: () -> Unit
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
            materialItems(materials)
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

private fun LazyListScope.materialItems(materials: LazyPagingItems<MaterialListItem>) {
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
            is MaterialListItem.Readable -> MaterialCard(material)
            is MaterialListItem.Unreadable -> UnreadableMaterialCard()
        }
    }
}

private val MaterialListItem.contentType: String get() = when (this) {
    is MaterialListItem.Readable -> "material"
    is MaterialListItem.Unreadable -> "unreadableMaterial"
}

@Composable
private fun MaterialCard(material: MaterialListItem.Readable) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = material.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            material.description?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (material.showMediaSummary) {
                    MediaSummary(material.mediaCounts, modifier = Modifier.weight(1f))
                } else {
                    Spacer(Modifier.weight(1f))
                }
                AccessChip(clientCount = material.clientCount, showNoAccessLabel = material.showNoAccessLabel)
            }
        }
    }
}

@Composable
private fun MediaSummary(mediaCounts: List<MediaCount>, modifier: Modifier) {
    val parts = mediaCounts.map { it.label() }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            Icons.Rounded.Videocam,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = parts.joinToString(" · "),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MediaCount.label(): String = when (type) {
    MediaType.VIDEO -> pluralStringResource(Res.plurals.materials_video_count, count, count)
    MediaType.PHOTO -> pluralStringResource(Res.plurals.materials_photo_count, count, count)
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

@Composable
private fun UnreadableMaterialCard() {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(Res.string.materials_unreadable),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)
        )
    }
}