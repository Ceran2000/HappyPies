package pl.ceranka.happypies.ui.feature.media_form

import androidx.compose.foundation.text.input.TextFieldState

class FormFields {
    val titleState = TextFieldState()
    val descriptionState = TextFieldState()

    val title: String get() = titleState.text.toString().trim()
    val description: String? get() = descriptionState.text.toString().trim().ifEmpty { null }
}