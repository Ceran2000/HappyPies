package pl.ceranka.happypies.ui.screen.client_profile

import androidx.compose.foundation.text.input.TextFieldState
import pl.ceranka.happypies.data.client.Dog

class DogRow(val key: Long, initialName: String, initialBreed: String) {
    val nameState = TextFieldState(initialName)
    val breedState = TextFieldState(initialBreed)

    val missingName: Boolean get() = nameState.text.isBlank() && breedState.text.isNotBlank()
}

fun List<DogRow>.toDogs(): List<Dog> = this
    .map { Dog(name = it.nameState.text.trim().toString(), breed = it.breedState.text.trim().toString()) }
    .filter { it.name.isNotEmpty() || it.breed.isNotEmpty() }