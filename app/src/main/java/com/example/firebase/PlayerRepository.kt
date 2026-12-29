package com.example.firebase

import android.content.Context
import com.example.R
import com.example.data.GameProgress
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class PlayerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para sincronizar.")
    }

    /** Creates or partially updates /players/{uid} without mutating createdAt or userId. */
    suspend fun syncPlayerProfile(
        progress: GameProgress,
        accountPrefs: AccountPrefs
    ): Result<Unit> {
        var docPath = "players/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val user = auth.currentUser ?: error("Usuario no autenticado.")
            val docRef = db.collection("players").document(uid)
            docPath = docRef.path

            val safeName = accountPrefs.displayName
                .ifBlank { user.displayName.orEmpty() }
                .ifBlank { user.email?.substringBefore("@").orEmpty() }
                .ifBlank { "Jugador" }
                .trim()
                .take(60)
            val safeEmail = user.email.orEmpty().take(120)
            val safeProvider = AuthProviderOption.fromKey(accountPrefs.authProvider).key
            val safeChannel = NotificationChannelOption.fromKey(accountPrefs.notificationChannel).key
            val safeContact = accountPrefs.linkedContact.trim().take(120)
            val safeFreq = if (accountPrefs.reminderFrequencyHours in listOf(24, 48, 72)) {
                accountPrefs.reminderFrequencyHours
            } else {
                24
            }

            val snapshot = docRef.get().awaitTask()
            val sharedFields = mutableMapOf<String, Any>(
                "displayName" to safeName,
                "authEmail" to safeEmail,
                "authProvider" to safeProvider,
                "linkedContact" to safeContact,
                "currentLevel" to progress.currentLevel.coerceIn(1, 10000).toLong(),
                "highestUnlockedLevel" to progress.highestUnlockedLevel.coerceIn(1, 10000).toLong(),
                "points" to progress.points.coerceIn(0, 10000000).toLong(),
                "streakDays" to progress.streakDays.coerceIn(0, 10000).toLong(),
                "solvedCount" to progress.solvedLevels.size.coerceIn(0, 10000).toLong(),
                "totalPlaySeconds" to accountPrefs.totalPlaySeconds.coerceIn(0L, 100000000L),
                "notificationsEnabled" to accountPrefs.notificationsEnabled,
                "notificationChannel" to safeChannel,
                "reminderFrequencyHours" to safeFreq.toLong(),
                "lastActiveAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (snapshot.exists()) {
                docRef.update(sharedFields).awaitTask()
            } else {
                sharedFields["userId"] = uid
                sharedFields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(sharedFields).awaitTask()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /** Backs up full game progress to /players/{uid}/gameState/progress. */
    suspend fun syncGameState(progress: GameProgress): Result<Unit> {
        var docPath = "players/${auth.currentUser?.uid ?: "unauthenticated"}/gameState/progress"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("players").document(uid)
                .collection("gameState").document("progress")
            docPath = docRef.path

            val snapshot = docRef.get().awaitTask()
            val payload = mutableMapOf<String, Any>(
                "highestUnlockedLevel" to progress.highestUnlockedLevel.coerceIn(1, 10000).toLong(),
                "currentLevel" to progress.currentLevel.coerceIn(1, 10000).toLong(),
                "points" to progress.points.coerceIn(0, 10000000).toLong(),
                "streakDays" to progress.streakDays.coerceIn(0, 10000).toLong(),
                "lastActiveDate" to progress.lastActiveDate.take(20),
                "lastStreakClaimDate" to progress.lastStreakClaimDate.take(20),
                "totalFirstTryWins" to progress.totalFirstTryWins.coerceIn(0, 100000).toLong(),
                "totalNoHintWins" to progress.totalNoHintWins.coerceIn(0, 100000).toLong(),
                "totalBossWins" to progress.totalBossWins.coerceIn(0, 100000).toLong(),
                "maxPointsReached" to progress.maxPointsReached.coerceIn(0, 10000000).toLong(),
                "batchCount" to progress.batchCount.coerceIn(0, 100).toLong(),
                "solvedLevels" to progress.solvedLevels.sorted().take(2500).map { it.toLong() },
                "skippedLevels" to progress.skippedLevels.sorted().take(2500).map { it.toLong() },
                "claimedChests" to progress.claimedChests.sorted().take(200).map { it.toLong() },
                "unlockedAchievements" to progress.unlockedAchievements.sorted().take(100),
                "softHintsUnlocked" to progress.softHintsUnlocked.sorted().take(2500).map { it.toLong() },
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (snapshot.exists()) {
                docRef.update(payload).awaitTask()
            } else {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).awaitTask()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchPlayerProfile(userId: String): Result<PlayerProfile?> {
        val path = "players/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "No puedes leer el perfil de otra cuenta." }
            val snap = db.collection("players").document(userId).get().awaitTask()
            val profile = if (snap.exists()) {
                snap.toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun fetchGameState(userId: String): Result<PlayerGameState?> {
        val path = "players/$userId/gameState/progress"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "No puedes leer el avance de otra cuenta." }
            val snap = db.collection("players").document(userId)
                .collection("gameState").document("progress")
                .get().awaitTask()
            val state = if (snap.exists()) {
                snap.toObject(PlayerGameState::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }
            Result.success(state)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    /** Checks if the signed-in user also has an admin marker doc created in Firebase Console. */
    suspend fun hasAdminMarker(userId: String): Boolean {
        val path = "admins/$userId"
        return try {
            val snap = db.collection("admins").document(userId).get().awaitTask()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    /** Real-time admin player list ordered by latest activity (rules allow only verified admins). */
    fun observeAllPlayersForAdmin(): Flow<List<PlayerProfile>> {
        val path = "players"
        return db.collection("players")
            .orderBy("lastActiveAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    PlayerProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
                throw error
            }
    }

    suspend fun fetchAllPlayersOnce(): Result<List<PlayerProfile>> {
        val path = "players"
        return try {
            requireUserId()
            val snapshot = db.collection("players")
                .orderBy("lastActiveAt", Query.Direction.DESCENDING)
                .get()
                .awaitTask()
            val players = snapshot.toObjects(
                PlayerProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(players)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    /**
     * Permanently deletes the signed-in user's Firestore data and Firebase Auth account
     * (mandatory for Google Play apps that offer account creation / sign-in).
     */
    suspend fun deleteAccountAndCloudData(): Result<Unit> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("No hay una cuenta vinculada activa."))
        val uid = user.uid
        return try {
            // 1. Delete game progress subdocument first
            db.collection("players").document(uid)
                .collection("gameState").document("progress")
                .delete()
                .awaitTask()
            // 2. Delete player profile document
            db.collection("players").document(uid)
                .delete()
                .awaitTask()
            // 3. Delete Firebase Auth account
            user.delete().awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val isRecentLogin = e.javaClass.simpleName.contains("RecentLogin", ignoreCase = true)
            if (isRecentLogin) {
                Result.failure(
                    IllegalStateException(
                        "Por seguridad, cierra sesión y vuelve a entrar con Google para confirmar la eliminación de tu cuenta."
                    )
                )
            } else {
                handleFirestoreError(e, OperationType.DELETE, "players/$uid")
                Result.failure(e)
            }
        }
    }
}
