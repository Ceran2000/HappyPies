package pl.ceranka.happypies.navigation.entries

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import pl.ceranka.happypies.navigation.Route
import pl.ceranka.happypies.ui.screen.add_material.AddMaterialScreen
import pl.ceranka.happypies.ui.screen.client_details.ClientDetailsScreen
import pl.ceranka.happypies.ui.screen.client_list.ClientListScreen
import pl.ceranka.happypies.ui.screen.invite_client.InviteClientScreen
import pl.ceranka.happypies.ui.screen.trainer_materials.TrainerMaterialsScreen

fun EntryProviderScope<NavKey>.trainerEntries(
    backStack: NavBackStack<NavKey>,
    onLogout: () -> Unit
) {
    val onNavigateBack: () -> Unit = { backStack.removeLastOrNull() }

    entry<Route.ClientList> {
        ClientListScreen(
            onClientClick = { clientId -> backStack.add(Route.ClientDetail(clientId)) },
            onInviteClick = { backStack.add(Route.InviteClient) },
            onLogout = onLogout
        )
    }
    entry<Route.InviteClient> {
        InviteClientScreen(
            onSent = onNavigateBack,
            onBack = onNavigateBack
        )
    }
    entry<Route.ClientDetail> { route ->
        ClientDetailsScreen(
            clientId = route.clientId,
            onBack = onNavigateBack,
            onAddReport = { backStack.add(Route.AddReport(route.clientId)) },
            onReportClick = { reportId -> backStack.add(Route.ReportDetail(route.clientId, reportId)) },
            onClientDeleted = onNavigateBack
        )
    }
    entry<Route.TrainerMaterials> {
        TrainerMaterialsScreen(onAddMaterialClick = { backStack.add(Route.AddMaterial) })
    }
    entry<Route.AddMaterial> {
        AddMaterialScreen(
            onSaved = onNavigateBack,
            onCancel = onNavigateBack
        )
    }
}