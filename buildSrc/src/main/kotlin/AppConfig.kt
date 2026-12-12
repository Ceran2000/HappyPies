// Single source of truth for the app id and link addresses, used by androidApp and sharedLogic.
object AppConfig {
    const val APPLICATION_ID = "pl.ceranka.happypies"
    const val PASSWORD_CHANGED_PATH = "/password-changed"
}

enum class AppEnvironment(val appLinkHost: String, val authLinkHost: String) {
    DEV(appLinkHost = "dev-happypies.web.app", authLinkHost = "happypies-dev.firebaseapp.com"),
    PROD(appLinkHost = "happypies.web.app", authLinkHost = "happypies.firebaseapp.com");

    val passwordResetContinueUrl: String
        get() = "https://$appLinkHost${AppConfig.PASSWORD_CHANGED_PATH}"
}