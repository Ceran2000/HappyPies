package pl.ceranka.happypies.firebase.auth

import com.google.firebase.auth.ActionCodeSettings
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.tasks.await
import pl.ceranka.happypies.BuildConfig
import pl.ceranka.happypies.core.ListenerHandle

class AuthManagerImpl(private val auth: FirebaseAuth) : AuthManager {

    override val authUser: AuthUser?
        get() = auth.currentUser?.toAuthUser()

    override suspend fun signIn(email: String, password: String) {
        auth.signInWithEmailAndPassword(email, password).await()
    }

    override suspend fun signOut() {
        auth.signOut()
    }

    override suspend fun sendPasswordResetEmail(email: String) {
        auth.sendPasswordResetEmail(email, passwordResetLinkSettings()).await()
    }

    override suspend fun verifyPasswordResetCode(code: String): String =
        auth.verifyPasswordResetCode(code).await()

    override suspend fun confirmPasswordReset(code: String, newPassword: String) {
        auth.confirmPasswordReset(code, newPassword).await()
    }

    // The link opens the Android app when installed; elsewhere Firebase's page handles it.
    private fun passwordResetLinkSettings(): ActionCodeSettings = ActionCodeSettings.newBuilder()
        .setUrl(BuildConfig.PASSWORD_RESET_CONTINUE_URL)
        .setHandleCodeInApp(true)
        .setAndroidPackageName(BuildConfig.APPLICATION_ID, false, null)
        .build()

    override fun addAuthStateListener(listener: AuthStateListener): ListenerHandle {
        val authStateListener = FirebaseAuth.AuthStateListener { listener.onAuthStateChanged() }
        auth.addAuthStateListener(authStateListener)
        return ListenerHandle { auth.removeAuthStateListener(authStateListener) }
    }
}

private fun FirebaseUser.toAuthUser() = email?.let { AuthUser(uid, it) }