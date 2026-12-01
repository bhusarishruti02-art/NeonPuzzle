package com.example.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class GameCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val emoji: String,
    val accentHex: Long,
    val secondaryHex: Long,
) {
    SLIDING(
        id = "SLIDING",
        title = "Number Slide",
        subtitle = "Order tiles in minimal moves",
        emoji = "🧩",
        accentHex = 0xFFA855F7,
        secondaryHex = 0xFF3B82F6,
    ),
    BRAIN_TEASER(
        id = "BRAIN_TEASER",
        title = "Brain Teaser",
        subtitle = "Lateral thinking & math riddles",
        emoji = "🧠",
        accentHex = 0xFFEC4899,
        secondaryHex = 0xFFA855F7,
    ),
    SUDOKU(
        id = "SUDOKU",
        title = "Sudoku Pro",
        subtitle = "Classic 9x9 logic grid",
        emoji = "🔢",
        accentHex = 0xFF06F2D6,
        secondaryHex = 0xFF3B82F6,
    ),
    WORD(
        id = "WORD",
        title = "Word Cipher",
        subtitle = "Decode hidden neon words",
        emoji = "🔤",
        accentHex = 0xFFFBBF24,
        secondaryHex = 0xFFEC4899,
    ),
    MEMORY(
        id = "MEMORY",
        title = "Memory Matrix",
        subtitle = "Flip & match pairs with combos",
        emoji = "🎨",
        accentHex = 0xFF10B981,
        secondaryHex = 0xFF06F2D6,
    ),
    FIND_DIFFERENCE(
        id = "FIND_DIFFERENCE",
        title = "Spot Delta",
        subtitle = "Detect subtle mosaic anomalies",
        emoji = "🔍",
        accentHex = 0xFF3B82F6,
        secondaryHex = 0xFF06F2D6,
    ),
    PATTERN(
        id = "PATTERN",
        title = "Pattern Pulse",
        subtitle = "Complete visual matrix rules",
        emoji = "🧊",
        accentHex = 0xFF8B5CF6,
        secondaryHex = 0xFFEC4899,
    ),
    LOGIC(
        id = "LOGIC",
        title = "Circuit Logic",
        subtitle = "Energize every neon node",
        emoji = "💡",
        accentHex = 0xFF06F2D6,
        secondaryHex = 0xFF10B981,
    );

    val accentColor: Color get() = Color(accentHex)
    val secondaryColor: Color get() = Color(secondaryHex)

    companion object {
        fun fromId(raw: String): GameCategory =
            entries.firstOrNull { it.id == raw } ?: SLIDING
    }
}

enum class Difficulty(
    val id: String,
    val label: String,
    val multiplier: Double,
    val colorHex: Long,
) {
    EASY("EASY", "Easy", 1.0, 0xFF10B981),
    MEDIUM("MEDIUM", "Medium", 1.5, 0xFF3B82F6),
    HARD("HARD", "Hard", 2.2, 0xFFA855F7),
    EXPERT("EXPERT", "Expert", 3.0, 0xFFEC4899);

    val accentColor: Color get() = Color(colorHex)

    companion object {
        fun fromId(raw: String): Difficulty =
            entries.firstOrNull { it.id == raw } ?: MEDIUM
    }
}

enum class AchievementBadge(
    val id: String,
    val title: String,
    val description: String,
    val emoji: String,
) {
    FIRST_WIN("FIRST_WIN", "First Spark", "Win your first puzzle", "⚡"),
    STREAK_3("STREAK_3", "On Fire", "Reach a 3-day streak", "🔥"),
    STREAK_7("STREAK_7", "Unstoppable", "Reach a 7-day streak", "👑"),
    SPEED_DEMON("SPEED_DEMON", "Speed Demon", "Win a puzzle under 30s", "⏱️"),
    SUDOKU_MASTER("SUDOKU_MASTER", "Sudoku Ace", "Solve a Sudoku puzzle", "🔢"),
    WORDSMITH("WORDSMITH", "Wordsmith", "Crack a Word Cipher", "🔤"),
    MEMORY_ACE("MEMORY_ACE", "Photographic", "Clear Memory Matrix", "🎨"),
    LOGIC_WIZARD("LOGIC_WIZARD", "Circuit Wizard", "Solve Circuit Logic", "💡"),
    MULTIPLAYER_CHAMP("MULTIPLAYER_CHAMP", "Arena Victor", "Win a multiplayer duel", "⚔️"),
    GRANDMASTER("GRANDMASTER", "Grandmaster", "Reach Level 5", "🏆");

    companion object {
        fun fromId(raw: String): AchievementBadge? =
            entries.firstOrNull { it.id == raw }
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Neon Player",
    val avatarEmoji: String = "⚡",
    val totalScore: Long = 0L,
    val xp: Long = 0L,
    val level: Long = 1L,
    val hintsRemaining: Long = 5L,
    val currentStreak: Long = 0L,
    val bestStreak: Long = 0L,
    val lastDailyClaimDay: String = "",
    val lastDailyPuzzleDay: String = "",
    val gamesPlayed: Long = 0L,
    val gamesWon: Long = 0L,
    val unlockedBadges: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GameSessionRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gameId: String = GameCategory.SLIDING.id,
    val difficulty: String = Difficulty.MEDIUM.id,
    val score: Long = 0L,
    val durationSeconds: Long = 0L,
    val hintsUsed: Long = 0L,
    val won: Boolean = false,
    val dailyChallenge: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Neon Player",
    val avatarEmoji: String = "⚡",
    val totalScore: Long = 0L,
    val level: Long = 1L,
    val gamesWon: Long = 0L,
    val bestStreak: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MultiplayerRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val guestId: String? = null,
    val guestName: String? = null,
    val gameId: String = GameCategory.SLIDING.id,
    val difficulty: String = Difficulty.MEDIUM.id,
    val puzzleSeed: Long = 0L,
    val status: String = "waiting",
    val hostScore: Long = 0L,
    val guestScore: Long = 0L,
    val hostFinished: Boolean = false,
    val guestFinished: Boolean = false,
    val winnerId: String? = null,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class CompletedMatchResult(
    val category: GameCategory,
    val difficulty: Difficulty,
    val won: Boolean,
    val baseScore: Long,
    val timeBonus: Long,
    val noHintBonus: Long,
    val totalScore: Long,
    val xpEarned: Long,
    val durationSeconds: Long,
    val hintsUsed: Int,
    val stars: Int,
    val dailyChallenge: Boolean,
    val newlyUnlockedBadges: List<AchievementBadge> = emptyList(),
)

val AVATAR_CHOICES = listOf("⚡", "🦊", "🐉", "👾", "🚀", "💎", "🔥", "🧠", "🎯", "👑")

fun xpRequiredForLevel(level: Long): Long = level * 500L

fun computeLevelFromXp(xp: Long): Long {
    var lvl = 1L
    var remaining = xp
    while (remaining >= xpRequiredForLevel(lvl) && lvl < 999L) {
        remaining -= xpRequiredForLevel(lvl)
        lvl++
    }
    return lvl
}

fun xpProgressInCurrentLevel(xp: Long): Pair<Long, Long> {
    var lvl = 1L
    var remaining = xp
    while (remaining >= xpRequiredForLevel(lvl) && lvl < 999L) {
        remaining -= xpRequiredForLevel(lvl)
        lvl++
    }
    return remaining to xpRequiredForLevel(lvl)
}
