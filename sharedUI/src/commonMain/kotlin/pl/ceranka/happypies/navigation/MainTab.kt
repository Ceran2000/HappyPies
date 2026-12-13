package pl.ceranka.happypies.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.ui.graphics.vector.ImageVector
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.main_navigation_clients
import happypies.sharedui.generated.resources.main_navigation_materials
import happypies.sharedui.generated.resources.main_navigation_reports
import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.data.account.Account
import pl.ceranka.happypies.data.user.UserRole

data class MainTab(
    val root: Route.SignedIn,
    val label: StringResource,
    val icon: ImageVector
) {
    companion object {
        fun forAccount(account: Account): List<MainTab> = when (account.role) {
            UserRole.TRAINER -> listOf(
                MainTab(Route.ClientList, Res.string.main_navigation_clients, Icons.Rounded.Group),
                MainTab(Route.TrainerMaterials, Res.string.main_navigation_materials, Icons.Rounded.VideoLibrary)
            )
            UserRole.CLIENT -> listOf(
                MainTab(Route.ClientHome(account.uid), Res.string.main_navigation_reports, Icons.Rounded.Description),
                MainTab(Route.ClientMaterials, Res.string.main_navigation_materials, Icons.Rounded.VideoLibrary)
            )
        }
    }
}