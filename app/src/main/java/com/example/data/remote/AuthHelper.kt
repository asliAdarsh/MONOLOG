package com.example.data.remote

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

private val EMAIL_PATTERN = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
private val HANDLE_KEY_PATTERN = Regex("^[a-z0-9._-]{2,32}$")

fun normalizeHandleKey(raw: String): String =
    raw.trim().removePrefix("@").lowercase().replace(Regex("[^a-z0-9._-]"), "").take(32)

fun isValidHandleKey(handleKey: String): Boolean =
    HANDLE_KEY_PATTERN.matches(handleKey)

fun requiresEmailVerification(providerIds: Collection<String>, isEmailVerified: Boolean): Boolean =
    providerIds.any { it == EmailAuthProvider.PROVIDER_ID } && !isEmailVerified

fun validatePasswordChange(currentPassword: String, newPassword: String, confirmPassword: String): String? {
    if (currentPassword.isBlank()) return "Enter your current password."
    if (newPassword.length < 6) return "New password must be at least 6 characters."
    if (newPassword == currentPassword) return "New password must be different from your current password."
    if (newPassword != confirmPassword) return "New passwords do not match."
    return null
}

/** Returns the normalized handle key that should be claimed, or null if unchanged. */
fun profileHandleUpdateKey(handleInput: String, currentHandle: String): String? {
    val nextKey = normalizeHandleKey(handleInput)
    if (nextKey.isBlank()) return null
    return nextKey.takeIf { it != normalizeHandleKey(currentHandle) }
}

object PendingUsernameStore {
    private val pendingByEmail = ConcurrentHashMap<String, String>()

    fun put(email: String, username: String) {
        val cleanEmail = email.trim().lowercase()
        val cleanUser = username.trim().take(50)
        if (cleanEmail.isNotBlank() && cleanUser.isNotBlank()) {
            pendingByEmail[cleanEmail] = cleanUser
        }
    }

    fun consume(email: String?): String? {
        val key = email?.trim()?.lowercase().orEmpty()
        if (key.isBlank()) return null
        return pendingByEmail.remove(key)
    }

    fun remove(email: String) {
        pendingByEmail.remove(email.trim().lowercase())
    }
}

fun formatHandleFromDisplayName(displayName: String): String {
    val slug = displayName
        .trim()
        .lowercase()
        .replace(Regex("[^a-z0-9._-]"), "")
        .take(24)
        .ifBlank { "monolog" }
    return "@$slug"
}

fun validateSignInInputs(email: String, password: String): String? {
    val cleanEmail = email.trim()
    if (cleanEmail.isBlank()) return "Enter your email address."
    if (!EMAIL_PATTERN.matches(cleanEmail)) return "Enter a valid email address."
    if (password.isBlank()) return "Enter your password."
    return null
}

fun validateSignInIdentifierInputs(identifier: String, password: String): String? {
    val clean = identifier.trim()
    if (clean.isBlank()) return "Enter your username or email address."
    if (clean.contains("@") && !clean.startsWith("@") && !EMAIL_PATTERN.matches(clean)) {
        return "Enter a valid email address."
    }
    if ((!clean.contains("@") || clean.startsWith("@")) && !isValidHandleKey(normalizeHandleKey(clean))) {
        return "Enter a valid username (2–32 letters, numbers, '.', '_', '-')."
    }
    if (password.isBlank()) return "Enter your password."
    return null
}

fun validateSignUpInputs(username: String, email: String, password: String): String? {
    val cleanUsername = username.trim().removePrefix("@")
    if (cleanUsername.length < 2) return "Username must be at least 2 characters."
    if (cleanUsername.length > 32) return "Username must be 32 characters or fewer."
    if (!isValidHandleKey(normalizeHandleKey(cleanUsername))) {
        return "Username can use letters, numbers, '.', '_', or '-'."
    }
    val cleanEmail = email.trim()
    if (cleanEmail.isBlank()) return "Enter your email address."
    if (!EMAIL_PATTERN.matches(cleanEmail)) return "Enter a valid email address."
    if (password.length < 6) return "Password must be at least 6 characters."
    return null
}

suspend fun resolveEmailForUsername(db: FirebaseFirestore, identifier: String): String? {
    val trimmed = identifier.trim()
    if (trimmed.contains("@") && !trimmed.startsWith("@")) return trimmed
    val handleKey = normalizeHandleKey(trimmed)
    if (!isValidHandleKey(handleKey)) return null
    val docRef = db.collection("usernames").document(handleKey)
    val doc = try {
        docRef.get(Source.SERVER).await()
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseFirestoreException) {
        if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
            docRef.get(Source.DEFAULT).await()
        } else {
            throw e
        }
    }
    return if (doc.exists()) doc.getString("email")?.trim()?.takeIf { it.isNotBlank() } else null
}

private fun mapFirebaseAuthError(error: Exception, fallback: String): String {
    if (error is FirebaseNetworkException) {
        return "Network error. Check your internet connection and try again."
    }
    if (error is FirebaseAuthUserCollisionException) {
        return "An account with this email already exists."
    }
    if (error is FirebaseAuthWeakPasswordException) {
        return "Password is too weak. Use at least 6 characters."
    }
    if (error is FirebaseAuthInvalidCredentialsException) {
        return "Invalid username/email or password."
    }
    if (error is FirebaseFirestoreException) {
        Log.w("Auth", "Firestore lookup error (${error.code}): ${error.message}")
        return when (error.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Username lookup is currently blocked. Please sign in with your email address."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Network error. Check your internet connection and try again."
            else -> error.localizedMessage ?: fallback
        }
    }
    if (error is FirebaseAuthException) {
        return when (error.errorCode) {
            "ERROR_INVALID_EMAIL" -> "Enter a valid email address."
            "ERROR_USER_NOT_FOUND", "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" ->
                "Invalid username/email or password."
            "ERROR_USER_DISABLED" -> "This account has been disabled."
            "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Please wait a moment and try again."
            "ERROR_OPERATION_NOT_ALLOWED" ->
                "Email/Password sign-in is not enabled in Firebase Authentication."
            else -> error.localizedMessage ?: fallback
        }
    }
    return error.localizedMessage ?: fallback
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(token, null),
                ).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(token, null),
                ).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type received")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed")
        }
    }
}

fun signInWithEmailCredentials(
    email: String,
    password: String,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    db: FirebaseFirestore? = null,
) {
    val validationError = if (db != null) {
        validateSignInIdentifierInputs(email, password)
    } else {
        validateSignInInputs(email, password)
    }
    if (validationError != null) {
        onAuthError(validationError)
        return
    }
    val rawIdentifier = email.trim()
    scope.launch {
        try {
            val resolvedEmail = if (db != null && (!rawIdentifier.contains("@") || rawIdentifier.startsWith("@"))) {
                val found = resolveEmailForUsername(db, rawIdentifier)
                if (found.isNullOrBlank()) {
                    onAuthError("No account found for @${normalizeHandleKey(rawIdentifier)}. Try your email instead.")
                    return@launch
                }
                found
            } else {
                rawIdentifier
            }
            val credential = EmailAuthProvider.getCredential(resolvedEmail, password)
            Firebase.auth.signInWithCredential(credential).await()
            onAuthSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("Auth", "Email/username sign-in failed: ${e.javaClass.simpleName}")
            onAuthError(mapFirebaseAuthError(e, "Sign in failed. Please try again."))
        }
    }
}

fun signUpWithEmailCredentials(
    username: String,
    email: String,
    password: String,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    db: FirebaseFirestore? = null,
) {
    val validationError = validateSignUpInputs(username, email, password)
    if (validationError != null) {
        onAuthError(validationError)
        return
    }
    val cleanDisplay = username.trim().removePrefix("@").take(50)
    val handleKey = normalizeHandleKey(username)
    val cleanEmail = email.trim().lowercase()
    PendingUsernameStore.put(cleanEmail, cleanDisplay)
    scope.launch {
        try {
            if (db != null && isValidHandleKey(handleKey)) {
                val taken = runCatching {
                    db.collection("usernames").document(handleKey).get().await().exists()
                }.getOrDefault(false)
                if (taken) {
                    PendingUsernameStore.remove(cleanEmail)
                    onAuthError("Username @$handleKey is already taken. Choose another one.")
                    return@launch
                }
            }
            val result = Firebase.auth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val user = result.user
            if (user != null) {
                // AuthStateListener removes AuthScreen immediately on sign-up, cancelling `scope`.
                // Use NonCancellable so profile displayName & usernames/{handle} always finish writing.
                withContext(NonCancellable) {
                    runCatching {
                        val profileUpdates = userProfileChangeRequest {
                            displayName = cleanDisplay
                        }
                        user.updateProfile(profileUpdates).await()
                    }.onFailure { err ->
                        Log.w("Auth", "Failed to set display name on sign-up: ${err.message}")
                    }
                    runCatching {
                        user.sendEmailVerification().await()
                    }.onFailure { err ->
                        Log.w("Auth", "Failed to send verification email on sign-up: ${err.message}")
                    }
                    if (db != null && isValidHandleKey(handleKey)) {
                        runCatching {
                            db.collection("usernames").document(handleKey).set(
                                mapOf(
                                    "userId" to user.uid,
                                    "handle" to handleKey,
                                    "email" to cleanEmail,
                                    "updatedAt" to FieldValue.serverTimestamp(),
                                ),
                            ).await()
                        }.onFailure { err ->
                            Log.w("Auth", "Failed to register username @$handleKey on sign-up: ${err.message}")
                        }
                    }
                }
            }
            onAuthSuccess()
        } catch (e: CancellationException) {
            PendingUsernameStore.remove(cleanEmail)
            throw e
        } catch (e: Exception) {
            PendingUsernameStore.remove(cleanEmail)
            Log.w("Auth", "Email sign-up failed: ${e.javaClass.simpleName}")
            onAuthError(mapFirebaseAuthError(e, "Could not create account. Please try again."))
        }
    }
}

fun sendPasswordReset(
    email: String,
    onSuccess: (String) -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope,
    db: FirebaseFirestore? = null,
) {
    val raw = email.trim()
    if (raw.isBlank()) {
        onError("Enter your username or email first to receive a reset link.")
        return
    }
    scope.launch {
        try {
            val resolvedEmail = if (db != null && (!raw.contains("@") || raw.startsWith("@"))) {
                val found = resolveEmailForUsername(db, raw)
                if (found.isNullOrBlank()) {
                    onError("No account found for @${normalizeHandleKey(raw)}. Enter your account email.")
                    return@launch
                }
                found
            } else {
                raw
            }
            if (!EMAIL_PATTERN.matches(resolvedEmail)) {
                onError("Enter your account email first to receive a reset link.")
                return@launch
            }
            Firebase.auth.sendPasswordResetEmail(resolvedEmail).await()
            onSuccess("Password reset email sent to $resolvedEmail.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("Auth", "Password reset failed: ${e.javaClass.simpleName}")
            onError(mapFirebaseAuthError(e, "Could not send password reset email."))
        }
    }
}

fun sendVerificationEmailToCurrentUser(
    onSuccess: (String) -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope,
) {
    val user = Firebase.auth.currentUser
    if (user == null) {
        onError("Sign in again to verify your email address.")
        return
    }
    if (user.isEmailVerified) {
        onSuccess("Your email is already verified.")
        return
    }
    scope.launch {
        try {
            user.sendEmailVerification().await()
            onSuccess("Verification email sent to ${user.email.orEmpty().ifBlank { "your email" }}.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("Auth", "Verification email failed: ${e.javaClass.simpleName}")
            onError(mapFirebaseAuthError(e, "Could not send verification email."))
        }
    }
}

fun reloadCurrentUserEmailVerification(
    onResult: (verified: Boolean, errorMessage: String?) -> Unit,
    scope: CoroutineScope,
) {
    val user = Firebase.auth.currentUser
    if (user == null) {
        onResult(false, "Sign in again to verify your email address.")
        return
    }
    scope.launch {
        try {
            user.reload().await()
            val refreshed = Firebase.auth.currentUser ?: user
            onResult(refreshed.isEmailVerified, null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("Auth", "Verification refresh failed: ${e.javaClass.simpleName}")
            onResult(false, mapFirebaseAuthError(e, "Could not refresh verification status."))
        }
    }
}

fun changeAccountPassword(
    currentPassword: String,
    newPassword: String,
    confirmPassword: String,
    onSuccess: (String) -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope,
) {
    val validationError = validatePasswordChange(currentPassword, newPassword, confirmPassword)
    if (validationError != null) {
        onError(validationError)
        return
    }
    val user = Firebase.auth.currentUser
    val email = user?.email
    val hasPasswordProvider = user?.providerData?.any { it.providerId == EmailAuthProvider.PROVIDER_ID } == true
    if (user == null || email.isNullOrBlank() || !hasPasswordProvider) {
        onError("Password change is only available for email/password accounts.")
        return
    }
    scope.launch {
        try {
            val credential = EmailAuthProvider.getCredential(email, currentPassword)
            user.reauthenticate(credential).await()
            user.updatePassword(newPassword).await()
            onSuccess("Password updated successfully.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            onError("Current password is incorrect.")
        } catch (e: Exception) {
            Log.w("Auth", "Password change failed: ${e.javaClass.simpleName}")
            onError(mapFirebaseAuthError(e, "Could not update password. Sign in again and retry."))
        }
    }
}

fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
