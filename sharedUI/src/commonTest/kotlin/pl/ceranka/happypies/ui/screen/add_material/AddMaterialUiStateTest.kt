package pl.ceranka.happypies.ui.screen.add_material

import pl.ceranka.happypies.data.media.MediaType
import pl.ceranka.happypies.ui.media_form.FormMedia
import pl.ceranka.happypies.ui.media_form.SaveStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AddMaterialUiStateTest {

    private fun video(name: String) = FormMedia.Compressed("file:///$name.mov", "file:///$name.mov", 1_000, MediaType.VIDEO)

    private fun photo(name: String) = FormMedia.Compressed("file:///$name.heic", "file:///$name.heic.jpg", 300_000, MediaType.PHOTO)

    private val manyFiles = AddMaterialUiState.INITIAL.copy(media = (1..10).map { video("v$it") } + (1..10).map { photo("p$it") })

    @Test
    fun manyFilesStillAllowAddingAndSaving() {
        assertTrue(manyFiles.showAddPhotosButton)
        assertTrue(manyFiles.showAddVideosButton)
        assertFalse(manyFiles.showMediaLimitError)
        assertTrue(manyFiles.saveButtonEnabled)
    }

    @Test
    fun pickersHaveNoLimit() {
        assertNull(manyFiles.photoPickerMaxItems)
        assertNull(manyFiles.videoPickerMaxItems)
    }

    @Test
    fun addButtonsHideWhileUploading() {
        val uploading = manyFiles.copy(saveStatus = SaveStatus.Uploading(totalPercent = 40))

        assertFalse(uploading.showAddPhotosButton)
        assertFalse(uploading.showAddVideosButton)
        assertFalse(uploading.cancelButtonEnabled)
    }

    @Test
    fun videoSizeHintShowsTheMaterialLimit() {
        assertEquals(150, AddMaterialUiState.INITIAL.maxVideoMegabytes)
    }
}