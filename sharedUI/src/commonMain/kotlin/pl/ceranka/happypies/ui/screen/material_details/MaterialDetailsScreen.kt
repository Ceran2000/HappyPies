package pl.ceranka.happypies.ui.screen.material_details

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.client_access_open
import happypies.sharedui.generated.resources.common_cancel
import happypies.sharedui.generated.resources.common_delete
import happypies.sharedui.generated.resources.common_photo_item
import happypies.sharedui.generated.resources.common_video_item
import happypies.sharedui.generated.resources.material_details_access
import happypies.sharedui.generated.resources.material_details_delete
import happypies.sharedui.generated.resources.material_details_delete_message
import happypies.sharedui.generated.resources.material_details_delete_title
import happypies.sharedui.generated.resources.material_details_edit
import happypies.sharedui.generated.resources.material_details_open_photo
import happypies.sharedui.generated.resources.material_details_photos
import happypies.sharedui.generated.resources.material_details_play_video
import happypies.sharedui.generated.resources.material_details_title
import happypies.sharedui.generated.resources.material_details_videos
import happypies.sharedui.generated.resources.materials_client_count
import happypies.sharedui.generated.resources.materials_no_access
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import pl.ceranka.happypies.ui.component.CenteredProgress
import pl.ceranka.happypies.ui.component.ErrorWithRetry
import pl.ceranka.happypies.ui.component.HappyPiesAppBar
import pl.ceranka.happypies.ui.component.SectionLabel
import pl.ceranka.happypies.ui.component.SignedInScreenScaffold
import pl.ceranka.happypies.ui.feature.media.MediaGrid
import pl.ceranka.happypies.ui.feature.media.MediaTileFrame
import pl.ceranka.happypies.ui.feature.media.PhotoTileContent
import pl.ceranka.happypies.ui.feature.media.PhotoViewer
import pl.ceranka.happypies.ui.feature.media.rememberVideoPlayerLauncher
import pl.ceranka.happypies.ui.util.EventEffect
import pl.ceranka.happypies.ui.util.SnackbarEffect
import pl.ceranka.happypies.ui.util.formatMegabytes

@Composable
fun MaterialDetailsScreen(
    materialId: String,
    onBack: () -> Unit,
    onEditClick: () -> Unit,
    onAccessClick: () -> Unit,
    onDeleted: () -> Unit
) {
    val viewModel = koinViewModel<MaterialDetailsViewModel> { parametersOf(materialId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val deleteDialogState by viewModel.deleteDialogState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val videoPlayer = rememberVideoPlayerLauncher()

    SnackbarEffect(viewModel.snackbarMessages, snackbarHostState)
    EventEffect(viewModel.materialDeleted) { onDeleted() }

    MaterialDetailsContent(
        uiState = uiState,
        deleteDialogState = deleteDialogState,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onEditClick = onEditClick,
        onAccessClick = onAccessClick,
        onRetryClick = viewModel::onRetryClick,
        onVideoClick = videoPlayer::play,
        onDeleteClick = viewModel::onDeleteClick,
        onDeleteDismiss = viewModel::onDeleteDismiss,
        onDeleteConfirmClick = viewModel::onDeleteConfirmClick
    )
}

@Composable
private fun MaterialDetailsContent(
    uiState: MaterialDetailsUiState,
    deleteDialogState: DeleteMaterialDialogUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onEditClick: () -> Unit,
    onAccessClick: () -> Unit,
    onRetryClick: () -> Unit,
    onVideoClick: (url: String) -> Unit,
    onDeleteClick: () -> Unit,
    onDeleteDismiss: () -> Unit,
    onDeleteConfirmClick: () -> Unit
) {
    SignedInScreenScaffold(
        topBar = {
            HappyPiesAppBar(
                title = { Text(stringResource(Res.string.material_details_title)) },
                onBackClick = onBack,
                actions = {
                    if (uiState is MaterialDetailsUiState.ShowContent) {
                        IconButton(onClick = onEditClick) {
                            Icon(Icons.Rounded.Edit, contentDescription = stringResource(Res.string.material_details_edit))
                        }
                        IconButton(onClick = onDeleteClick, enabled = deleteDialogState.deleteButtonEnabled) {
                            Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.material_details_delete))
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (uiState) {
                MaterialDetailsUiState.Loading -> CenteredProgress()
                is MaterialDetailsUiState.Error -> ErrorWithRetry(stringResource(uiState.message), onRetryClick)
                is MaterialDetailsUiState.ShowContent -> MaterialContent(uiState, onVideoClick, onAccessClick)
            }
        }
    }

    if (deleteDialogState.showDialog) {
        DeleteMaterialDialog(
            buttonsEnabled = deleteDialogState.buttonsEnabled,
            dismissible = deleteDialogState.dismissible,
            showProgress = deleteDialogState.showProgress,
            onDismiss = onDeleteDismiss,
            onConfirmClick = onDeleteConfirmClick
        )
    }
}

@Composable
private fun MaterialContent(material: MaterialDetailsUiState.ShowContent, onVideoClick: (url: String) -> Unit, onAccessClick: () -> Unit) {
    var openedPhotoIndex by rememberSaveable { mutableStateOf<Int?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(text = material.title, style = MaterialTheme.typography.headlineSmall)
        material.description?.let { Text(text = it, style = MaterialTheme.typography.bodyLarge) }
        if (material.showMediaCard) {
            MediaCard(material, onVideoClick, onPhotoClick = { openedPhotoIndex = it })
        }
        AccessCard(clientCount = material.clientCount, showNoAccessLabel = material.showNoAccessLabel, onClick = onAccessClick)
    }

    openedPhotoIndex?.let { index ->
        PhotoViewer(photoUrls = material.photoUrls, initialIndex = index, onClose = { openedPhotoIndex = null })
    }
}

@Composable
private fun MediaCard(
    material: MaterialDetailsUiState.ShowContent,
    onVideoClick: (url: String) -> Unit,
    onPhotoClick: (photoIndex: Int) -> Unit
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (material.showVideosSection) {
                SectionLabel(Res.string.material_details_videos)
                material.videos.forEachIndexed { index, video ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    VideoRow(number = index + 1, video = video, onClick = { onVideoClick(video.downloadUrl) })
                }
            }
            if (material.showPhotosSection) {
                SectionLabel(Res.string.material_details_photos)
                MediaGrid(items = material.photoUrls.withIndex().toList()) { (index, url), modifier ->
                    MediaTileFrame(
                        modifier
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(
                                onClickLabel = stringResource(Res.string.material_details_open_photo),
                                role = Role.Button,
                                onClick = { onPhotoClick(index) }
                            )
                    ) {
                        PhotoTileContent(model = url, contentDescription = stringResource(Res.string.common_photo_item, index + 1))
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoRow(number: Int, video: MaterialVideo, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClickLabel = stringResource(Res.string.material_details_play_video), role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }
        Text(
            text = stringResource(Res.string.common_video_item, number, formatMegabytes(video.sizeBytes)),
            style = MaterialTheme.typography.titleSmall
        )
    }
}

@Composable
private fun AccessCard(clientCount: Int, showNoAccessLabel: Boolean, onClick: () -> Unit) {
    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Rounded.Group, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Column(modifier = Modifier.weight(1f)) {
                SectionLabel(Res.string.material_details_access)
                if (showNoAccessLabel) {
                    Text(text = stringResource(Res.string.materials_no_access), style = MaterialTheme.typography.bodyLarge)
                } else {
                    Text(
                        text = pluralStringResource(Res.plurals.materials_client_count, clientCount, clientCount),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = stringResource(Res.string.client_access_open),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DeleteMaterialDialog(
    buttonsEnabled: Boolean,
    dismissible: Boolean,
    showProgress: Boolean,
    onDismiss: () -> Unit,
    onConfirmClick: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = dismissible, dismissOnClickOutside = dismissible),
        title = { Text(stringResource(Res.string.material_details_delete_title)) },
        text = { Text(stringResource(Res.string.material_details_delete_message)) },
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