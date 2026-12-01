package com.example.games

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoundEngine
import com.example.model.Difficulty
import com.example.ui.theme.CyberPink
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SolarGold
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class MemoryCard(
    val id: Int,
    val pairKey: Int,
    val symbol: String,
    val color: Color,
)

@Composable
fun MemoryMatchGame(
    difficulty: Difficulty,
    seed: Long,
    resetSignal: Int,
    hintSignal: Int,
    isPaused: Boolean,
    onFinished: (won: Boolean, baseScore: Int) -> Unit,
) {
    val (cols, rows) = when (difficulty) {
        Difficulty.EASY -> 3 to 4
        Difficulty.MEDIUM -> 4 to 4
        Difficulty.HARD -> 4 to 5
        Difficulty.EXPERT -> 6 to 6
    }
    val pairCount = (cols * rows) / 2

    val deck = remember(difficulty, seed, resetSignal) {
        buildMemoryDeck(pairCount, seed + resetSignal)
    }

    var matchedIds by remember(difficulty, seed, resetSignal) { mutableStateOf(emptySet<Int>()) }
    var flippedIndices by remember(difficulty, seed, resetSignal) { mutableStateOf(emptyList<Int>()) }
    var hintIndices by remember(difficulty, seed, resetSignal) { mutableStateOf(emptySet<Int>()) }
    var moves by remember(difficulty, seed, resetSignal) { mutableIntStateOf(0) }
    var combo by remember(difficulty, seed, resetSignal) { mutableIntStateOf(0) }
    var bestCombo by remember(difficulty, seed, resetSignal) { mutableIntStateOf(0) }
    var lockInput by remember(difficulty, seed, resetSignal) { mutableStateOf(false) }
    var completed by remember(difficulty, seed, resetSignal) { mutableStateOf(false) }

    LaunchedEffect(hintSignal) {
        if (hintSignal > 0 && !completed) {
            val remaining = deck.indices.filter { deck[it].id !in matchedIds }
            val pair = remaining.groupBy { deck[it].pairKey }.values.firstOrNull { it.size == 2 }
            if (pair != null) {
                hintIndices = pair.toSet()
                delay(1800)
                hintIndices = emptySet()
            }
        }
    }

    LaunchedEffect(flippedIndices) {
        if (flippedIndices.size == 2 && !completed) {
            lockInput = true
            val first = deck[flippedIndices[0]]
            val second = deck[flippedIndices[1]]
            moves++
            delay(480)
            if (first.pairKey == second.pairKey) {
                SoundEngine.playMatch()
                val nextMatched = matchedIds + first.id + second.id
                matchedIds = nextMatched
                combo++
                bestCombo = maxOf(bestCombo, combo)
                if (nextMatched.size == deck.size) {
                    completed = true
                    val base = (550 + bestCombo * 45 - (moves - pairCount).coerceAtLeast(0) * 12).coerceAtLeast(240)
                    onFinished(true, base)
                }
            } else {
                SoundEngine.playError()
                combo = 0
            }
            flippedIndices = emptyList()
            lockInput = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Pairs: ${matchedIds.size / 2}/$pairCount",
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMonoFamily,
                color = ElectricCyan
            )
            Text(
                text = if (combo > 1) "Combo ${combo}x 🔥" else "Moves: $moves",
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMonoFamily,
                color = if (combo > 1) SolarGold else MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 430.dp)
                .fillMaxWidth()
        ) {
            val spacing = if (cols >= 6) 6.dp else 8.dp
            val tileSize = ((maxWidth - spacing * (cols - 1)) / cols).coerceAtMost(76.dp)

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing)
            ) {
                for (r in 0 until rows) {
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                        for (c in 0 until cols) {
                            val idx = r * cols + c
                            val card = deck[idx]
                            val isMatched = card.id in matchedIds
                            val isFlipped = idx in flippedIndices || isMatched || idx in hintIndices
                            val rotation by animateFloatAsState(
                                targetValue = if (isFlipped) 180f else 0f,
                                animationSpec = tween(durationMillis = 280),
                                label = "flip"
                            )
                            val showFace = rotation >= 90f

                            Box(
                                modifier = Modifier
                                    .size(tileSize)
                                    .graphicsLayer {
                                        rotationY = rotation
                                        cameraDistance = 12f * density
                                    }
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        when {
                                            isMatched -> EmeraldNeon.copy(alpha = 0.22f)
                                            idx in hintIndices -> SolarGold.copy(alpha = 0.28f)
                                            showFace -> card.color.copy(alpha = 0.22f)
                                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                        }
                                    )
                                    .border(
                                        width = if (idx in hintIndices) 2.2.dp else 1.4.dp,
                                        brush = when {
                                            isMatched -> Brush.linearGradient(listOf(EmeraldNeon, ElectricCyan))
                                            idx in hintIndices -> Brush.linearGradient(listOf(SolarGold, ElectricCyan))
                                            showFace -> Brush.linearGradient(listOf(card.color, ElectricCyan))
                                            else -> Brush.linearGradient(listOf(NeonPurple.copy(alpha = 0.6f), NeonBlue.copy(alpha = 0.6f)))
                                        },
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable(enabled = !isPaused && !lockInput && !isMatched && idx !in flippedIndices) {
                                        SoundEngine.playTap()
                                        flippedIndices = flippedIndices + idx
                                    }
                                    .testTag("memory_card_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (showFace) {
                                    Text(
                                        text = card.symbol,
                                        fontSize = if (cols >= 6) 20.sp else 28.sp,
                                        modifier = Modifier.graphicsLayer { rotationY = 180f }
                                    )
                                } else {
                                    Text(
                                        text = "?",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = if (cols >= 6) 16.sp else 22.sp,
                                        color = NeonPurple
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildMemoryDeck(pairCount: Int, seed: Long): List<MemoryCard> {
    val symbols = listOf(
        "⚡" to ElectricCyan,
        "💎" to NeonBlue,
        "🔥" to SolarGold,
        "🚀" to CyberPink,
        "👾" to NeonPurple,
        "🌟" to SolarGold,
        "🎯" to EmeraldNeon,
        "🔮" to NeonPurple,
        "🛸" to ElectricCyan,
        "🎲" to CyberPink,
        "👑" to SolarGold,
        "🧬" to EmeraldNeon,
        "🛰️" to NeonBlue,
        "🦊" to SolarGold,
        "🎭" to CyberPink,
        "💠" to ElectricCyan,
        "⚔️" to NeonPurple,
        "🏆" to SolarGold,
    )
    val rng = Random(seed)
    val chosen = symbols.take(pairCount)
    val cards = mutableListOf<MemoryCard>()
    var id = 0
    chosen.forEachIndexed { key, (sym, col) ->
        cards.add(MemoryCard(id++, key, sym, col))
        cards.add(MemoryCard(id++, key, sym, col))
    }
    return cards.shuffled(rng)
}
