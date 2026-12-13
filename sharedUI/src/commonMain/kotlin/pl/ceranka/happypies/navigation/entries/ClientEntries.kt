package pl.ceranka.happypies.navigation.entries

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import pl.ceranka.happypies.navigation.Route
import pl.ceranka.happypies.ui.screen.client_home.ClientHomeScreen
import pl.ceranka.happypies.ui.screen.client_materials.ClientMaterialsScreen

fun EntryProviderScope<NavKey>.clientEntries(
    backStack: NavBackStack<NavKey>,
    onLogout: () -> Unit
) {
    entry<Route.ClientHome> { route ->
        ClientHomeScreen(
            clientId = route.clientId,
            onAddReport = { backStack.add(Route.AddReport(route.clientId)) },
            onReportClick = { reportId -> backStack.add(Route.ReportDetail(route.clientId, reportId)) },
            onLogout = onLogout
        )
    }
    entry<Route.ClientMaterials> {
        ClientMaterialsScreen()
    }
}