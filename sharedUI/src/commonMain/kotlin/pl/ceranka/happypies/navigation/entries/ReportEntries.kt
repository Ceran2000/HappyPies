package pl.ceranka.happypies.navigation.entries

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import pl.ceranka.happypies.navigation.Route
import pl.ceranka.happypies.ui.screen.add_edit_report.AddReportScreen
import pl.ceranka.happypies.ui.screen.add_edit_report.EditReportScreen
import pl.ceranka.happypies.ui.screen.report_details.ReportDetailsScreen

fun EntryProviderScope<NavKey>.reportEntries(backStack: NavBackStack<NavKey>) {
    val onNavigateBack: () -> Unit = { backStack.removeLastOrNull() }

    entry<Route.ReportDetail> { route ->
        ReportDetailsScreen(
            clientId = route.clientId,
            reportId = route.reportId,
            onBack = onNavigateBack,
            onEditReport = { backStack.add(Route.EditReport(route.reportId)) },
            onDeleted = onNavigateBack
        )
    }
    entry<Route.AddReport> { route ->
        AddReportScreen(
            clientId = route.clientId,
            onSaved = onNavigateBack,
            onCancel = onNavigateBack
        )
    }
    entry<Route.EditReport> { route ->
        EditReportScreen(
            reportId = route.reportId,
            onSaved = onNavigateBack,
            onCancel = onNavigateBack
        )
    }
}