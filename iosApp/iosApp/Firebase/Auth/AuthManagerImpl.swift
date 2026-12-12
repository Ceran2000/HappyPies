import FirebaseAuth
import Shared

final class AuthManagerImpl: AuthManager {

    private let auth: Auth

    init(auth: Auth) {
        self.auth = auth
    }

    var authUser: AuthUser? {
        auth.currentUser.flatMap(toAuthUser)
    }

    func signIn(email: String, password: String) async throws {
        _ = try await auth.signIn(withEmail: email, password: password)
    }

    func signOut() async throws {
        try auth.signOut()
    }

    func sendPasswordResetEmail(email: String) async throws {
        try await auth.sendPasswordReset(withEmail: email, actionCodeSettings: passwordResetLinkSettings())
    }

    func verifyPasswordResetCode(code: String) async throws -> String {
        try await auth.verifyPasswordResetCode(code)
    }

    func confirmPasswordReset(code: String, newPassword: String) async throws {
        try await auth.confirmPasswordReset(withCode: code, newPassword: newPassword)
    }

    private func passwordResetLinkSettings() -> ActionCodeSettings {
        let settings = ActionCodeSettings()
        settings.url = URL(string: IosAppConfig.shared.PASSWORD_RESET_CONTINUE_URL)
        settings.handleCodeInApp = true
        settings.setAndroidPackageName(IosAppConfig.shared.ANDROID_PACKAGE_NAME, installIfNotAvailable: false, minimumVersion: nil)
        return settings
    }

    func addAuthStateListener(listener: AuthStateListener) -> ListenerHandle {
        let handle = auth.addStateDidChangeListener { _, _ in
            listener.onAuthStateChanged()
        }
        return AuthListenerHandle(auth: auth, handle: handle)
    }
}

private final class AuthListenerHandle: ListenerHandle {

    private let auth: Auth
    private let handle: AuthStateDidChangeListenerHandle

    init(auth: Auth, handle: AuthStateDidChangeListenerHandle) {
        self.auth = auth
        self.handle = handle
    }

    func remove() {
        auth.removeStateDidChangeListener(handle)
    }
}

private func toAuthUser(_ user: User) -> AuthUser? {
    guard let email = user.email else { return nil }
    return AuthUser(uid: user.uid, email: email)
}
