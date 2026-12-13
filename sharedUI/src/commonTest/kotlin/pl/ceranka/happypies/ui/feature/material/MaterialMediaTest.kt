package pl.ceranka.happypies.ui.feature.material

import pl.ceranka.happypies.data.media.MediaItem
import pl.ceranka.happypies.data.media.MediaType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MaterialMediaTest {

    private val video = MediaItem(MediaType.VIDEO, "trainers/t1/materials/v1", "https://example.com/v1", 74_000_000)
    private val photo = MediaItem(MediaType.PHOTO, "trainers/t1/materials/p1", "https://example.com/p1", 1_000_000)

    @Test
    fun splitsMediaIntoVideosAndPhotosInOrder() {
        val media = MaterialMedia.from(listOf(photo, video, photo.copy(downloadUrl = "https://example.com/p2")))

        assertEquals(listOf(MaterialVideo("https://example.com/v1", 74_000_000)), media.videos)
        assertEquals(listOf("https://example.com/p1", "https://example.com/p2"), media.photoUrls)
        assertTrue(media.showMediaCard)
        assertTrue(media.showVideosSection)
        assertTrue(media.showPhotosSection)
    }

    @Test
    fun noMediaHidesTheMediaCard() {
        val media = MaterialMedia.from(emptyList())

        assertFalse(media.showMediaCard)
        assertFalse(media.showVideosSection)
        assertFalse(media.showPhotosSection)
    }
}