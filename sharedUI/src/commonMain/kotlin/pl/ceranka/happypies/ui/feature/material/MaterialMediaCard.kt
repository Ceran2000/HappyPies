package pl.ceranka.happypies.ui.feature.material

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.common_photo_item
import happypies.sharedui.generated.resources.common_video_item
import happypies.sharedui.generated.resources.material_details_open_photo
import happypies.sharedui.generated.resources.material_details_photos
import happypies.sharedui.generated.resources.material_details_play_video
import happypies.sharedui.generated.resources.material_details_videos
import org.jetbrains.compose.resources.stringResource
import pl.ceranka.happypies.ui.component.SectionLabel
import pl.ceranka.happypies.ui.feature.media.MediaGrid
import pl.ceranka.happypies.ui.feature.media.MediaTileFrame
import pl.ceranka.happypies.ui.feature.media.PhotoTileContent
import pl.ceranka.happypies.ui.feature.media.PhotoViewer
import pl.ceranka.happypies.ui.util.formatMegabytes

@Composable
fun MaterialMediaCard(media: MaterialMedia, onVideoClick: (url: String) -> Unit) {
    var openedPhotoIndex by rememberSaveable { mutableStateOf<Int?>(null) }

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (media.showVideosSection) {
                SectionLabel(Res.string.material_details_videos)
                media.videos.forEachIndexed { index, video ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    VideoRow(number = index + 1, video = video, onClick = { onVideoClick(video.downloadUrl) })
                }
            }
            if (media.showPhotosSection) {
                SectionLabel(Res.string.material_details_photos)
                MediaGrid(items = media.photoUrls.withIndex().toList()) { (index, url), modifier ->
                    MediaTileFrame(
                        modifier
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(
                                onClickLabel = stringResource(Res.string.material_details_open_photo),
                                role = Role.Button,
                                onClick = { openedPhotoIndex = index }
                            )
                    ) {
                        PhotoTileContent(model = url, contentDescription = stringResource(Res.string.common_photo_item, index + 1))
                    }
                }
            }
        }
    }

    openedPhotoIndex?.let { index ->
        PhotoViewer(photoUrls = media.photoUrls, initialIndex = index, onClose = { openedPhotoIndex = null })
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