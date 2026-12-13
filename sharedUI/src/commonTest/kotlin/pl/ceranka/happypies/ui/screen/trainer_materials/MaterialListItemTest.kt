package pl.ceranka.happypies.ui.screen.trainer_materials

import pl.ceranka.happypies.data.material.Material
import pl.ceranka.happypies.data.material.MaterialEntry
import pl.ceranka.happypies.data.media.MediaItem
import pl.ceranka.happypies.data.media.MediaType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MaterialListItemTest {

    private val photo = MediaItem(MediaType.PHOTO, "trainers/t/materials/p", "https://example.com/p", 1_000)
    private val video = MediaItem(MediaType.VIDEO, "trainers/t/materials/v", "https://example.com/v", 1_000)

    private fun material(media: List<MediaItem> = emptyList(), clientIds: List<String> = emptyList()) = Material(
        id = "m1",
        trainerId = "trainer-1",
        title = "Siad",
        description = "Krótko",
        media = media,
        clientIds = clientIds,
        createdAt = 1_000,
        updatedAt = 1_000
    )

    private fun item(material: Material) = MaterialListItem.Readable.from(material)

    @Test
    fun countsVideosBeforePhotos() {
        val item = item(material(media = listOf(photo, video, photo)))

        assertEquals(listOf(MediaCount(MediaType.VIDEO, 1), MediaCount(MediaType.PHOTO, 2)), item.mediaCounts)
        assertTrue(item.showMediaSummary)
    }

    @Test
    fun skipsMediaTypesWithoutFiles() {
        assertEquals(listOf(MediaCount(MediaType.PHOTO, 1)), item(material(media = listOf(photo))).mediaCounts)
    }

    @Test
    fun materialWithoutMediaHidesTheSummary() {
        val item = item(material())

        assertEquals(emptyList(), item.mediaCounts)
        assertFalse(item.showMediaSummary)
    }

    @Test
    fun noClientsShowsTheNoAccessLabel() {
        assertTrue(item(material()).showNoAccessLabel)
    }

    @Test
    fun clientsAreCounted() {
        val item = item(material(clientIds = listOf("c1", "c2")))

        assertEquals(2, item.clientCount)
        assertFalse(item.showNoAccessLabel)
    }

    @Test
    fun unreadableEntryStaysUnreadable() {
        assertEquals(MaterialListItem.Unreadable("m2"), MaterialListItem.from(MaterialEntry.Unreadable("m2")))
    }
}