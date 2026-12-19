package pl.ceranka.happypies

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import pl.ceranka.happypies.data.account.Account
import pl.ceranka.happypies.navigation.entries.clientEntries
import pl.ceranka.happypies.navigation.entries.reportEntries
import pl.ceranka.happypies.navigation.entries.trainerEntries
import pl.ceranka.happypies.navigation.popTransition
import pl.ceranka.happypies.navigation.pushTransition
import pl.ceranka.happypies.navigation.rememberMainTabsState
import pl.ceranka.happypies.ui.component.MainNavigationBar

@Composable
fun SignedInNavigation(
    account: Account,
    onLogout: () -> Unit
) {
    val tabsState = rememberMainTabsState(account)

    Scaffold(
        bottomBar = {
            AnimatedVisibility(
                visible = tabsState.showNavigationBar,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                MainNavigationBar(
                    tabs = tabsState.tabs,
                    selectedTabIndex = tabsState.selectedTabIndex,
                    onTabClick = tabsState::selectTab
                )
            }
        }
    ) { padding ->
        NavDisplay(
            entries = tabsState.entries { backStack ->
                entryProvider {
                    trainerEntries(backStack, onLogout)
                    clientEntries(backStack, onLogout)
                    reportEntries(backStack)
                }
            },
            onBack = tabsState::goBack,
            modifier = Modifier.padding(padding),
            transitionSpec = { pushTransition() },
            popTransitionSpec = { popTransition() },
            predictivePopTransitionSpec = { popTransition() }
        )
    }
}