package pl.ceranka.happypies.ui.screen.material_details

import pl.ceranka.happypies.data.material.Material
import pl.ceranka.happypies.data.media.MediaItem
import pl.ceranka.happypies.data.media.MediaType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MaterialDetailsUiStateTest {

    private val video = MediaItem(MediaType.VIDEO, "trainers/t1/materials/v1", "https://example.com/v1", 74_000_000)
    private val photo = MediaItem(MediaType.PHOTO, "trainers/t1/materials/p1", "https://example.com/p1", 1_000_000)

    private fun material(media: List<MediaItem>, clientIds: List<String> = emptyList()) = Material(
        id = "m1",
        trainerId = "t1",
        title = "Siad",
        description = null,
        media = media,
        clientIds = clientIds,
        createdAt = 1_000,
        updatedAt = 1_000
    )

    @Test
    fun splitsMediaIntoVideosAndPhotosInOrder() {
        val content = MaterialDetailsUiState.ShowContent.from(material(listOf(photo, video, photo.copy(downloadUrl = "https://example.com/p2"))))

        assertEquals(listOf(MaterialVideo("https://example.com/v1", 74_000_000)), content.videos)
        assertEquals(listOf("https://example.com/p1", "https://example.com/p2"), content.photoUrls)
        assertTrue(content.showMediaCard)
        assertTrue(content.showVideosSection)
        assertTrue(content.showPhotosSection)
    }

    @Test
    fun materialWithoutMediaHidesTheMediaCard() {
        val content = MaterialDetailsUiState.ShowContent.from(material(emptyList()))

        assertFalse(content.showMediaCard)
        assertFalse(content.showVideosSection)
        assertFalse(content.showPhotosSection)
    }

    @Test
    fun onlyPhotosHidesTheVideosSection() {
        val content = MaterialDetailsUiState.ShowContent.from(material(listOf(photo)))

        assertFalse(content.showVideosSection)
        assertTrue(content.showPhotosSection)
    }

    @Test
    fun accessLabelFollowsTheClientCount() {
        assertTrue(MaterialDetailsUiState.ShowContent.from(material(emptyList())).showNoAccessLabel)

        val shared = MaterialDetailsUiState.ShowContent.from(material(emptyList(), clientIds = listOf("c1", "c2")))
        assertFalse(shared.showNoAccessLabel)
        assertEquals(2, shared.clientCount)
    }
}