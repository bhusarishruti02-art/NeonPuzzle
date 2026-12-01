package com.example.games

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoundEngine
import com.example.model.CompletedMatchResult
import com.example.model.Difficulty
import com.example.model.GameCategory
import com.example.ui.components.ConfettiCelebrationOverlay
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.NeonStatPill
import com.example.ui.theme.CrimsonNeon
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SolarGold
import kotlinx.coroutines.delay

@Composable
fun GamePlayHostScreen(
    category: GameCategory,
    difficulty: Difficulty,
    initialSeed: Long,
    isDailyChallenge: Boolean,
    isMultiplayer: Boolean,
    hintsRemaining: Long,
    sfxEnabled: Boolean,
    onToggleSfx: () -> Unit,
    onConsumeHint: suspend () -> Boolean,
    onRecordMatch: suspend (
        category: GameCategory,
        difficulty: Difficulty,
        won: Boolean,
        baseScore: Int,
        durationSeconds: Long,
        hintsUsed: Int,
        dailyChallenge: Boolean,
    ) -> CompletedMatchResult,
    onExit: () -> Unit,
) {
    BackHandler { onExit() }

    var activeSeed by remember(category, difficulty, initialSeed) { mutableLongStateOf(initialSeed) }
    var resetSignal by remember { mutableIntStateOf(0) }
    var hintSignal by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }
    var hintsUsed by remember { mutableIntStateOf(0) }
    var hintTriggerRequest by remember { mutableIntStateOf(0) }
    var matchResult by remember { mutableStateOf<CompletedMatchResult?>(null) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isPaused, matchResult, resetSignal) {
        while (!isPaused && matchResult == null) {
            delay(1000)
            elapsedSeconds++
        }
    }

    LaunchedEffect(hintTriggerRequest) {
        if (hintTriggerRequest > 0 && matchResult == null && !isPaused) {
            val ok = onConsumeHint()
            if (ok) {
                SoundEngine.playHint()
                hintsUsed++
                hintSignal++
                statusBanner = null
            } else {
                SoundEngine.playError()
                statusBanner = "No hints left! Claim daily rewards or level up."
            }
        }
    }

    val handleFinished: (Boolean, Int) -> Unit = { won, baseScore ->
        if (matchResult == null) {
            if (won) SoundEngine.playVictory() else SoundEngine.playError()
        }
    }

    // Bridge finish callback cleanly into coroutine
    var pendingFinish by remember { mutableStateOf<Pair<Boolean, Int>?>(null) }
    LaunchedEffect(pendingFinish) {
        val fin = pendingFinish ?: return@LaunchedEffect
        if (matchResult == null) {
            if (fin.first) SoundEngine.playVictory() else SoundEngine.playError()
            matchResult = onRecordMatch(
                category,
                difficulty,
                fin.first,
                fin.second,
                elapsedSeconds,
                hintsUsed,
                isDailyChallenge
            )
        }
    }

    val restartGame = { isNewBoard: Boolean ->
        SoundEngine.playTap()
        if (isNewBoard && !isMultiplayer && !isDailyChallenge) {
            activeSeed = System.currentTimeMillis()
        }
        resetSignal++
        elapsedSeconds = 0L
        hintsUsed = 0
        isPaused = false
        matchResult = null
        pendingFinish = null
        statusBanner = null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Game HUD Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            SoundEngine.playTap()
                            onExit()
                        },
                        modifier = Modifier.testTag("game_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Arcade",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = category.emoji, fontSize = 18.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = category.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = buildString {
                                append(difficulty.label.uppercase())
                                if (isDailyChallenge) append(" • DAILY 2X")
                                if (isMultiplayer) append(" • 1v1 DUEL")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = difficulty.accentColor
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NeonStatPill(accent = ElectricCyan) {
                        val mins = elapsedSeconds / 60
                        val secs = elapsedSeconds % 60
                        Text(
                            text = "%02d:%02d".format(mins, secs),
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                    IconButton(
                        onClick = onToggleSfx,
                        modifier = Modifier.testTag("game_sfx_toggle")
                    ) {
                        Icon(
                            imageVector = if (sfxEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "Toggle Sound",
                            tint = if (sfxEnabled) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            SoundEngine.playTap()
                            isPaused = !isPaused
                        },
                        modifier = Modifier.testTag("game_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = if (isPaused) "Resume" else "Pause",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Action Controls Bar: Hint, Reset, New Puzzle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { hintTriggerRequest++ },
                    enabled = !isPaused && matchResult == null,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SolarGold.copy(alpha = 0.18f),
                        contentColor = SolarGold
                    ),
                    border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("game_hint_button")
                ) {
                    Icon(Icons.Filled.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Hint ($hintsRemaining)", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = { restartGame(false) },
                    enabled = matchResult == null,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("game_reset_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Reset board", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset")
                }

                if (!isMultiplayer && !isDailyChallenge) {
                    OutlinedButton(
                        onClick = { restartGame(true) },
                        enabled = matchResult == null,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("game_new_button")
                    ) {
                        Text("New")
                    }
                }
            }

            if (statusBanner != null) {
                Surface(
                    color = CrimsonNeon.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = statusBanner ?: "",
                        color = CrimsonNeon,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(10.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Main Puzzle Canvas Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                when (category) {
                    GameCategory.SLIDING -> SlidingPuzzleGame(
                        difficulty = difficulty,
                        seed = activeSeed,
                        resetSignal = resetSignal,
                        hintSignal = hintSignal,
                        isPaused = isPaused,
                        onFinished = { won, base -> pendingFinish = won to base }
                    )
                    GameCategory.BRAIN_TEASER -> BrainTeaserGame(
                        difficulty = difficulty,
                        seed = activeSeed,
                        resetSignal = resetSignal,
                        hintSignal = hintSignal,
                        isPaused = isPaused,
                        onFinished = { won, base -> pendingFinish = won to base }
                    )
                    GameCategory.SUDOKU -> SudokuGame(
                        difficulty = difficulty,
                        seed = activeSeed,
                        resetSignal = resetSignal,
                        hintSignal = hintSignal,
                        isPaused = isPaused,
                        onFinished = { won, base -> pendingFinish = won to base }
                    )
                    GameCategory.WORD -> WordPuzzleGame(
                        difficulty = difficulty,
                        seed = activeSeed,
                        resetSignal = resetSignal,
                        hintSignal = hintSignal,
                        isPaused = isPaused,
                        onFinished = { won, base -> pendingFinish = won to base }
                    )
                    GameCategory.MEMORY -> MemoryMatchGame(
                        difficulty = difficulty,
                        seed = activeSeed,
                        resetSignal = resetSignal,
                        hintSignal = hintSignal,
                        isPaused = isPaused,
                        onFinished = { won, base -> pendingFinish = won to base }
                    )
                    GameCategory.FIND_DIFFERENCE -> FindDifferenceGame(
                        difficulty = difficulty,
                        seed = activeSeed,
                        resetSignal = resetSignal,
                        hintSignal = hintSignal,
                        isPaused = isPaused,
                        onFinished = { won, base -> pendingFinish = won to base }
                    )
                    GameCategory.PATTERN -> PatternGame(
                        difficulty = difficulty,
                        seed = activeSeed,
                        resetSignal = resetSignal,
                        hintSignal = hintSignal,
                        isPaused = isPaused,
                        onFinished = { won, base -> pendingFinish = won to base }
                    )
                    GameCategory.LOGIC -> LogicChallengeGame(
                        difficulty = difficulty,
                        seed = activeSeed,
                        resetSignal = resetSignal,
                        hintSignal = hintSignal,
                        isPaused = isPaused,
                        onFinished = { won, base -> pendingFinish = won to base }
                    )
                }
            }
        }

        // Pause Overlay
        if (isPaused && matchResult == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                NeonGlassCard(
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .fillMaxWidth()
                        .padding(24.dp),
                    glowStart = NeonPurple,
                    glowEnd = ElectricCyan
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "GAME PAUSED",
                            style = MaterialTheme.typography.headlineMedium,
                            color = ElectricCyan
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${category.title} • ${difficulty.label}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        NeonGradientButton(
                            onClick = {
                                SoundEngine.playTap()
                                isPaused = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Resume Match", fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { restartGame(false) },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Restart Board")
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onExit,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Quit to Hub")
                        }
                    }
                }
            }
        }

        // Victory / Game Over Overlay with Confetti
        val res = matchResult
        if (res != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.82f)),
                contentAlignment = Alignment.Center
            ) {
                if (res.won) {
                    ConfettiCelebrationOverlay()
                }
                NeonGlassCard(
                    modifier = Modifier
                        .widthIn(max = 400.dp)
                        .fillMaxWidth()
                        .padding(20.dp),
                    glowStart = if (res.won) EmeraldNeon else CrimsonNeon,
                    glowEnd = if (res.won) ElectricCyan else NeonPurple
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(
                                    if (res.won) EmeraldNeon.copy(alpha = 0.2f)
                                    else CrimsonNeon.copy(alpha = 0.2f)
                                )
                                .border(
                                    2.dp,
                                    if (res.won) EmeraldNeon else CrimsonNeon,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = if (res.won) SolarGold else CrimsonNeon,
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (res.won) "VICTORY!" else "GAME OVER",
                            style = MaterialTheme.typography.headlineLarge,
                            color = if (res.won) ElectricCyan else CrimsonNeon
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        if (res.won) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                repeat(3) { idx ->
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = if (idx < res.stars) SolarGold else MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ScoreBreakdownRow("Base Score", "+${res.baseScore}")
                                ScoreBreakdownRow("Speed Bonus", "+${res.timeBonus}")
                                ScoreBreakdownRow("No-Hint Bonus", "+${res.noHintBonus}")
                                ScoreBreakdownRow("XP Gained", "+${res.xpEarned} XP", ElectricCyan)
                                ScoreBreakdownRow("Total Score", "${res.totalScore}", SolarGold)
                            }
                        }

                        if (res.newlyUnlockedBadges.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Badges Unlocked!",
                                style = MaterialTheme.typography.labelLarge,
                                color = SolarGold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                res.newlyUnlockedBadges.forEach { badge ->
                                    NeonStatPill(accent = SolarGold) {
                                        Text("${badge.emoji} ${badge.title}", style = MaterialTheme.typography.labelSmall, color = SolarGold)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        if (!isMultiplayer && !isDailyChallenge) {
                            NeonGradientButton(
                                onClick = { restartGame(true) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("victory_play_again_button")
                            ) {
                                Text("Play Again", fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                        OutlinedButton(
                            onClick = onExit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("victory_back_hub_button")
                        ) {
                            Text(if (isMultiplayer) "Return to Duel Lobby" else "Back to Arcade")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreBreakdownRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}
