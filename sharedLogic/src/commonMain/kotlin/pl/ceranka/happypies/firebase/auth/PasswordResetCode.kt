package pl.ceranka.happypies.firebase.auth

object PasswordResetCode {
    private const val LINK_PATH = "/__/auth/action"

    private const val MODE = "resetPassword"

    fun fromLink(path: String, parameters: Map<String, String>): String? {
        if (path.trimEnd('/') != LINK_PATH || parameters["mode"] != MODE) return null
        return parameters["oobCode"]?.takeIf { it.isNotBlank() }
    }
}