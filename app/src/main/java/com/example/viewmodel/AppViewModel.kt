package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.LocalAppSettings
import com.example.data.PuzzleRepository
import com.example.data.UserPrefsStore
import com.example.model.AchievementBadge
import com.example.model.CompletedMatchResult
import com.example.model.Difficulty
import com.example.model.GameCategory
import com.example.model.GameSessionRecord
import com.example.model.LeaderboardEntry
import com.example.model.MultiplayerRoom
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.abs
import kotlin.math.roundToLong

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class ActiveGameLaunch(
    val category: GameCategory,
    val difficulty: Difficulty,
    val seed: Long,
    val isDailyChallenge: Boolean = false,
    val multiplayerRoom: MultiplayerRoom? = null,
)

class AppViewModel(
    private val repository: PuzzleRepository,
    private val prefsStore: UserPrefsStore,
    val currentUserId: String,
    initialDisplayName: String?,
) : ViewModel() {

    private val _selectedDifficulty = MutableStateFlow(Difficulty.MEDIUM)
    val selectedDifficulty: StateFlow<Difficulty> = _selectedDifficulty.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    val settingsState: StateFlow<LocalAppSettings> = prefsStore.settingsFlow
        .map { settings ->
            SoundEngine.sfxEnabled = settings.sfxEnabled
            SoundEngine.musicEnabled = settings.musicEnabled
            settings
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = LocalAppSettings()
        )

    val profileState: StateFlow<UiState<UserProfile>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile>> { profile ->
            UiState.Success(
                profile ?: UserProfile(
                    userId = currentUserId,
                    displayName = initialDisplayName?.ifBlank { "Neon Player" } ?: "Neon Player"
                )
            )
        }
        .wrapFirestoreErrors("Failed to load profile")
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val historyState: StateFlow<UiState<List<GameSessionRecord>>> =
        repository.observeGameHistory(currentUserId)
            .map<List<GameSessionRecord>, UiState<List<GameSessionRecord>>> { UiState.Success(it) }
            .wrapFirestoreErrors("Failed to load match history")
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        repository.observeLeaderboard()
            .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
            .wrapFirestoreErrors("Failed to load leaderboard")
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val waitingRoomsState: StateFlow<UiState<List<MultiplayerRoom>>> =
        repository.observeWaitingRooms()
            .map<List<MultiplayerRoom>, UiState<List<MultiplayerRoom>>> { UiState.Success(it) }
            .wrapFirestoreErrors("Failed to load open rooms")
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val myRoomsState: StateFlow<UiState<List<MultiplayerRoom>>> =
        repository.observeMyRooms(currentUserId)
            .map<List<MultiplayerRoom>, UiState<List<MultiplayerRoom>>> { UiState.Success(it) }
            .wrapFirestoreErrors("Failed to load your duels")
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    init {
        viewModelScope.launch {
            repository.ensureProfileInitialized(currentUserId, initialDisplayName)
        }
    }

    fun selectDifficulty(difficulty: Difficulty) {
        SoundEngine.playTap()
        _selectedDifficulty.value = difficulty
    }

    fun toggleDarkTheme(enabled: Boolean) {
        SoundEngine.playTap()
        viewModelScope.launch { prefsStore.setDarkTheme(enabled) }
    }

    fun toggleSfx(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setSfxEnabled(enabled) }
        if (enabled) SoundEngine.playTap()
    }

    fun toggleMusic(enabled: Boolean) {
        SoundEngine.playTap()
        viewModelScope.launch { prefsStore.setMusicEnabled(enabled) }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun dailyPuzzleForToday(): Pair<GameCategory, Long> {
        val day = LocalDate.now(ZoneOffset.UTC)
        val seed = day.toEpochDay() * 31337L + 2026L
        val categories = GameCategory.entries
        val cat = categories[(abs(day.toEpochDay()) % categories.size).toInt()]
        return cat to seed
    }

    fun todayKey(): String = repository.todayKeyUtc()

    fun claimDailyReward() {
        val current = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val res = repository.claimDailyReward(current)
            res.onSuccess { (hints, xp) ->
                SoundEngine.playVictory()
                _bannerMessage.value = "Daily Reward Claimed: +$hints Hints & +$xp XP!"
            }.onFailure { err ->
                SoundEngine.playError()
                _bannerMessage.value = err.message ?: "Already claimed today"
            }
        }
    }

    fun updateProfile(newName: String, newAvatar: String) {
        val current = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val res = repository.updateProfileCustomization(current, newName, newAvatar)
            res.onSuccess {
                SoundEngine.playMatch()
                _bannerMessage.value = "Profile updated!"
            }.onFailure { err ->
                _bannerMessage.value = err.message ?: "Failed to update profile"
            }
        }
    }

    suspend fun consumeHint(): Boolean {
        val current = (profileState.value as? UiState.Success)?.data ?: return false
        if (current.hintsRemaining <= 0L) return false
        return repository.consumeHint(current.hintsRemaining).isSuccess
    }

    suspend fun recordMatch(
        category: GameCategory,
        difficulty: Difficulty,
        won: Boolean,
        baseScore: Int,
        durationSeconds: Long,
        hintsUsed: Int,
        dailyChallenge: Boolean,
        multiplayerRoom: MultiplayerRoom?,
    ): CompletedMatchResult {
        val current = (profileState.value as? UiState.Success)?.data
            ?: UserProfile(userId = currentUserId)

        val timeBonus = if (won) {
            ((180L - durationSeconds).coerceAtLeast(0L) * 2L)
        } else 0L
        val noHintBonus = if (won && hintsUsed == 0) 150L else 0L
        val rawScore = if (won) {
            ((baseScore + timeBonus + noHintBonus) * difficulty.multiplier).roundToLong()
        } else {
            (baseScore / 3L).coerceAtLeast(10L)
        }
        val finalScore = if (dailyChallenge && won) rawScore * 2L else rawScore
        val xpEarned = if (won) (finalScore / 3L).coerceAtLeast(60L) else 25L
        val stars = when {
            !won -> 0
            hintsUsed == 0 && durationSeconds <= 90L -> 3
            hintsUsed <= 1 -> 2
            else -> 1
        }

        var wonMultiplayer = false
        if (multiplayerRoom != null) {
            val mpRes = repository.submitMultiplayerFinish(multiplayerRoom, finalScore)
            wonMultiplayer = mpRes.getOrDefault(false)
        }

        val badgesRes = repository.recordGameResult(
            profile = current,
            category = category,
            difficulty = difficulty,
            score = finalScore,
            xpEarned = xpEarned,
            durationSeconds = durationSeconds,
            hintsUsed = hintsUsed,
            won = won,
            dailyChallenge = dailyChallenge,
            wonMultiplayer = wonMultiplayer
        )
        val newBadges = badgesRes.getOrDefault(emptyList())

        return CompletedMatchResult(
            category = category,
            difficulty = difficulty,
            won = won,
            baseScore = baseScore.toLong(),
            timeBonus = timeBonus,
            noHintBonus = noHintBonus,
            totalScore = finalScore,
            xpEarned = xpEarned,
            durationSeconds = durationSeconds,
            hintsUsed = hintsUsed,
            stars = stars,
            dailyChallenge = dailyChallenge,
            newlyUnlockedBadges = newBadges
        )
    }

    fun createMultiplayerRoom(
        category: GameCategory,
        difficulty: Difficulty,
        onCreated: (String) -> Unit,
    ) {
        val current = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.createMultiplayerRoom(current, category, difficulty)
                .onSuccess {
                    SoundEngine.playMatch()
                    onCreated(it)
                }
                .onFailure {
                    SoundEngine.playError()
                    _bannerMessage.value = it.message ?: "Failed to create room"
                }
        }
    }

    fun joinMultiplayerRoom(room: MultiplayerRoom, onJoined: (MultiplayerRoom) -> Unit) {
        val current = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.joinMultiplayerRoom(room, current.displayName)
                .onSuccess {
                    SoundEngine.playMatch()
                    onJoined(room)
                }
                .onFailure {
                    SoundEngine.playError()
                    _bannerMessage.value = it.message ?: "Could not join room"
                }
        }
    }

    fun joinRoomByCode(code: String, onSuccessMsg: () -> Unit) {
        val current = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.joinRoomByCode(code, current.displayName)
                .onSuccess {
                    SoundEngine.playMatch()
                    _bannerMessage.value = "Joined duel room!"
                    onSuccessMsg()
                }
                .onFailure {
                    SoundEngine.playError()
                    _bannerMessage.value = it.message ?: "Invalid room code"
                }
        }
    }

    fun cancelWaitingRoom(roomId: String) {
        viewModelScope.launch {
            repository.cancelWaitingRoom(roomId)
                .onSuccess { _bannerMessage.value = "Room cancelled" }
                .onFailure { _bannerMessage.value = it.message ?: "Failed to cancel room" }
        }
    }

    private fun <T> Flow<UiState<T>>.wrapFirestoreErrors(fallbackMsg: String): Flow<UiState<T>> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w("AppViewModel", fallbackMsg, rootError)
            emit(UiState.Error(rootError.message ?: fallbackMsg))
        }
}
