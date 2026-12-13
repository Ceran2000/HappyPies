package pl.ceranka.happypies.ui.feature.media_form

import pl.ceranka.happypies.data.media.MediaType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MediaLimitsTest {

    private fun photos(count: Int): List<FormMedia> = List(count) { FormMedia.Compressed("file:///p$it", "file:///p$it.jpg", 100, MediaType.PHOTO) }

    @Test
    fun reportAllowsPhotosUpToTheLimit() {
        assertTrue(photos(4).allowsMoreOf(MediaType.PHOTO, MediaLimits.REPORT))
        assertFalse(photos(5).allowsMoreOf(MediaType.PHOTO, MediaLimits.REPORT))
        assertFalse(photos(5).exceedsLimits(MediaLimits.REPORT))
        assertTrue(photos(6).exceedsLimits(MediaLimits.REPORT))
    }

    @Test
    fun reportPickerOffersTheFreeSlotsButAtLeastOne() {
        assertEquals(3, photos(2).pickerMaxItemsOf(MediaType.PHOTO, MediaLimits.REPORT))
        assertEquals(1, photos(6).pickerMaxItemsOf(MediaType.PHOTO, MediaLimits.REPORT))
    }
}