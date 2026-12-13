package pl.ceranka.happypies.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import pl.ceranka.happypies.data.account.Account

@Stable
class MainTabsState(
    val tabs: List<MainTab>,
    private val backStacks: List<NavBackStack<NavKey>>,
    selectedTabIndex: MutableIntState
) {
    var selectedTabIndex by selectedTabIndex
        private set

    private val currentBackStack: NavBackStack<NavKey> get() = backStacks[selectedTabIndex]

    val showNavigationBar: Boolean
        get() = when (val route = currentBackStack.last()) {
            is Route.SignedIn -> route.showNavigationBar
            else -> false
        }

    fun selectTab(index: Int) {
        if (index == selectedTabIndex) {
            repeat(currentBackStack.size - 1) { currentBackStack.removeLastOrNull() }
        } else {
            selectedTabIndex = index
        }
    }

    fun goBack() {
        if (currentBackStack.size > 1) currentBackStack.removeLastOrNull() else selectedTabIndex = 0
    }

    // Each tab decorates its own stack, so a hidden tab keeps its saved state and ViewModels.
    @Composable
    fun entries(entryProvider: (NavBackStack<NavKey>) -> (NavKey) -> NavEntry<NavKey>): List<NavEntry<NavKey>> {
        val tabEntries = backStacks.map { backStack ->
            rememberDecoratedNavEntries(
                backStack = backStack,
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator()
                ),
                entryProvider = entryProvider(backStack)
            )
        }
        // The start tab stays underneath, so back from another tab's root returns to it.
        return if (selectedTabIndex == 0) tabEntries[0] else tabEntries[0] + tabEntries[selectedTabIndex]
    }
}

@Composable
fun rememberMainTabsState(account: Account): MainTabsState {
    val tabs = remember(account.uid, account.role) { MainTab.forAccount(account) }
    val backStacks = tabs.map { tab -> rememberNavBackStack(routeSavedStateConfiguration, tab.root) }
    val selectedTabIndex = rememberSaveable { mutableIntStateOf(0) }
    return remember(tabs) { MainTabsState(tabs, backStacks, selectedTabIndex) }
}