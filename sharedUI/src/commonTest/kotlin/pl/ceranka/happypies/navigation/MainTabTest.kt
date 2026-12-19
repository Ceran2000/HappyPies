package pl.ceranka.happypies.navigation

import pl.ceranka.happypies.data.account.Account
import pl.ceranka.happypies.data.user.UserRole
import pl.ceranka.happypies.fakes.trainer
import kotlin.test.Test
import kotlin.test.assertEquals

class MainTabTest {

    @Test
    fun trainerTabsStartWithClientList() {
        val roots = MainTab.forAccount(trainer).map { it.root }

        assertEquals(listOf(Route.ClientList, Route.TrainerMaterials), roots)
    }

    @Test
    fun clientTabsStartWithOwnReports() {
        val client = Account("client-1", "ola@przyklad.pl", "Ola Klient", UserRole.CLIENT)

        val roots = MainTab.forAccount(client).map { it.root }

        assertEquals(listOf(Route.ClientHome("client-1"), Route.ClientMaterials), roots)
    }
}