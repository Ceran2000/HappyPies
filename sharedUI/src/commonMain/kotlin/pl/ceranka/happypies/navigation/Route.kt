package pl.ceranka.happypies.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface Route : NavKey {

    @Serializable
    sealed interface SignedOut : Route

    @Serializable
    sealed interface SignedIn : Route {
        val showNavigationBar: Boolean
    }

    @Serializable
    data object Login : SignedOut

    @Serializable
    data object InvitationCode : SignedOut

    @Serializable
    data class AcceptInvitation(val code: String) : SignedOut

    @Serializable
    data class ForgotPassword(val email: String) : SignedOut

    @Serializable
    data class ResetPassword(val code: String) : SignedOut

    @Serializable
    data object ClientList : SignedIn {
        override val showNavigationBar: Boolean get() = true
    }

    @Serializable
    data object InviteClient : SignedIn {
        override val showNavigationBar: Boolean get() = false
    }

    @Serializable
    data class ClientHome(val clientId: String) : SignedIn {
        override val showNavigationBar: Boolean get() = true
    }

    @Serializable
    data class ClientProfile(val clientId: String) : SignedIn {
        override val showNavigationBar: Boolean get() = false
    }

    @Serializable
    data class ClientDetail(val clientId: String) : SignedIn {
        override val showNavigationBar: Boolean get() = true
    }

    @Serializable
    data class ReportDetail(val clientId: String, val reportId: String) : SignedIn {
        override val showNavigationBar: Boolean get() = true
    }

    @Serializable
    data class AddReport(val clientId: String) : SignedIn {
        override val showNavigationBar: Boolean get() = false
    }

    @Serializable
    data class EditReport(val reportId: String) : SignedIn {
        override val showNavigationBar: Boolean get() = false
    }

    @Serializable
    data object TrainerMaterials : SignedIn {
        override val showNavigationBar: Boolean get() = true
    }

    @Serializable
    data object AddMaterial : SignedIn {
        override val showNavigationBar: Boolean get() = false
    }

    @Serializable
    data class TrainerMaterialDetail(val materialId: String) : SignedIn {
        override val showNavigationBar: Boolean get() = true
    }

    @Serializable
    data class EditMaterial(val materialId: String) : SignedIn {
        override val showNavigationBar: Boolean get() = false
    }

    @Serializable
    data class MaterialAccess(val materialId: String) : SignedIn {
        override val showNavigationBar: Boolean get() = false
    }

    @Serializable
    data object ClientMaterials : SignedIn {
        override val showNavigationBar: Boolean get() = true
    }

    @Serializable
    data class ClientMaterialDetail(val materialId: String) : SignedIn {
        override val showNavigationBar: Boolean get() = true
    }
}