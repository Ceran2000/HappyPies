package pl.ceranka.happypies.ui.common

const val MIN_PASSWORD_LENGTH = 8

enum class PasswordsCheck {
    INCOMPLETE,
    DIFFER,
    MATCH;

    companion object {
        fun of(password: CharSequence, repeated: CharSequence): PasswordsCheck = when {
            password.isNotEmpty() && password.contentEquals(repeated) -> MATCH
            repeated.isNotEmpty() && !password.contentEquals(repeated) -> DIFFER
            else -> INCOMPLETE
        }
    }
}