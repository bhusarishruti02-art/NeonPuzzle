package com.example.games

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.audio.SoundEngine
import com.example.model.Difficulty
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SolarGold
import kotlin.random.Random

private data class CircuitBoardState(
    val size: Int,
    val initialLit: List<Boolean>,
    val initialSolutionSet: Set<Int>,
)

@Composable
fun LogicChallengeGame(
    difficulty: Difficulty,
    seed: Long,
    resetSignal: Int,
    hintSignal: Int,
    isPaused: Boolean,
    onFinished: (won: Boolean, baseScore: Int) -> Unit,
) {
    val gridSize = when (difficulty) {
        Difficulty.EASY -> 3
        Difficulty.MEDIUM -> 4
        Difficulty.HARD -> 5
        Difficulty.EXPERT -> 5
    }
    val scrambleCount = when (difficulty) {
        Difficulty.EASY -> 4
        Difficulty.MEDIUM -> 6
        Difficulty.HARD -> 8
        Difficulty.EXPERT -> 12
    }

    val initial = remember(difficulty, seed, resetSignal) {
        generateCircuitBoard(gridSize, scrambleCount, seed + resetSignal)
    }

    var lit by remember(difficulty, seed, resetSignal) { mutableStateOf(initial.initialLit) }
    var solutionSet by remember(difficulty, seed, resetSignal) { mutableStateOf(initial.initialSolutionSet) }
    var moves by remember(difficulty, seed, resetSignal) { mutableIntStateOf(0) }
    var hintedCell by remember(difficulty, seed, resetSignal) { mutableIntStateOf(-1) }
    var completed by remember(difficulty, seed, resetSignal) { mutableStateOf(false) }

    LaunchedEffect(hintSignal) {
        if (hintSignal > 0 && !completed) {
            hintedCell = solutionSet.firstOrNull() ?: -1
        }
    }

    val litCount = lit.count { it }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Powered: $litCount/${gridSize * gridSize}",
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMonoFamily,
                color = ElectricCyan
            )
            Text(
                text = "Moves: $moves",
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMonoFamily,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
                .border(1.5.dp, Brush.linearGradient(listOf(ElectricCyan, EmeraldNeon)), RoundedCornerShape(22.dp))
                .padding(12.dp)
        ) {
            val spacing = 10.dp
            val nodeSize = (maxWidth - spacing * (gridSize - 1)) / gridSize

            Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                for (r in 0 until gridSize) {
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                        for (c in 0 until gridSize) {
                            val idx = r * gridSize + c
                            val isOn = lit[idx]
                            val isHint = idx == hintedCell
                            val bg by animateColorAsState(
                                targetValue = when {
                                    isHint -> SolarGold.copy(alpha = 0.35f)
                                    isOn -> ElectricCyan.copy(alpha = 0.3f)
                                    else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                                },
                                animationSpec = spring(),
                                label = "circuit_node"
                            )

                            Box(
                                modifier = Modifier
                                    .size(nodeSize)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bg)
                                    .border(
                                        width = if (isHint) 2.5.dp else 1.5.dp,
                                        color = when {
                                            isHint -> SolarGold
                                            isOn -> ElectricCyan
                                            else -> NeonPurple.copy(alpha = 0.45f)
                                        },
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable(enabled = !isPaused && !completed) {
                                        SoundEngine.playSlide()
                                        val next = toggleCircuitAt(lit, gridSize, idx)
                                        lit = next
                                        solutionSet = if (idx in solutionSet) solutionSet - idx else solutionSet + idx
                                        moves++
                                        if (hintedCell == idx) hintedCell = -1
                                        if (next.all { it }) {
                                            completed = true
                                            val base = (680 - (moves - scrambleCount).coerceAtLeast(0) * 18).coerceAtLeast(240)
                                            onFinished(true, base)
                                        }
                                    }
                                    .testTag("logic_node_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = if (isOn) "Powered node" else "Offline node",
                                    tint = when {
                                        isHint -> SolarGold
                                        isOn -> ElectricCyan
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                    },
                                    modifier = Modifier.size(if (gridSize >= 5) 26.dp else 34.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Tapping a node flips it and its 4 neighbors. Energize every node!",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun toggleCircuitAt(board: List<Boolean>, size: Int, idx: Int): List<Boolean> {
    val next = board.toMutableList()
    val r = idx / size
    val c = idx % size
    val targets = buildList {
        add(idx)
        if (r > 0) add((r - 1) * size + c)
        if (r < size - 1) add((r + 1) * size + c)
        if (c > 0) add(r * size + (c - 1))
        if (c < size - 1) add(r * size + (c + 1))
    }
    targets.forEach { next[it] = !next[it] }
    return next
}

private fun generateCircuitBoard(size: Int, scrambleCount: Int, seed: Long): CircuitBoardState {
    val rng = Random(seed)
    val total = size * size
    var board = List(total) { true }
    val picks = (0 until total).shuffled(rng).take(scrambleCount.coerceAtMost(total))
    picks.forEach { board = toggleCircuitAt(board, size, it) }
    if (board.all { it }) {
        board = toggleCircuitAt(board, size, 0)
        return CircuitBoardState(size, board, setOf(0))
    }
    return CircuitBoardState(size, board, picks.toSet())
}
