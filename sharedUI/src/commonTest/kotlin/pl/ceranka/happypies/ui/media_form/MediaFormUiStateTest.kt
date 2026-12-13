package pl.ceranka.happypies.ui.media_form

import pl.ceranka.happypies.data.media.MediaType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MediaFormUiStateTest {

    private fun video(name: String) = FormMedia.Compressed("file:///$name.mov", "file:///$name.mov", 1_000, MediaType.VIDEO)

    private fun photo(name: String) = FormMedia.Compressed("file:///$name.heic", "file:///$name.heic.jpg", 300_000, MediaType.PHOTO)

    private val manyFiles = (1..10).map { video("v$it") } + (1..10).map { photo("p$it") }

    private val manyMaterialFiles = MediaFormUiState.initial(MediaLimits.MATERIAL).copy(media = manyFiles)

    @Test
    fun manyFilesStillAllowAddingAndSavingAMaterial() {
        assertTrue(manyMaterialFiles.showAddPhotosButton)
        assertTrue(manyMaterialFiles.showAddVideosButton)
        assertFalse(manyMaterialFiles.showMediaLimitError)
        assertTrue(manyMaterialFiles.saveButtonEnabled)
    }

    @Test
    fun materialPickersHaveNoLimit() {
        assertNull(manyMaterialFiles.photoPickerMaxItems)
        assertNull(manyMaterialFiles.videoPickerMaxItems)
    }

    @Test
    fun tooManyFilesBlockSavingAReport() {
        val report = MediaFormUiState.initial(MediaLimits.REPORT).copy(media = manyFiles)

        assertFalse(report.showAddPhotosButton)
        assertFalse(report.showAddVideosButton)
        assertTrue(report.showMediaLimitError)
        assertFalse(report.saveButtonEnabled)
    }

    @Test
    fun addButtonsHideWhileUploading() {
        val uploading = manyMaterialFiles.copy(saveStatus = SaveStatus.Uploading(totalPercent = 40))

        assertFalse(uploading.showAddPhotosButton)
        assertFalse(uploading.showAddVideosButton)
        assertFalse(uploading.cancelButtonEnabled)
    }

    @Test
    fun videoSizeHintShowsTheLimitOfTheForm() {
        assertEquals(150, MediaFormUiState.initial(MediaLimits.MATERIAL).maxVideoMegabytes)
        assertEquals(35, MediaFormUiState.initial(MediaLimits.REPORT).maxVideoMegabytes)
    }
}