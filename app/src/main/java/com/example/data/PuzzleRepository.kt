package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AchievementBadge
import com.example.model.Difficulty
import com.example.model.GameCategory
import com.example.model.GameSessionRecord
import com.example.model.LeaderboardEntry
import com.example.model.MultiplayerRoom
import com.example.model.UserProfile
import com.example.model.computeLevelFromXp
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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.random.Random

class PuzzleRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun todayKeyUtc(): String = LocalDate.now(ZoneOffset.UTC).toString()

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeGameHistory(userId: String): Flow<List<GameSessionRecord>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/game_history"
        emitAll(
            db.collection("users").document(userId).collection("game_history")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GameSessionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> =
        db.collection("leaderboard")
            .whereGreaterThanOrEqualTo("totalScore", 0L)
            .orderBy("totalScore", Query.Direction.DESCENDING)
            .limit(50)
            .snapshots()
            .map { snap ->
                snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsErr = unwrapFirestoreException(error)
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "leaderboard")
                }
                throw error
            }

    fun observeWaitingRooms(): Flow<List<MultiplayerRoom>> =
        db.collection("multiplayer_rooms")
            .whereEqualTo("status", "waiting")
            .limit(20)
            .snapshots()
            .map { snap ->
                snap.toObjects(MultiplayerRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsErr = unwrapFirestoreException(error)
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "multiplayer_rooms")
                }
                throw error
            }

    fun observeMyRooms(userId: String): Flow<List<MultiplayerRoom>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        emitAll(
            db.collection("multiplayer_rooms")
                .whereArrayContains("memberUids", userId)
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MultiplayerRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "multiplayer_rooms")
                    }
                    throw error
                }
        )
    }

    fun observeRoom(roomId: String): Flow<MultiplayerRoom?> = flow {
        require(roomId.isNotBlank()) { "Room ID must not be blank" }
        val path = "multiplayer_rooms/$roomId"
        emitAll(
            db.collection("multiplayer_rooms").document(roomId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(MultiplayerRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileInitialized(userId: String, rawDisplayName: String?): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Mismatched user ID" }
            val userRef = db.collection("users").document(uid)
            val existing = userRef.get().await()
            val safeName = sanitizeDisplayName(rawDisplayName)
            if (!existing.exists()) {
                val profilePayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "avatarEmoji" to "⚡",
                    "totalScore" to 0L,
                    "xp" to 0L,
                    "level" to 1L,
                    "hintsRemaining" to 5L,
                    "currentStreak" to 0L,
                    "bestStreak" to 0L,
                    "lastDailyClaimDay" to "",
                    "lastDailyPuzzleDay" to "",
                    "gamesPlayed" to 0L,
                    "gamesWon" to 0L,
                    "unlockedBadges" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                userRef.set(profilePayload).await()

                val lbRef = db.collection("leaderboard").document(uid)
                if (!lbRef.get().await().exists()) {
                    lbRef.set(
                        mapOf(
                            "userId" to uid,
                            "displayName" to safeName,
                            "avatarEmoji" to "⚡",
                            "totalScore" to 0L,
                            "level" to 1L,
                            "gamesWon" to 0L,
                            "bestStreak" to 0L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimDailyReward(currentProfile: UserProfile): Result<Pair<Int, Long>> {
        val uid = currentProfile.userId.ifBlank { auth.currentUser?.uid ?: "" }
        val path = "users/$uid"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            val today = todayKeyUtc()
            if (currentProfile.lastDailyClaimDay == today) {
                return Result.failure(IllegalStateException("Daily reward already claimed today"))
            }
            val yesterday = LocalDate.now(ZoneOffset.UTC).minusDays(1).toString()
            val nextStreak = if (currentProfile.lastDailyClaimDay == yesterday) {
                currentProfile.currentStreak + 1L
            } else {
                1L
            }
            val nextBest = maxOf(currentProfile.bestStreak, nextStreak)
            val rewardDay = ((nextStreak - 1L) % 7L).toInt() + 1
            val bonusHints = if (rewardDay == 7) 5L else if (rewardDay >= 4) 3L else 2L
            val bonusXp = rewardDay * 100L
            val nextXp = (currentProfile.xp + bonusXp).coerceAtMost(100_000_000L)
            val nextLevel = computeLevelFromXp(nextXp).coerceIn(1L, 999L)
            val nextHints = (currentProfile.hintsRemaining + bonusHints).coerceAtMost(999L)

            val badges = currentProfile.unlockedBadges.toMutableSet()
            if (nextStreak >= 3L) badges.add(AchievementBadge.STREAK_3.id)
            if (nextStreak >= 7L) badges.add(AchievementBadge.STREAK_7.id)
            if (nextLevel >= 5L) badges.add(AchievementBadge.GRANDMASTER.id)

            db.collection("users").document(authUid).update(
                mapOf(
                    "xp" to nextXp,
                    "level" to nextLevel,
                    "hintsRemaining" to nextHints,
                    "currentStreak" to nextStreak,
                    "bestStreak" to nextBest,
                    "lastDailyClaimDay" to today,
                    "unlockedBadges" to badges.take(30),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            syncLeaderboardEntry(
                uid = authUid,
                displayName = currentProfile.displayName,
                avatarEmoji = currentProfile.avatarEmoji,
                totalScore = currentProfile.totalScore,
                level = nextLevel,
                gamesWon = currentProfile.gamesWon,
                bestStreak = nextBest
            )
            Result.success(bonusHints.toInt() to bonusXp)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun consumeHint(currentHints: Long): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid"
        return try {
            val authUid = requireUserId()
            if (currentHints <= 0L) {
                return Result.failure(IllegalStateException("No hints remaining"))
            }
            db.collection("users").document(authUid).update(
                mapOf(
                    "hintsRemaining" to (currentHints - 1L).coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordGameResult(
        profile: UserProfile,
        category: GameCategory,
        difficulty: Difficulty,
        score: Long,
        xpEarned: Long,
        durationSeconds: Long,
        hintsUsed: Int,
        won: Boolean,
        dailyChallenge: Boolean,
        wonMultiplayer: Boolean = false,
    ): Result<List<AchievementBadge>> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val userPath = "users/$uid"
        return try {
            val authUid = requireUserId()
            val clampedScore = score.coerceIn(0L, 1_000_000L)
            val clampedDuration = durationSeconds.coerceIn(0L, 86_400L)
            val clampedHints = hintsUsed.toLong().coerceIn(0L, 50L)

            val sessionRef = db.collection("users").document(authUid).collection("game_history").document()
            sessionRef.set(
                mapOf(
                    "userId" to authUid,
                    "gameId" to category.id,
                    "difficulty" to difficulty.id,
                    "score" to clampedScore,
                    "durationSeconds" to clampedDuration,
                    "hintsUsed" to clampedHints,
                    "won" to won,
                    "dailyChallenge" to dailyChallenge,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            val nextScore = (profile.totalScore + clampedScore).coerceAtMost(100_000_000L)
            val nextXp = (profile.xp + xpEarned).coerceAtMost(100_000_000L)
            val nextLevel = computeLevelFromXp(nextXp).coerceIn(1L, 999L)
            val nextPlayed = (profile.gamesPlayed + 1L).coerceAtMost(1_000_000L)
            val nextWon = (profile.gamesWon + if (won) 1L else 0L).coerceAtMost(1_000_000L)
            val today = todayKeyUtc()
            val nextDailyPuzzleDay = if (won && dailyChallenge) today else profile.lastDailyPuzzleDay

            val oldBadges = profile.unlockedBadges.toSet()
            val newBadges = oldBadges.toMutableSet()
            if (won) {
                newBadges.add(AchievementBadge.FIRST_WIN.id)
                if (clampedDuration <= 30L) newBadges.add(AchievementBadge.SPEED_DEMON.id)
                if (category == GameCategory.SUDOKU) newBadges.add(AchievementBadge.SUDOKU_MASTER.id)
                if (category == GameCategory.WORD) newBadges.add(AchievementBadge.WORDSMITH.id)
                if (category == GameCategory.MEMORY) newBadges.add(AchievementBadge.MEMORY_ACE.id)
                if (category == GameCategory.LOGIC) newBadges.add(AchievementBadge.LOGIC_WIZARD.id)
            }
            if (wonMultiplayer) newBadges.add(AchievementBadge.MULTIPLAYER_CHAMP.id)
            if (nextLevel >= 5L) newBadges.add(AchievementBadge.GRANDMASTER.id)

            val bonusHintForLevelUp = if (nextLevel > profile.level) 2L else 0L
            val nextHints = (profile.hintsRemaining + bonusHintForLevelUp).coerceAtMost(999L)

            db.collection("users").document(authUid).update(
                mapOf(
                    "totalScore" to nextScore,
                    "xp" to nextXp,
                    "level" to nextLevel,
                    "hintsRemaining" to nextHints,
                    "gamesPlayed" to nextPlayed,
                    "gamesWon" to nextWon,
                    "lastDailyPuzzleDay" to nextDailyPuzzleDay,
                    "unlockedBadges" to newBadges.take(30),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            syncLeaderboardEntry(
                uid = authUid,
                displayName = profile.displayName,
                avatarEmoji = profile.avatarEmoji,
                totalScore = nextScore,
                level = nextLevel,
                gamesWon = nextWon,
                bestStreak = profile.bestStreak
            )

            val newlyUnlocked = (newBadges - oldBadges).mapNotNull { AchievementBadge.fromId(it) }
            Result.success(newlyUnlocked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfileCustomization(
        profile: UserProfile,
        newName: String,
        newAvatar: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid"
        return try {
            val authUid = requireUserId()
            val safeName = sanitizeDisplayName(newName)
            val safeAvatar = newAvatar.trim().take(12).ifBlank { "⚡" }
            db.collection("users").document(authUid).update(
                mapOf(
                    "displayName" to safeName,
                    "avatarEmoji" to safeAvatar,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            syncLeaderboardEntry(
                uid = authUid,
                displayName = safeName,
                avatarEmoji = safeAvatar,
                totalScore = profile.totalScore,
                level = profile.level,
                gamesWon = profile.gamesWon,
                bestStreak = profile.bestStreak
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createMultiplayerRoom(
        profile: UserProfile,
        category: GameCategory,
        difficulty: Difficulty,
    ): Result<String> {
        val path = "multiplayer_rooms"
        return try {
            val authUid = requireUserId()
            val docRef = db.collection("multiplayer_rooms").document()
            val code = buildString {
                val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
                repeat(6) { append(chars[Random.nextInt(chars.length)]) }
            }
            val seed = Random.nextLong(100_000L, 9_999_999L)
            docRef.set(
                mapOf(
                    "roomCode" to code,
                    "hostId" to authUid,
                    "hostName" to sanitizeDisplayName(profile.displayName),
                    "gameId" to category.id,
                    "difficulty" to difficulty.id,
                    "puzzleSeed" to seed,
                    "status" to "waiting",
                    "hostScore" to 0L,
                    "guestScore" to 0L,
                    "hostFinished" to false,
                    "guestFinished" to false,
                    "memberUids" to listOf(authUid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinMultiplayerRoom(room: MultiplayerRoom, guestName: String): Result<String> {
        val path = "multiplayer_rooms/${room.id}"
        return try {
            val authUid = requireUserId()
            if (room.hostId == authUid) {
                return Result.success(room.id)
            }
            if (room.status != "waiting") {
                return Result.failure(IllegalStateException("Room is no longer open"))
            }
            db.collection("multiplayer_rooms").document(room.id).update(
                mapOf(
                    "guestId" to authUid,
                    "guestName" to sanitizeDisplayName(guestName),
                    "status" to "playing",
                    "memberUids" to listOf(room.hostId, authUid),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(room.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoomByCode(codeInput: String, guestName: String): Result<String> {
        val cleanCode = codeInput.trim().uppercase()
        return try {
            val authUid = requireUserId()
            require(cleanCode.length in 4..12) { "Enter a valid 6-character room code" }
            val querySnap = db.collection("multiplayer_rooms")
                .whereEqualTo("status", "waiting")
                .whereEqualTo("roomCode", cleanCode)
                .limit(1)
                .get()
                .await()
            val doc = querySnap.documents.firstOrNull()
                ?: return Result.failure(IllegalStateException("No open room found for code $cleanCode"))
            val room = doc.toObject(MultiplayerRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Room data invalid"))
            if (room.hostId == authUid) return Result.success(room.id)
            joinMultiplayerRoom(room, guestName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "multiplayer_rooms")
            Result.failure(e)
        }
    }

    suspend fun submitMultiplayerFinish(room: MultiplayerRoom, myScore: Long): Result<Boolean> {
        val path = "multiplayer_rooms/${room.id}"
        return try {
            val authUid = requireUserId()
            if (room.status == "finished") {
                return Result.success(room.winnerId == authUid)
            }
            val clampedScore = myScore.coerceIn(0L, 1_000_000L)
            val isHost = room.hostId == authUid
            val isGuest = room.guestId == authUid
            require(isHost || isGuest) { "Not a participant in this match" }

            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val otherFinished = if (isHost) room.guestFinished else room.hostFinished
            val otherScore = if (isHost) room.guestScore else room.hostScore

            if (isHost) {
                updates["hostScore"] = clampedScore
                updates["hostFinished"] = true
            } else {
                updates["guestScore"] = clampedScore
                updates["guestFinished"] = true
            }

            var didWin = false
            if (otherFinished) {
                val winner = when {
                    clampedScore > otherScore -> authUid
                    clampedScore < otherScore -> if (isHost) (room.guestId ?: "OPPONENT") else room.hostId
                    else -> "DRAW"
                }
                didWin = winner == authUid
                updates["status"] = "finished"
                updates["winnerId"] = winner
            }

            db.collection("multiplayer_rooms").document(room.id).update(updates).await()
            Result.success(didWin)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelWaitingRoom(roomId: String): Result<Unit> {
        val path = "multiplayer_rooms/$roomId"
        return try {
            requireUserId()
            db.collection("multiplayer_rooms").document(roomId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncLeaderboardEntry(
        uid: String,
        displayName: String,
        avatarEmoji: String,
        totalScore: Long,
        level: Long,
        gamesWon: Long,
        bestStreak: Long,
    ) {
        val lbRef = db.collection("leaderboard").document(uid)
        val snap = lbRef.get().await()
        if (snap.exists()) {
            lbRef.update(
                mapOf(
                    "displayName" to sanitizeDisplayName(displayName),
                    "avatarEmoji" to avatarEmoji.take(12).ifBlank { "⚡" },
                    "totalScore" to totalScore.coerceIn(0L, 100_000_000L),
                    "level" to level.coerceIn(1L, 999L),
                    "gamesWon" to gamesWon.coerceIn(0L, 1_000_000L),
                    "bestStreak" to bestStreak.coerceIn(0L, 9_999L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } else {
            lbRef.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to sanitizeDisplayName(displayName),
                    "avatarEmoji" to avatarEmoji.take(12).ifBlank { "⚡" },
                    "totalScore" to totalScore.coerceIn(0L, 100_000_000L),
                    "level" to level.coerceIn(1L, 999L),
                    "gamesWon" to gamesWon.coerceIn(0L, 1_000_000L),
                    "bestStreak" to bestStreak.coerceIn(0L, 9_999L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    private fun sanitizeDisplayName(raw: String?): String =
        raw?.trim()?.take(40)?.ifBlank { "Neon Player" } ?: "Neon Player"

    private fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
