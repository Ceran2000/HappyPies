package pl.ceranka.happypies.ui.feature.media_form

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import kotlin.test.Test
import kotlin.test.assertNull

class ReportFormFieldsTest {

    private val formFields = FormFields()

    private fun fill(title: String, description: String = "") {
        formFields.titleState.setTextAndPlaceCursorAtEnd(title)
        formFields.descriptionState.setTextAndPlaceCursorAtEnd(description)
    }

    @Test
    fun blankDescriptionBecomesNull() {
        fill(title = "Przywołanie", description = "   ")

        assertNull(formFields.description)
    }
}