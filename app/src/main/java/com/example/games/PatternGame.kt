package com.example.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.SoundEngine
import com.example.model.Difficulty
import com.example.ui.theme.CrimsonNeon
import com.example.ui.theme.CyberPink
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SolarGold
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class PatternGlyph(
    val shape: Int, // 0=circle, 1=triangle, 2=square
    val color: Color,
    val count: Int, // 1..3
    val filled: Boolean,
)

private data class PatternRound(
    val matrix: List<PatternGlyph?>, // 9 items, index 8 is null (?)
    val options: List<PatternGlyph>,
    val correctIndex: Int,
    val ruleHint: String,
)

@Composable
fun PatternGame(
    difficulty: Difficulty,
    seed: Long,
    resetSignal: Int,
    hintSignal: Int,
    isPaused: Boolean,
    onFinished: (won: Boolean, baseScore: Int) -> Unit,
) {
    val totalRounds = 5
    val rounds = remember(difficulty, seed, resetSignal) {
        buildPatternRounds(difficulty, seed + resetSignal, totalRounds)
    }

    var roundIdx by remember(difficulty, seed, resetSignal) { mutableIntStateOf(0) }
    var lives by remember(difficulty, seed, resetSignal) { mutableIntStateOf(3) }
    var score by remember(difficulty, seed, resetSignal) { mutableIntStateOf(0) }
    var selectedOpt by remember(difficulty, seed, resetSignal) { mutableIntStateOf(-1) }
    var eliminatedOpts by remember(difficulty, seed, resetSignal) { mutableStateOf(emptySet<Int>()) }
    var showHint by remember(difficulty, seed, resetSignal) { mutableStateOf(false) }
    var completed by remember(difficulty, seed, resetSignal) { mutableStateOf(false) }

    LaunchedEffect(hintSignal) {
        if (hintSignal > 0 && !completed && selectedOpt == -1) {
            val r = rounds[roundIdx]
            val wrong = r.options.indices.filter { it != r.correctIndex && it !in eliminatedOpts }
            eliminatedOpts = eliminatedOpts + wrong.take(2)
            showHint = true
        }
    }

    LaunchedEffect(selectedOpt) {
        if (selectedOpt != -1 && !completed) {
            val r = rounds[roundIdx]
            val isCorrect = selectedOpt == r.correctIndex
            delay(700)
            if (isCorrect) score += 150 else lives--
            if (lives <= 0) {
                completed = true
                onFinished(false, score)
            } else if (roundIdx + 1 >= totalRounds) {
                completed = true
                onFinished(true, score + lives * 50)
            } else {
                roundIdx++
                selectedOpt = -1
                eliminatedOpts = emptySet()
                showHint = false
            }
        }
    }

    val current = rounds[roundIdx]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Matrix ${roundIdx + 1}/$totalRounds",
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMonoFamily,
                color = ElectricCyan
            )
            Text(
                text = "❤️".repeat(lives.coerceAtLeast(0)) + "🖤".repeat((3 - lives).coerceAtLeast(0)),
                style = MaterialTheme.typography.titleMedium
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 3x3 Matrix
        Column(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
                .border(1.4.dp, NeonPurple.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (r in 0 until 3) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (c in 0 until 3) {
                        val cell = current.matrix[r * 3 + c]
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (cell == null) ElectricCyan.copy(alpha = 0.14f)
                                    else MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                                )
                                .border(
                                    width = if (cell == null) 2.dp else 1.dp,
                                    color = if (cell == null) ElectricCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (cell == null) {
                                Text(
                                    text = "?",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = ElectricCyan
                                )
                            } else {
                                Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                                    drawPatternGlyph(cell)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showHint) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                color = SolarGold.copy(alpha = 0.16f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.5f)),
                modifier = Modifier.widthIn(max = 420.dp)
            ) {
                Text(
                    text = "Hint: ${current.ruleHint}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SolarGold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Choose the missing tile:",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            current.options.forEachIndexed { idx, opt ->
                val isEliminated = idx in eliminatedOpts
                val isSelected = idx == selectedOpt
                val isCorrect = idx == current.correctIndex
                val borderCol = when {
                    selectedOpt != -1 && isCorrect -> EmeraldNeon
                    isSelected && !isCorrect -> CrimsonNeon
                    isEliminated -> MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    else -> ElectricCyan.copy(alpha = 0.6f)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isEliminated) MaterialTheme.colorScheme.surface.copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                        .border(2.dp, borderCol, RoundedCornerShape(14.dp))
                        .clickable(enabled = !isPaused && !completed && !isEliminated && selectedOpt == -1) {
                            selectedOpt = idx
                            if (idx == current.correctIndex) SoundEngine.playMatch()
                            else SoundEngine.playError()
                        }
                        .testTag("pattern_option_$idx"),
                    contentAlignment = Alignment.Center
                ) {
                    if (!isEliminated) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                            drawPatternGlyph(opt)
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawPatternGlyph(glyph: PatternGlyph) {
    val centers = when (glyph.count) {
        1 -> listOf(Offset(size.width / 2f, size.height / 2f))
        2 -> listOf(
            Offset(size.width * 0.32f, size.height / 2f),
            Offset(size.width * 0.68f, size.height / 2f)
        )
        else -> listOf(
            Offset(size.width * 0.5f, size.height * 0.28f),
            Offset(size.width * 0.28f, size.height * 0.72f),
            Offset(size.width * 0.72f, size.height * 0.72f)
        )
    }
    val radius = when (glyph.count) {
        1 -> minOf(size.width, size.height) * 0.34f
        2 -> minOf(size.width, size.height) * 0.17f
        else -> minOf(size.width, size.height) * 0.15f
    }

    centers.forEach { c ->
        when (glyph.shape) {
            0 -> {
                if (glyph.filled) drawCircle(glyph.color, radius = radius, center = c)
                else drawCircle(glyph.color, radius = radius, center = c, style = Stroke(width = 4f))
            }
            1 -> {
                val p = Path().apply {
                    moveTo(c.x, c.y - radius)
                    lineTo(c.x + radius, c.y + radius * 0.85f)
                    lineTo(c.x - radius, c.y + radius * 0.85f)
                    close()
                }
                if (glyph.filled) drawPath(p, glyph.color)
                else drawPath(p, glyph.color, style = Stroke(width = 4f))
            }
            else -> {
                val topLeft = Offset(c.x - radius * 0.85f, c.y - radius * 0.85f)
                val sz = Size(radius * 1.7f, radius * 1.7f)
                if (glyph.filled) drawRect(glyph.color, topLeft = topLeft, size = sz)
                else drawRect(glyph.color, topLeft = topLeft, size = sz, style = Stroke(width = 4f))
            }
        }
    }
}

private fun buildPatternRounds(difficulty: Difficulty, seed: Long, count: Int): List<PatternRound> {
    val rng = Random(seed)
    val palette = listOf(ElectricCyan, CyberPink, SolarGold)
    return List(count) { roundIdx ->
        val shapeOrder = (0..2).shuffled(rng)
        val colorOrder = palette.shuffled(rng)
        val countOrder = listOf(1, 2, 3).shuffled(rng)
        val fillPattern = difficulty == Difficulty.HARD || difficulty == Difficulty.EXPERT

        val matrix = mutableListOf<PatternGlyph?>()
        lateinit var answer: PatternGlyph
        for (r in 0 until 3) {
            for (c in 0 until 3) {
                val shape = shapeOrder[(r + c) % 3]
                val col = colorOrder[r]
                val cnt = countOrder[c]
                val filled = if (fillPattern) ((r + c) % 2 == 0) else true
                val g = PatternGlyph(shape, col, cnt, filled)
                if (r == 2 && c == 2) answer = g
                matrix.add(if (r == 2 && c == 2) null else g)
            }
        }

        val distractors = mutableListOf<PatternGlyph>()
        while (distractors.size < 3) {
            val cand = PatternGlyph(
                shape = rng.nextInt(3),
                color = colorOrder[rng.nextInt(3)],
                count = rng.nextInt(1, 4),
                filled = if (fillPattern) rng.nextBoolean() else true
            )
            if (cand != answer && cand !in distractors) distractors.add(cand)
        }
        val opts = (distractors + answer).shuffled(rng)
        val hint = if (fillPattern) {
            "Row sets color, column sets count (1-3), shapes cycle diagonally, fill alternates."
        } else {
            "Each row shares one color, each column shares one count, and each row has all 3 shapes."
        }
        PatternRound(
            matrix = matrix,
            options = opts,
            correctIndex = opts.indexOf(answer),
            ruleHint = hint
        )
    }
}
