package com.messmate.ai.data.auth

import android.content.Context
import android.net.Uri
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.messmate.ai.R
import com.messmate.ai.data.local.dao.UserDao
import com.messmate.ai.data.local.entity.toDomain
import com.messmate.ai.data.local.entity.toEntity
import com.messmate.ai.data.remote.SupabaseDataSource
import com.messmate.ai.data.remote.SupabaseTables
import com.messmate.ai.domain.model.UserProfile
import com.messmate.ai.util.OfflineNoticeBus
import com.messmate.ai.util.NetworkUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

sealed interface AuthSessionState {
    data object Initializing : AuthSessionState
    data class Authenticated(val uid: String) : AuthSessionState
    data class Unauthenticated(val isExplicitSignOut: Boolean = false) : AuthSessionState
}

sealed interface AuthResultState {
    data class Success(val profile: UserProfile) : AuthResultState
    data class Error(val message: String) : AuthResultState
    data object Cancelled : AuthResultState
}

@Singleton
class AuthRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val supabase: SupabaseClient,
    private val userDao: UserDao,
    private val supabaseDataSource: SupabaseDataSource
) {
    private val authPrefs by lazy {
        context.getSharedPreferences("messmate_auth_cache", Context.MODE_PRIVATE)
    }

    private fun getCachedUid(): String? =
        authPrefs.getString("last_authenticated_uid", null)?.takeIf { it.isNotBlank() }

    private fun setCachedUid(uid: String?) {
        authPrefs.edit().apply {
            if (uid.isNullOrBlank()) remove("last_authenticated_uid")
            else putString("last_authenticated_uid", uid)
        }.apply()
    }

    fun observeAuthSessionState(): Flow<AuthSessionState> = supabase.auth.sessionStatus.map { status ->
        val cachedUid = getCachedUid()
        when (status) {
            is SessionStatus.Initializing -> {
                if (!cachedUid.isNullOrBlank() && !NetworkUtils.isOnline(context)) {
                    AuthSessionState.Authenticated(cachedUid)
                } else {
                    AuthSessionState.Initializing
                }
            }
            is SessionStatus.Authenticated -> {
                val id = status.session.user?.id?.takeIf { it.isNotBlank() } ?: cachedUid
                if (!id.isNullOrBlank()) {
                    setCachedUid(id)
                    AuthSessionState.Authenticated(id)
                } else {
                    AuthSessionState.Unauthenticated(isExplicitSignOut = false)
                }
            }
            is SessionStatus.RefreshFailure -> {
                val id = supabase.auth.currentUserOrNull()?.id?.takeIf { it.isNotBlank() } ?: cachedUid
                if (!id.isNullOrBlank()) {
                    AuthSessionState.Authenticated(id)
                } else {
                    AuthSessionState.Unauthenticated(isExplicitSignOut = false)
                }
            }
            is SessionStatus.NotAuthenticated -> {
                val id = supabase.auth.currentUserOrNull()?.id?.takeIf { it.isNotBlank() } ?: cachedUid
                if (status.isSignOut) {
                    setCachedUid(null)
                    AuthSessionState.Unauthenticated(isExplicitSignOut = true)
                } else if (!id.isNullOrBlank()) {
                    // Never flash/logout while offline or during transient token refresh
                    AuthSessionState.Authenticated(id)
                } else {
                    AuthSessionState.Unauthenticated(isExplicitSignOut = false)
                }
            }
        }
    }

    fun observeAuthUid(): Flow<String?> = observeAuthSessionState().map { state ->
        (state as? AuthSessionState.Authenticated)?.uid
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        userDao.observeUser(uid).map { it?.toDomain() }

    suspend fun registerWithEmail(email: String, password: String): AuthResultState =
        withContext(Dispatchers.IO) {
            if (!NetworkUtils.isOnline(context)) {
                return@withContext AuthResultState.Error(NetworkUtils.offlineLoginMessage(OfflineNoticeBus.isBangla))
            }
            runCatching {
                supabase.auth.signUpWith(Email) {
                    this.email = email.trim()
                    this.password = password
                }
                val user = supabase.auth.currentUserOrNull()
                    ?: error("Account created. Check your email or disable Confirm Email in Supabase Auth.")
                syncOrCreateProfile(user.id, user.email.orEmpty())
            }.fold(
                onSuccess = { AuthResultState.Success(it) },
                onFailure = { AuthResultState.Error(if (NetworkUtils.isNetworkException(it)) NetworkUtils.offlineLoginMessage(OfflineNoticeBus.isBangla) else (it.localizedMessage ?: "Registration failed.")) }
            )
        }

    suspend fun loginWithEmail(email: String, password: String): AuthResultState =
        withContext(Dispatchers.IO) {
            if (!NetworkUtils.isOnline(context)) {
                return@withContext AuthResultState.Error(NetworkUtils.offlineLoginMessage(OfflineNoticeBus.isBangla))
            }
            runCatching {
                supabase.auth.signInWith(Email) {
                    this.email = email.trim()
                    this.password = password
                }
                val user = supabase.auth.currentUserOrNull() ?: error("Login failed.")
                syncOrCreateProfile(user.id, user.email.orEmpty())
            }.fold(
                onSuccess = { AuthResultState.Success(it) },
                onFailure = { AuthResultState.Error(if (NetworkUtils.isNetworkException(it)) NetworkUtils.offlineLoginMessage(OfflineNoticeBus.isBangla) else (it.localizedMessage ?: "Login failed.")) }
            )
        }

    suspend fun signInWithGoogle(activityContext: Context): AuthResultState =
        withContext(Dispatchers.IO) {
            if (!NetworkUtils.isOnline(context)) {
                return@withContext AuthResultState.Error(NetworkUtils.offlineLoginMessage(OfflineNoticeBus.isBangla))
            }
            runCatching {
                val webClientId = resolveWebClientId()
                require(webClientId.isNotBlank()) {
                    "Set google_web_client_id in strings.xml to use native Google Sign-In."
                }
                val idToken = fetchGoogleIdToken(activityContext, webClientId)
                supabase.auth.signInWith(IDToken) {
                    provider = Google
                    this.idToken = idToken
                }
                val user = supabase.auth.currentUserOrNull() ?: error("Google Sign-In failed.")
                syncOrCreateProfile(user.id, user.email.orEmpty())
            }.fold(
                onSuccess = { AuthResultState.Success(it) },
                onFailure = { err ->
                    if (err.isUserCancellation()) {
                        AuthResultState.Cancelled
                    } else {
                        val msg = when {
                            NetworkUtils.isNetworkException(err) -> NetworkUtils.offlineLoginMessage(OfflineNoticeBus.isBangla)
                            err is NoCredentialException -> "No Google account available on this device, or SHA-1 does not match Google Cloud Console."
                            else -> err.localizedMessage ?: "Google Sign-In failed."
                        }
                        AuthResultState.Error(msg)
                    }
                }
            )
        }

    /**
     * Adds or updates a password on the currently signed-in Supabase user (same UID),
     * enabling Email+Password login for Google-created accounts.
     */
    suspend fun setOrLinkPassword(newPassword: String): Result<UserProfile> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(newPassword.length >= 6) { "Password must be at least 6 characters." }
                supabase.auth.updateUser { password = newPassword }
                val user = supabase.auth.currentUserOrNull() ?: error("Not signed in.")
                syncOrCreateProfile(user.id, user.email.orEmpty())
            }
        }

    suspend fun linkGoogleAccount(activityContext: Context): Result<UserProfile> =
        withContext(Dispatchers.IO) {
            runCatching {
                val webClientId = resolveWebClientId()
                require(webClientId.isNotBlank()) { "Google Web Client ID is not configured." }
                val idToken = fetchGoogleIdToken(activityContext, webClientId)
                supabase.auth.signInWith(IDToken) {
                    provider = Google
                    this.idToken = idToken
                }
                val user = supabase.auth.currentUserOrNull() ?: error("Linking failed.")
                syncOrCreateProfile(user.id, user.email.orEmpty())
            }
        }

    suspend fun sendPasswordReset(email: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!NetworkUtils.isOnline(context)) {
                return@withContext Result.failure(IllegalStateException(NetworkUtils.offlineLoginMessage(OfflineNoticeBus.isBangla)))
            }
            runCatching {
                supabase.auth.resetPasswordForEmail(email.trim())
            }
        }

    suspend fun completeUserProfile(
        uid: String,
        fullName: String,
        email: String,
        phoneNumber: String,
        photoUrl: String?
    ): Result<UserProfile> = withContext(Dispatchers.IO) {
        runCatching {
            require(fullName.isNotBlank()) { "Full Name is required." }
            require(email.isNotBlank()) { "Email is required." }
            require(phoneNumber.isNotBlank()) { "Phone Number is required." }

            val uploadedPhotoUrl = uploadAvatarIfLocalFile(uid, photoUrl) ?: photoUrl
            val existing = userDao.getUser(uid)?.toDomain()

            val payload = buildJsonObject {
                put("uid", uid)
                put("full_name", fullName.trim())
                put("email", email.trim())
                put("phone_number", phoneNumber.trim())
                if (uploadedPhotoUrl != null) put("photo_url", uploadedPhotoUrl)
                if (existing?.activeMessId != null) put("active_mess_id", existing.activeMessId)
                put("profile_completed", true)
            }
            supabase.postgrest[SupabaseTables.USERS].upsert(payload)

            val updated = UserProfile(
                uid = uid,
                fullName = fullName.trim(),
                email = email.trim(),
                phoneNumber = phoneNumber.trim(),
                photoUrl = uploadedPhotoUrl,
                activeMessId = existing?.activeMessId,
                linkedProviders = currentLinkedProviders().ifEmpty { existing?.linkedProviders.orEmpty() },
                profileCompleted = true,
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            userDao.upsertUser(updated.toEntity())
            updated
        }
    }

    suspend fun updateActiveMess(uid: String, messId: String?) = withContext(Dispatchers.IO) {
        val current = userDao.getUser(uid)?.toDomain() ?: return@withContext
        val updated = current.copy(activeMessId = messId, updatedAt = System.currentTimeMillis())
        userDao.upsertUser(updated.toEntity())
        runCatching {
            supabase.postgrest[SupabaseTables.USERS].update(
                buildJsonObject {
                    if (messId != null) put("active_mess_id", messId) else put("active_mess_id", null as String?)
                }
            ) { filter { eq("uid", uid) } }
        }
        Unit
    }

    suspend fun signOut(): Boolean = withContext(Dispatchers.IO) {
        if (!NetworkUtils.isOnline(context)) {
            OfflineNoticeBus.notifyOffline()
            return@withContext false
        }
        setCachedUid(null)
        runCatching { supabase.auth.signOut() }
        runCatching {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
        true
    }

    private suspend fun uploadAvatarIfLocalFile(uid: String, photoUrl: String?): String? {
        if (photoUrl.isNullOrBlank() || !photoUrl.startsWith("file://")) return photoUrl
        return runCatching {
            val file = File(Uri.parse(photoUrl).path ?: return null)
            if (!file.exists()) return null
            val bytes = file.readBytes()
            val path = "$uid/avatar.jpg"
            val bucket = supabase.storage.from("avatars")
            bucket.upload(path, bytes) { upsert = true }
            bucket.publicUrl(path) + "?t=${System.currentTimeMillis()}"
        }.getOrDefault(photoUrl)
    }

    private suspend fun syncOrCreateProfile(uid: String, fallbackEmail: String): UserProfile {
        val local = userDao.getUser(uid)?.toDomain()
        val remote = runCatching {
            supabaseDataSource.getByColumn(SupabaseTables.USERS, "uid", uid).firstOrNull()
        }.getOrNull()

        val providers = currentLinkedProviders().ifEmpty { local?.linkedProviders.orEmpty() }
        val profile = if (remote != null) {
            UserProfile(
                uid = uid,
                fullName = remote["full_name"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                email = remote["email"]?.jsonPrimitive?.contentOrNull.orEmpty().ifBlank { fallbackEmail },
                phoneNumber = remote["phone_number"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                photoUrl = remote["photo_url"]?.jsonPrimitive?.contentOrNull,
                activeMessId = remote["active_mess_id"]?.jsonPrimitive?.contentOrNull,
                linkedProviders = providers,
                profileCompleted = remote["profile_completed"]?.jsonPrimitive?.booleanOrNull ?: false
            )
        } else {
            UserProfile(
                uid = uid,
                fullName = local?.fullName.orEmpty(),
                email = local?.email?.ifBlank { fallbackEmail } ?: fallbackEmail,
                phoneNumber = local?.phoneNumber.orEmpty(),
                photoUrl = local?.photoUrl,
                activeMessId = local?.activeMessId,
                linkedProviders = providers,
                profileCompleted = local?.profileCompleted ?: false
            )
        }
        userDao.upsertUser(profile.toEntity())
        return profile
    }

    suspend fun refreshLinkedProviders(uid: String) = withContext(Dispatchers.IO) {
        runCatching {
            supabase.auth.retrieveUserForCurrentSession(updateSession = true)
        }
        val providers = currentLinkedProviders()
        if (providers.isNotEmpty()) {
            val local = userDao.getUser(uid)?.toDomain() ?: return@withContext
            if (local.linkedProviders != providers) {
                userDao.upsertUser(local.copy(linkedProviders = providers).toEntity())
            }
        }
    }

    private fun currentLinkedProviders(): List<String> {
        val user = supabase.auth.currentUserOrNull() ?: return emptyList()
        return user.identities
            ?.mapNotNull { it.provider?.trim()?.lowercase()?.takeIf { p -> p.isNotBlank() } }
            ?.distinct()
            .orEmpty()
    }

    private suspend fun fetchGoogleIdToken(activityContext: Context, webClientId: String): String {
        val credentialManager = CredentialManager.create(activityContext)
        val oneTapOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setAutoSelectEnabled(false)
            .setServerClientId(webClientId)
            .build()
        val oneTapRequest = GetCredentialRequest.Builder()
            .addCredentialOption(oneTapOption)
            .build()

        val response = try {
            credentialManager.getCredential(activityContext, oneTapRequest)
        } catch (e: GetCredentialCancellationException) {
            throw e
        } catch (e: GetCredentialException) {
            if (e.isUserCancellation()) throw e
            val signInButtonOption = GetSignInWithGoogleOption.Builder(webClientId).build()
            val fallbackRequest = GetCredentialRequest.Builder()
                .addCredentialOption(signInButtonOption)
                .build()
            credentialManager.getCredential(activityContext, fallbackRequest)
        }
        return GoogleIdTokenCredential.createFrom(response.credential.data).idToken
    }

    private fun Throwable.isUserCancellation(): Boolean {
        if (this is GetCredentialCancellationException) return true
        val msg = (localizedMessage ?: message).orEmpty()
        return msg.contains("cancelled", ignoreCase = true) ||
            msg.contains("canceled", ignoreCase = true) ||
            msg.contains("[16]")
    }

    private fun resolveWebClientId(): String = context.getString(R.string.google_web_client_id)
}
