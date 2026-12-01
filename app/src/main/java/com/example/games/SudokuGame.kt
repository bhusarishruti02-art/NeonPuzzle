package com.example.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoundEngine
import com.example.model.Difficulty
import com.example.ui.theme.CrimsonNeon
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SolarGold
import kotlin.random.Random

private data class SudokuPuzzle(
    val givens: IntArray,
    val solution: IntArray,
)

@Composable
fun SudokuGame(
    difficulty: Difficulty,
    seed: Long,
    resetSignal: Int,
    hintSignal: Int,
    isPaused: Boolean,
    onFinished: (won: Boolean, baseScore: Int) -> Unit,
) {
    val puzzle = remember(difficulty, seed, resetSignal) {
        generateSudokuPuzzle(difficulty, seed + resetSignal)
    }

    var values by remember(difficulty, seed, resetSignal) {
        mutableStateOf(puzzle.givens.copyOf())
    }
    var notes by remember(difficulty, seed, resetSignal) {
        mutableStateOf(Array(81) { emptySet<Int>() })
    }
    var selectedCell by remember(difficulty, seed, resetSignal) { mutableIntStateOf(-1) }
    var notesMode by remember(difficulty, seed, resetSignal) { mutableStateOf(false) }
    var mistakes by remember(difficulty, seed, resetSignal) { mutableIntStateOf(0) }
    val maxMistakes = 5
    var completed by remember(difficulty, seed, resetSignal) { mutableStateOf(false) }

    LaunchedEffect(hintSignal) {
        if (hintSignal > 0 && !completed) {
            val target = if (selectedCell in 0..80 && puzzle.givens[selectedCell] == 0 && values[selectedCell] != puzzle.solution[selectedCell]) {
                selectedCell
            } else {
                (0 until 81).firstOrNull { values[it] != puzzle.solution[it] } ?: -1
            }
            if (target != -1) {
                val next = values.copyOf()
                next[target] = puzzle.solution[target]
                values = next
                selectedCell = target
                val nextNotes = notes.copyOf()
                nextNotes[target] = emptySet()
                notes = nextNotes
                if (next.contentEquals(puzzle.solution)) {
                    completed = true
                    onFinished(true, 800 - mistakes * 60)
                }
            }
        }
    }

    val selectedVal = if (selectedCell in 0..80) values[selectedCell] else 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Mistakes: $mistakes/$maxMistakes",
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMonoFamily,
                color = if (mistakes >= 3) CrimsonNeon else MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = if (notesMode) NeonPurple.copy(alpha = 0.28f) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, if (notesMode) ElectricCyan else MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .clickable(enabled = !isPaused && !completed) {
                        SoundEngine.playTap()
                        notesMode = !notesMode
                    }
                    .testTag("sudoku_notes_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Pencil Notes",
                        tint = if (notesMode) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (notesMode) "Notes ON" else "Notes OFF",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (notesMode) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 430.dp)
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(2.dp, ElectricCyan.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                .padding(3.dp)
        ) {
            val cellSize = maxWidth / 9f
            Column(modifier = Modifier.fillMaxSize()) {
                for (r in 0 until 9) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (c in 0 until 9) {
                            val idx = r * 9 + c
                            val value = values[idx]
                            val isGiven = puzzle.givens[idx] != 0
                            val isSelected = idx == selectedCell
                            val isPeer = selectedCell != -1 && (
                                selectedCell / 9 == r ||
                                    selectedCell % 9 == c ||
                                    ((selectedCell / 9) / 3 == r / 3 && (selectedCell % 9) / 3 == c / 3)
                                )
                            val isSameVal = selectedVal != 0 && value == selectedVal
                            val isError = value != 0 && value != puzzle.solution[idx]

                            val bg = when {
                                isSelected -> NeonPurple.copy(alpha = 0.45f)
                                isError -> CrimsonNeon.copy(alpha = 0.25f)
                                isSameVal -> ElectricCyan.copy(alpha = 0.22f)
                                isPeer -> NeonBlue.copy(alpha = 0.12f)
                                ((r / 3 + c / 3) % 2 == 0) -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f)
                                else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                            }

                            val rightBorder = if (c % 3 == 2 && c < 8) 2.dp else 0.5.dp
                            val bottomBorder = if (r % 3 == 2 && r < 8) 2.dp else 0.5.dp

                            Box(
                                modifier = Modifier
                                    .size(cellSize)
                                    .background(bg)
                                    .border(
                                        width = if (isSelected) 1.5.dp else 0.5.dp,
                                        color = if (isSelected) ElectricCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                    )
                                    .padding(end = rightBorder / 2, bottom = bottomBorder / 2)
                                    .clickable(enabled = !isPaused && !completed) {
                                        SoundEngine.playTap()
                                        selectedCell = idx
                                    }
                                    .testTag("sudoku_cell_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (value != 0) {
                                    Text(
                                        text = value.toString(),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = if (isGiven) FontWeight.Bold else FontWeight.SemiBold,
                                        fontSize = 18.sp,
                                        color = when {
                                            isError -> CrimsonNeon
                                            isGiven -> MaterialTheme.colorScheme.onSurface
                                            else -> ElectricCyan
                                        }
                                    )
                                } else if (notes[idx].isNotEmpty()) {
                                    Text(
                                        text = notes[idx].sorted().joinToString(""),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 8.sp,
                                        lineHeight = 9.sp,
                                        color = SolarGold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Number pad 1..9 + Erase
        Column(
            modifier = Modifier.widthIn(max = 430.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (num in 1..5) {
                    SudokuKeyButton(
                        label = num.toString(),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (!isPaused && !completed && selectedCell in 0..80 && puzzle.givens[selectedCell] == 0) {
                                handleSudokuInput(
                                    num = num,
                                    cell = selectedCell,
                                    notesMode = notesMode,
                                    values = values,
                                    notes = notes,
                                    solution = puzzle.solution,
                                    onValues = { values = it },
                                    onNotes = { notes = it },
                                    onMistake = {
                                        mistakes++
                                        if (mistakes >= maxMistakes) {
                                            completed = true
                                            onFinished(false, 120)
                                        }
                                    },
                                    onWin = {
                                        completed = true
                                        onFinished(true, (820 - mistakes * 70).coerceAtLeast(250))
                                    }
                                )
                            }
                        }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (num in 6..9) {
                    SudokuKeyButton(
                        label = num.toString(),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (!isPaused && !completed && selectedCell in 0..80 && puzzle.givens[selectedCell] == 0) {
                                handleSudokuInput(
                                    num = num,
                                    cell = selectedCell,
                                    notesMode = notesMode,
                                    values = values,
                                    notes = notes,
                                    solution = puzzle.solution,
                                    onValues = { values = it },
                                    onNotes = { notes = it },
                                    onMistake = {
                                        mistakes++
                                        if (mistakes >= maxMistakes) {
                                            completed = true
                                            onFinished(false, 120)
                                        }
                                    },
                                    onWin = {
                                        completed = true
                                        onFinished(true, (820 - mistakes * 70).coerceAtLeast(250))
                                    }
                                )
                            }
                        }
                    )
                }
                Button(
                    onClick = {
                        if (!isPaused && !completed && selectedCell in 0..80 && puzzle.givens[selectedCell] == 0) {
                            SoundEngine.playTap()
                            val next = values.copyOf()
                            next[selectedCell] = 0
                            values = next
                            val nextNotes = notes.copyOf()
                            nextNotes[selectedCell] = emptySet()
                            notes = nextNotes
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonNeon.copy(alpha = 0.2f),
                        contentColor = CrimsonNeon
                    ),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sudoku_erase")
                ) {
                    Icon(Icons.Filled.Backspace, contentDescription = "Erase")
                }
            }
        }
    }
}

@Composable
private fun SudokuKeyButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.45f)),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .height(48.dp)
            .testTag("sudoku_key_$label")
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
        )
    }
}

private fun handleSudokuInput(
    num: Int,
    cell: Int,
    notesMode: Boolean,
    values: IntArray,
    notes: Array<Set<Int>>,
    solution: IntArray,
    onValues: (IntArray) -> Unit,
    onNotes: (Array<Set<Int>>) -> Unit,
    onMistake: () -> Unit,
    onWin: () -> Unit,
) {
    if (notesMode) {
        SoundEngine.playTap()
        val nextNotes = notes.copyOf()
        val cur = nextNotes[cell]
        nextNotes[cell] = if (num in cur) cur - num else cur + num
        onNotes(nextNotes)
        return
    }
    val next = values.copyOf()
    next[cell] = num
    onValues(next)
    val nextNotes = notes.copyOf()
    nextNotes[cell] = emptySet()
    onNotes(nextNotes)

    if (num != solution[cell]) {
        SoundEngine.playError()
        onMistake()
    } else {
        SoundEngine.playMatch()
        if (next.contentEquals(solution)) {
            onWin()
        }
    }
}

private fun generateSudokuPuzzle(difficulty: Difficulty, seed: Long): SudokuPuzzle {
    val rng = Random(seed)
    val base = Array(9) { r ->
        IntArray(9) { c ->
            ((r * 3 + r / 3 + c) % 9) + 1
        }
    }
    // Permute digits 1..9
    val digits = (1..9).shuffled(rng)
    for (r in 0 until 9) {
        for (c in 0 until 9) {
            base[r][c] = digits[base[r][c] - 1]
        }
    }
    // Shuffle rows within bands
    for (band in 0 until 3) {
        val perm = (0..2).shuffled(rng)
        val copy = Array(3) { i -> base[band * 3 + perm[i]].copyOf() }
        for (i in 0 until 3) base[band * 3 + i] = copy[i]
    }
    // Shuffle cols within bands
    for (band in 0 until 3) {
        val perm = (0..2).shuffled(rng)
        for (r in 0 until 9) {
            val rowSlice = IntArray(3) { i -> base[r][band * 3 + perm[i]] }
            for (i in 0 until 3) base[r][band * 3 + i] = rowSlice[i]
        }
    }

    val solution = IntArray(81) { idx -> base[idx / 9][idx % 9] }
    val givensCount = when (difficulty) {
        Difficulty.EASY -> 46
        Difficulty.MEDIUM -> 36
        Difficulty.HARD -> 28
        Difficulty.EXPERT -> 23
    }
    val givens = solution.copyOf()
    val indices = (0 until 81).shuffled(rng)
    val removeCount = 81 - givensCount
    for (i in 0 until removeCount) {
        givens[indices[i]] = 0
    }
    return SudokuPuzzle(givens = givens, solution = solution)
}
