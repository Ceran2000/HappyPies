package pl.ceranka.happypies.ui.feature.media_form

sealed interface SaveStatus {
    data object Idle : SaveStatus
    data class Uploading(val totalPercent: Int) : SaveStatus
    data object Saving : SaveStatus
    data object Saved : SaveStatus
}