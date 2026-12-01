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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoundEngine
import com.example.model.Difficulty
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SolarGold
import kotlin.math.abs
import kotlin.random.Random

@Composable
fun SlidingPuzzleGame(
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
        Difficulty.HARD -> 4
        Difficulty.EXPERT -> 5
    }
    val shuffleSteps = when (difficulty) {
        Difficulty.EASY -> 24
        Difficulty.MEDIUM -> 45
        Difficulty.HARD -> 90
        Difficulty.EXPERT -> 130
    }

    var board by remember(difficulty, seed, resetSignal) {
        mutableStateOf(generateSolvableBoard(gridSize, shuffleSteps, seed + resetSignal))
    }
    var moves by remember(difficulty, seed, resetSignal) { mutableIntStateOf(0) }
    var hintedTileIdx by remember(difficulty, seed, resetSignal) { mutableIntStateOf(-1) }
    var prevEmptyIdx by remember(difficulty, seed, resetSignal) { mutableIntStateOf(-1) }
    var completed by remember(difficulty, seed, resetSignal) { mutableStateOf(false) }

    LaunchedEffect(hintSignal) {
        if (hintSignal > 0 && !completed) {
            hintedTileIdx = findBestSlideMove(board, gridSize, prevEmptyIdx)
        }
    }

    val solvedCount = remember(board) {
        board.indices.count { idx ->
            val v = board[idx]
            v != 0 && v == idx + 1
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Moves: $moves",
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMonoFamily,
                color = ElectricCyan
            )
            Text(
                text = "Aligned: $solvedCount/${gridSize * gridSize - 1}",
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMonoFamily,
                color = EmeraldNeon
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(listOf(NeonPurple, ElectricCyan)),
                    shape = RoundedCornerShape(22.dp)
                )
                .padding(10.dp)
        ) {
            val spacing = 8.dp
            val tileSize = (maxWidth - spacing * (gridSize - 1)) / gridSize

            Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                for (r in 0 until gridSize) {
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                        for (c in 0 until gridSize) {
                            val idx = r * gridSize + c
                            val value = board[idx]
                            val isCorrect = value != 0 && value == idx + 1
                            val isHinted = idx == hintedTileIdx

                            val tileColor by animateColorAsState(
                                targetValue = when {
                                    value == 0 -> Color.Transparent
                                    isHinted -> SolarGold.copy(alpha = 0.35f)
                                    isCorrect -> EmeraldNeon.copy(alpha = 0.24f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                animationSpec = spring(),
                                label = "tile_color"
                            )

                            val borderBrush = when {
                                value == 0 -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                                isHinted -> Brush.linearGradient(listOf(SolarGold, ElectricCyan))
                                isCorrect -> Brush.linearGradient(listOf(EmeraldNeon, ElectricCyan))
                                else -> Brush.linearGradient(
                                    listOf(NeonPurple.copy(alpha = 0.65f), NeonBlue.copy(alpha = 0.65f))
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(tileSize)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tileColor)
                                    .then(
                                        if (value != 0) {
                                            Modifier.border(
                                                width = if (isHinted) 2.5.dp else 1.4.dp,
                                                brush = borderBrush,
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                        } else {
                                            Modifier.background(
                                                MaterialTheme.colorScheme.background.copy(alpha = 0.35f)
                                            )
                                        }
                                    )
                                    .clickable(enabled = !isPaused && !completed && value != 0) {
                                        val emptyIdx = board.indexOf(0)
                                        val nextBoard = trySlideLine(board, gridSize, idx, emptyIdx)
                                        if (nextBoard != null) {
                                            SoundEngine.playSlide()
                                            prevEmptyIdx = emptyIdx
                                            board = nextBoard
                                            moves++
                                            hintedTileIdx = -1
                                            if (isBoardSolved(nextBoard)) {
                                                completed = true
                                                val par = gridSize * gridSize * 3
                                                val base = (650 - (moves - par).coerceAtLeast(0) * 6).coerceAtLeast(220)
                                                onFinished(true, base)
                                            }
                                        } else {
                                            SoundEngine.playError()
                                        }
                                    }
                                    .testTag("slide_tile_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (value != 0) {
                                    Text(
                                        text = value.toString(),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = when (gridSize) {
                                            3 -> 30.sp
                                            4 -> 22.sp
                                            else -> 18.sp
                                        },
                                        color = when {
                                            isHinted -> SolarGold
                                            isCorrect -> ElectricCyan
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Tap any tile in line with the empty slot to slide",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun generateSolvableBoard(size: Int, steps: Int, seed: Long): List<Int> {
    val total = size * size
    val arr = IntArray(total) { if (it == total - 1) 0 else it + 1 }
    val rng = Random(seed)
    var emptyIdx = total - 1
    var lastEmpty = -1

    repeat(steps) {
        val r = emptyIdx / size
        val c = emptyIdx % size
        val neighbors = buildList {
            if (r > 0) add((r - 1) * size + c)
            if (r < size - 1) add((r + 1) * size + c)
            if (c > 0) add(r * size + (c - 1))
            if (c < size - 1) add(r * size + (c + 1))
        }.filter { it != lastEmpty }
        val next = neighbors[rng.nextInt(neighbors.size)]
        arr[emptyIdx] = arr[next]
        arr[next] = 0
        lastEmpty = emptyIdx
        emptyIdx = next
    }
    if (isBoardSolved(arr.toList())) {
        // Ensure not accidentally solved
        val swapIdx = if (emptyIdx > 0) emptyIdx - 1 else emptyIdx + 1
        arr[emptyIdx] = arr[swapIdx]
        arr[swapIdx] = 0
    }
    return arr.toList()
}

private fun trySlideLine(board: List<Int>, size: Int, tapIdx: Int, emptyIdx: Int): List<Int>? {
    val tr = tapIdx / size
    val tc = tapIdx % size
    val er = emptyIdx / size
    val ec = emptyIdx % size
    if (tr != er && tc != ec) return null
    val copy = board.toMutableList()
    if (tr == er) {
        val step = if (tc < ec) -1 else 1
        var cur = ec
        while (cur != tc) {
            val nxt = cur + step
            copy[er * size + cur] = copy[er * size + nxt]
            cur = nxt
        }
        copy[tapIdx] = 0
    } else {
        val step = if (tr < er) -1 else 1
        var cur = er
        while (cur != tr) {
            val nxt = cur + step
            copy[cur * size + ec] = copy[nxt * size + ec]
            cur = nxt
        }
        copy[tapIdx] = 0
    }
    return copy
}

private fun isBoardSolved(board: List<Int>): Boolean {
    for (i in 0 until board.size - 1) {
        if (board[i] != i + 1) return false
    }
    return board.last() == 0
}

private fun findBestSlideMove(board: List<Int>, size: Int, avoidIdx: Int): Int {
    val emptyIdx = board.indexOf(0)
    val er = emptyIdx / size
    val ec = emptyIdx % size
    val neighbors = buildList {
        if (er > 0) add((er - 1) * size + ec)
        if (er < size - 1) add((er + 1) * size + ec)
        if (ec > 0) add(er * size + (ec - 1))
        if (ec < size - 1) add(er * size + (ec + 1))
    }
    val candidates = neighbors.filter { it != avoidIdx }.ifEmpty { neighbors }
    return candidates.minByOrNull { tapIdx ->
        val next = trySlideLine(board, size, tapIdx, emptyIdx) ?: board
        manhattanSum(next, size)
    } ?: candidates.first()
}

private fun manhattanSum(board: List<Int>, size: Int): Int {
    var sum = 0
    for (i in board.indices) {
        val v = board[i]
        if (v != 0) {
            val targetIdx = v - 1
            sum += abs(i / size - targetIdx / size) + abs(i % size - targetIdx % size)
        }
    }
    return sum
}
