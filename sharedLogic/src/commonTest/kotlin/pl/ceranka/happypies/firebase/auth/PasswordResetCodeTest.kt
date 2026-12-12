package pl.ceranka.happypies.firebase.auth

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PasswordResetCodeTest {

    @Test
    fun readsTheCodeFromAPasswordResetLink() {
        assertEquals(CODE, PasswordResetCode.fromLink("/__/auth/action", resetParameters))
    }

    @Test
    fun readsTheCodeWithATrailingSlash() {
        assertEquals(CODE, PasswordResetCode.fromLink("/__/auth/action/", resetParameters))
    }

    @Test
    fun rejectsAnotherAction() {
        assertNull(PasswordResetCode.fromLink("/__/auth/action", resetParameters + ("mode" to "verifyEmail")))
        assertNull(PasswordResetCode.fromLink("/__/auth/action", resetParameters - "mode"))
    }

    @Test
    fun rejectsALinkWithoutACode() {
        assertNull(PasswordResetCode.fromLink("/__/auth/action", resetParameters - "oobCode"))
        assertNull(PasswordResetCode.fromLink("/__/auth/action", resetParameters + ("oobCode" to " ")))
    }

    @Test
    fun rejectsAnotherPath() {
        assertNull(PasswordResetCode.fromLink("/i/ABCD2345", resetParameters))
        assertNull(PasswordResetCode.fromLink("/__/auth/action/extra", resetParameters))
    }

    private companion object {
        const val CODE = "oob-code-123"
        val resetParameters = mapOf("mode" to "resetPassword", "oobCode" to CODE, "apiKey" to "key", "lang" to "pl")
    }
}