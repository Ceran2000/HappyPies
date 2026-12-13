package pl.ceranka.happypies.navigation.entries

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import pl.ceranka.happypies.navigation.Route
import pl.ceranka.happypies.ui.screen.accept_invitation.AcceptInvitationScreen
import pl.ceranka.happypies.ui.screen.forgot_password.ForgotPasswordScreen
import pl.ceranka.happypies.ui.screen.invitation_code.InvitationCodeScreen
import pl.ceranka.happypies.ui.screen.login.LoginScreen
import pl.ceranka.happypies.ui.screen.reset_password.ResetPasswordScreen

fun EntryProviderScope<NavKey>.signedOutEntries(backStack: NavBackStack<NavKey>) {
    val onNavigateBack: () -> Unit = { backStack.removeLastOrNull() }
    val onNavigateBackToLogin: () -> Unit = {
        backStack.clear()
        backStack.add(Route.Login)
    }

    entry<Route.Login> {
        LoginScreen(
            onForgotPasswordClick = { email -> backStack.add(Route.ForgotPassword(email)) },
            onHaveInvitationClick = { backStack.add(Route.InvitationCode) }
        )
    }
    entry<Route.ForgotPassword> { route ->
        ForgotPasswordScreen(
            email = route.email,
            onBack = onNavigateBack,
            onBackToLogin = onNavigateBackToLogin
        )
    }
    entry<Route.ResetPassword> { route ->
        ResetPasswordScreen(
            code = route.code,
            onBack = onNavigateBack
        )
    }
    entry<Route.InvitationCode> {
        InvitationCodeScreen(
            onFound = { code -> backStack.add(Route.AcceptInvitation(code)) },
            onBack = onNavigateBack
        )
    }
    entry<Route.AcceptInvitation> { route ->
        AcceptInvitationScreen(
            code = route.code,
            onBack = onNavigateBack,
            onBackToLogin = onNavigateBackToLogin
        )
    }
}