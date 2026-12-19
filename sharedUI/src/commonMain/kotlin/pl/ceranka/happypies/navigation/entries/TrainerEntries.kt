package pl.ceranka.happypies.navigation.entries

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import pl.ceranka.happypies.navigation.Route
import pl.ceranka.happypies.ui.screen.add_material.AddMaterialScreen
import pl.ceranka.happypies.ui.screen.client_details.ClientDetailsScreen
import pl.ceranka.happypies.ui.screen.client_list.ClientListScreen
import pl.ceranka.happypies.ui.screen.edit_material.EditMaterialScreen
import pl.ceranka.happypies.ui.screen.invite_client.InviteClientScreen
import pl.ceranka.happypies.ui.screen.material_access.MaterialAccessScreen
import pl.ceranka.happypies.ui.screen.trainer_material_details.TrainerMaterialDetailsScreen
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
        TrainerMaterialsScreen(
            onAddMaterialClick = { backStack.add(Route.AddMaterial) },
            onMaterialClick = { materialId -> backStack.add(Route.TrainerMaterialDetail(materialId)) }
        )
    }
    entry<Route.TrainerMaterialDetail> { route ->
        TrainerMaterialDetailsScreen(
            materialId = route.materialId,
            onBack = onNavigateBack,
            onEditClick = { backStack.add(Route.EditMaterial(route.materialId)) },
            onAccessClick = { backStack.add(Route.MaterialAccess(route.materialId)) },
            onDeleted = onNavigateBack
        )
    }
    entry<Route.MaterialAccess> { route ->
        MaterialAccessScreen(
            materialId = route.materialId,
            onClose = onNavigateBack
        )
    }
    entry<Route.EditMaterial> { route ->
        EditMaterialScreen(
            materialId = route.materialId,
            onSaved = onNavigateBack,
            onCancel = onNavigateBack
        )
    }
    entry<Route.AddMaterial> {
        AddMaterialScreen(
            onSaved = onNavigateBack,
            onCancel = onNavigateBack
        )
    }
}