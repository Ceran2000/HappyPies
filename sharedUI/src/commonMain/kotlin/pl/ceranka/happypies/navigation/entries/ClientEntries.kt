package pl.ceranka.happypies.navigation.entries

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import pl.ceranka.happypies.navigation.Route
import pl.ceranka.happypies.ui.screen.client_home.ClientHomeScreen
import pl.ceranka.happypies.ui.screen.client_material_details.ClientMaterialDetailsScreen
import pl.ceranka.happypies.ui.screen.client_materials.ClientMaterialsScreen
import pl.ceranka.happypies.ui.screen.client_profile.ClientProfileScreen

fun EntryProviderScope<NavKey>.clientEntries(
    backStack: NavBackStack<NavKey>,
    onLogout: () -> Unit
) {
    val onNavigateBack: () -> Unit = { backStack.removeLastOrNull() }

    entry<Route.ClientHome> { route ->
        ClientHomeScreen(
            clientId = route.clientId,
            onAddReport = { backStack.add(Route.AddReport(route.clientId)) },
            onReportClick = { reportId -> backStack.add(Route.ReportDetail(route.clientId, reportId)) },
            onProfileClick = { backStack.add(Route.ClientProfile(route.clientId)) }
        )
    }
    entry<Route.ClientProfile> { route ->
        ClientProfileScreen(clientId = route.clientId, onClose = onNavigateBack, onLogoutClick = onLogout)
    }
    entry<Route.ClientMaterials> {
        ClientMaterialsScreen(
            onMaterialClick = { materialId -> backStack.add(Route.ClientMaterialDetail(materialId)) }
        )
    }
    entry<Route.ClientMaterialDetail> { route ->
        ClientMaterialDetailsScreen(materialId = route.materialId, onBack = onNavigateBack)
    }
}