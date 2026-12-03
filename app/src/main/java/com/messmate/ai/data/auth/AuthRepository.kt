package com.messmate.ai.data.auth

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.messmate.ai.R
import com.messmate.ai.data.local.dao.UserDao
import com.messmate.ai.data.local.entity.toDomain
import com.messmate.ai.data.local.entity.toEntity
import com.messmate.ai.data.remote.FirestoreCollections
import com.messmate.ai.data.remote.FirestoreDataSource
import com.messmate.ai.domain.model.UserProfile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

sealed interface AuthResultState {
    data class Success(val profile: UserProfile) : AuthResultState
    data class Error(val message: String) : AuthResultState
}

@Singleton
class AuthRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val firebaseAuth: FirebaseAuth,
    private val userDao: UserDao,
    private val firestoreDataSource: FirestoreDataSource
) {
    val currentFirebaseUser: FirebaseUser? get() = firebaseAuth.currentUser

    fun observeAuthUid(): Flow<String?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser?.uid)
        }
        firebaseAuth.addAuthStateListener(listener)
        awaitClose { firebaseAuth.removeAuthStateListener(listener) }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        userDao.observeUser(uid).map { it?.toDomain() }

    suspend fun registerWithEmail(email: String, password: String): AuthResultState =
        withContext(Dispatchers.IO) {
            runCatching {
                val res = firebaseAuth.createUserWithEmailAndPassword(email.trim(), password).await()
                val user = res.user ?: error("Registration failed.")
                syncOrCreateProfile(user)
            }.fold(
                onSuccess = { AuthResultState.Success(it) },
                onFailure = { AuthResultState.Error(it.localizedMessage ?: "Registration failed.") }
            )
        }

    suspend fun loginWithEmail(email: String, password: String): AuthResultState =
        withContext(Dispatchers.IO) {
            runCatching {
                val res = firebaseAuth.signInWithEmailAndPassword(email.trim(), password).await()
                val user = res.user ?: error("Login failed.")
                syncOrCreateProfile(user)
            }.fold(
                onSuccess = { AuthResultState.Success(it) },
                onFailure = { AuthResultState.Error(it.localizedMessage ?: "Login failed.") }
            )
        }

    suspend fun signInWithGoogle(activityContext: Context): AuthResultState =
        withContext(Dispatchers.IO) {
            runCatching {
                val webClientId = resolveWebClientId()
                require(webClientId.isNotBlank()) {
                    "Google Sign-In requires google-services.json or google_web_client_id in strings.xml."
                }
                val idToken = fetchGoogleIdToken(activityContext, webClientId)
                val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)

                val current = firebaseAuth.currentUser
                val signedInUser = if (current != null && current.providerData.none { it.providerId == GoogleAuthProvider.PROVIDER_ID }) {
                    current.linkWithCredential(firebaseCredential).await().user ?: current
                } else {
                    firebaseAuth.signInWithCredential(firebaseCredential).await().user
                        ?: error("Google Sign-In returned null user.")
                }
                syncOrCreateProfile(signedInUser)
            }.fold(
                onSuccess = { AuthResultState.Success(it) },
                onFailure = { err ->
                    val msg = when (err) {
                        is FirebaseAuthUserCollisionException ->
                            "An account with this email already exists. Sign in with your existing method and link accounts in Settings."
                        is NoCredentialException ->
                            "No Google account available on this device, or SHA-1 fingerprint does not match Firebase Console."
                        else -> err.localizedMessage ?: "Google Sign-In failed."
                    }
                    AuthResultState.Error(msg)
                }
            )
        }

    suspend fun linkEmailPassword(email: String, password: String): Result<UserProfile> =
        withContext(Dispatchers.IO) {
            runCatching {
                val user = firebaseAuth.currentUser ?: error("Not signed in.")
                val credential = EmailAuthProvider.getCredential(email.trim(), password)
                user.linkWithCredential(credential).await()
                syncOrCreateProfile(user)
            }
        }

    suspend fun linkGoogleAccount(activityContext: Context): Result<UserProfile> =
        withContext(Dispatchers.IO) {
            runCatching {
                val user = firebaseAuth.currentUser ?: error("Not signed in.")
                val webClientId = resolveWebClientId()
                require(webClientId.isNotBlank()) {
                    "Google Web Client ID is not configured."
                }
                val idToken = fetchGoogleIdToken(activityContext, webClientId)
                val credential = GoogleAuthProvider.getCredential(idToken, null)
                user.linkWithCredential(credential).await()
                syncOrCreateProfile(user)
            }
        }

    /**
     * Tries One-Tap GetGoogleIdOption first, then falls back to GetSignInWithGoogleOption
     * whenever Credential Manager throws NoCredentialException ("No credentials available").
     */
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
        } catch (e: GetCredentialException) {
            val signInButtonOption = GetSignInWithGoogleOption.Builder(webClientId).build()
            val fallbackRequest = GetCredentialRequest.Builder()
                .addCredentialOption(signInButtonOption)
                .build()
            credentialManager.getCredential(activityContext, fallbackRequest)
        }
        return GoogleIdTokenCredential.createFrom(response.credential.data).idToken
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                firebaseAuth.sendPasswordResetEmail(email.trim()).await()
                Unit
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

            val existing = userDao.getUser(uid)?.toDomain()
            val providers = firebaseAuth.currentUser?.providerData
                ?.map { it.providerId }
                ?.filter { it != "firebase" }
                ?.distinct()
                ?: existing?.linkedProviders.orEmpty()

            val updated = UserProfile(
                uid = uid,
                fullName = fullName.trim(),
                email = email.trim(),
                phoneNumber = phoneNumber.trim(),
                photoUrl = photoUrl?.takeIf { it.isNotBlank() },
                activeMessId = existing?.activeMessId,
                linkedProviders = providers,
                profileCompleted = true,
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            userDao.upsertUser(updated.toEntity())
            runCatching {
                firestoreDataSource.upsertWithVersionCheck(
                    collection = FirestoreCollections.USERS,
                    documentId = uid,
                    data = mapOf(
                        "uid" to updated.uid,
                        "fullName" to updated.fullName,
                        "email" to updated.email,
                        "phoneNumber" to updated.phoneNumber,
                        "photoUrl" to updated.photoUrl,
                        "activeMessId" to updated.activeMessId,
                        "linkedProviders" to updated.linkedProviders,
                        "profileCompleted" to updated.profileCompleted,
                        "createdAt" to updated.createdAt,
                        "updatedAt" to updated.updatedAt,
                        "version" to 1L
                    ),
                    expectedVersion = 0L
                )
            }
            updated
        }
    }

    suspend fun updateActiveMess(uid: String, messId: String?) = withContext(Dispatchers.IO) {
        val current = userDao.getUser(uid)?.toDomain() ?: return@withContext
        val updated = current.copy(activeMessId = messId, updatedAt = System.currentTimeMillis())
        userDao.upsertUser(updated.toEntity())
        runCatching {
            firestoreDataSource.upsertWithVersionCheck(
                collection = FirestoreCollections.USERS,
                documentId = uid,
                data = mapOf("activeMessId" to messId, "updatedAt" to updated.updatedAt),
                expectedVersion = 0L
            )
        }
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        firebaseAuth.signOut()
        runCatching {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
    }

    private suspend fun syncOrCreateProfile(user: FirebaseUser): UserProfile {
        val local = userDao.getUser(user.uid)?.toDomain()
        val remoteMap = runCatching {
            firestoreDataSource.getDocument(FirestoreCollections.USERS, user.uid)
        }.getOrNull()

        val providers = user.providerData
            .map { it.providerId }
            .filter { it != "firebase" }
            .distinct()

        val profile = if (remoteMap != null) {
            UserProfile(
                uid = user.uid,
                fullName = (remoteMap["fullName"] as? String).orEmpty().ifBlank { user.displayName.orEmpty() },
                email = (remoteMap["email"] as? String).orEmpty().ifBlank { user.email.orEmpty() },
                phoneNumber = (remoteMap["phoneNumber"] as? String).orEmpty(),
                photoUrl = (remoteMap["photoUrl"] as? String) ?: user.photoUrl?.toString(),
                activeMessId = remoteMap["activeMessId"] as? String,
                linkedProviders = providers,
                profileCompleted = remoteMap["profileCompleted"] as? Boolean ?: false,
                createdAt = (remoteMap["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                updatedAt = (remoteMap["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
            )
        } else {
            UserProfile(
                uid = user.uid,
                fullName = local?.fullName ?: user.displayName.orEmpty(),
                email = local?.email ?: user.email.orEmpty(),
                phoneNumber = local?.phoneNumber ?: user.phoneNumber.orEmpty(),
                photoUrl = local?.photoUrl ?: user.photoUrl?.toString(),
                activeMessId = local?.activeMessId,
                linkedProviders = providers,
                profileCompleted = local?.profileCompleted ?: false,
                createdAt = local?.createdAt ?: System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
        }
        userDao.upsertUser(profile.toEntity())
        return profile
    }

    private fun resolveWebClientId(): String {
        val defaultResId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (defaultResId != 0) {
            val valStr = context.getString(defaultResId)
            if (valStr.isNotBlank()) return valStr
        }
        return context.getString(R.string.google_web_client_id)
    }
}
