package pl.ceranka.happypies.navigation

import androidx.compose.runtime.mutableIntStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import pl.ceranka.happypies.fakes.trainer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MainTabsStateTest {

    private val clientsStack = NavBackStack<NavKey>(Route.ClientList)
    private val materialsStack = NavBackStack<NavKey>(Route.TrainerMaterials)
    private val state = MainTabsState(MainTab.forAccount(trainer), listOf(clientsStack, materialsStack), mutableIntStateOf(0))

    @Test
    fun selectingAnotherTabKeepsBothStacks() {
        clientsStack.add(Route.ClientDetail("client-1"))

        state.selectTab(1)

        assertEquals(1, state.selectedTabIndex)
        assertEquals(listOf(Route.ClientList, Route.ClientDetail("client-1")), clientsStack.toList())
        assertEquals(listOf<NavKey>(Route.TrainerMaterials), materialsStack.toList())
    }

    @Test
    fun selectingTheCurrentTabReturnsToItsRoot() {
        clientsStack.add(Route.ClientDetail("client-1"))
        clientsStack.add(Route.ReportDetail("client-1", "report-1"))

        state.selectTab(0)

        assertEquals(listOf<NavKey>(Route.ClientList), clientsStack.toList())
    }

    @Test
    fun backPopsTheCurrentTabStack() {
        state.selectTab(1)
        materialsStack.add(Route.ClientDetail("client-1"))

        state.goBack()

        assertEquals(1, state.selectedTabIndex)
        assertEquals(listOf<NavKey>(Route.TrainerMaterials), materialsStack.toList())
    }

    @Test
    fun backFromAnotherTabRootReturnsToTheStartTab() {
        state.selectTab(1)

        state.goBack()

        assertEquals(0, state.selectedTabIndex)
        assertEquals(listOf<NavKey>(Route.TrainerMaterials), materialsStack.toList())
    }

    @Test
    fun navigationBarFollowsTheCurrentRoute() {
        assertTrue(state.showNavigationBar)

        clientsStack.add(Route.InviteClient)

        assertFalse(state.showNavigationBar)
    }
}