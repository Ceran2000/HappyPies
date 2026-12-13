package pl.ceranka.happypies.ui.media_form

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReportFormFieldsTest {

    private val formFields = FormFields()

    private fun fill(title: String, description: String = "") {
        formFields.titleState.setTextAndPlaceCursorAtEnd(title)
        formFields.descriptionState.setTextAndPlaceCursorAtEnd(description)
    }

    @Test
    fun valuesAreTrimmed() {
        fill(title = "  Przywołanie ", description = " Trzy próby  ")

        assertEquals("Przywołanie", formFields.title)
        assertEquals("Trzy próby", formFields.description)
    }

    @Test
    fun blankTitleBecomesEmpty() {
        fill(title = "   ", description = "Trzy próby")

        assertEquals("", formFields.title)
    }

    @Test
    fun blankDescriptionBecomesNull() {
        fill(title = "Przywołanie", description = "   ")

        assertNull(formFields.description)
    }
}