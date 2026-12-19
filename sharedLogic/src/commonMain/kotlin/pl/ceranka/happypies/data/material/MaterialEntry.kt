package pl.ceranka.happypies.data.material

sealed interface MaterialEntry {
    val id: String

    data class Readable(val material: Material) : MaterialEntry {
        override val id: String get() = material.id
    }

    data class Unreadable(override val id: String) : MaterialEntry
}