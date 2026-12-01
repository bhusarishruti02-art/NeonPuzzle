package com.example.games

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.audio.SoundEngine
import com.example.model.Difficulty
import com.example.ui.theme.CyberPink
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SolarGold
import kotlin.random.Random

private data class MosaicCell(
    val shapeType: Int, // 0=circle, 1=diamond, 2=triangle, 3=square
    val color: Color,
    val rotationDeg: Float,
    val hasCenterDot: Boolean,
)

private data class DifferencePuzzle(
    val gridSize: Int,
    val leftGrid: List<MosaicCell>,
    val rightGrid: List<MosaicCell>,
    val diffIndices: Set<Int>,
)

@Composable
fun FindDifferenceGame(
    difficulty: Difficulty,
    seed: Long,
    resetSignal: Int,
    hintSignal: Int,
    isPaused: Boolean,
    onFinished: (won: Boolean, baseScore: Int) -> Unit,
) {
    val puzzle = remember(difficulty, seed, resetSignal) {
        generateDifferencePuzzle(difficulty, seed + resetSignal)
    }

    var foundIndices by remember(difficulty, seed, resetSignal) { mutableStateOf(emptySet<Int>()) }
    var hintedIdx by remember(difficulty, seed, resetSignal) { mutableIntStateOf(-1) }
    var lives by remember(difficulty, seed, resetSignal) { mutableIntStateOf(5) }
    var completed by remember(difficulty, seed, resetSignal) { mutableStateOf(false) }

    LaunchedEffect(hintSignal) {
        if (hintSignal > 0 && !completed) {
            hintedIdx = puzzle.diffIndices.firstOrNull { it !in foundIndices } ?: -1
        }
    }

    val handleTap: (Int) -> Unit = { idx ->
        if (!isPaused && !completed && idx !in foundIndices) {
            if (idx in puzzle.diffIndices) {
                SoundEngine.playMatch()
                val nextFound = foundIndices + idx
                foundIndices = nextFound
                if (hintedIdx == idx) hintedIdx = -1
                if (nextFound.size == puzzle.diffIndices.size) {
                    completed = true
                    onFinished(true, 620 + lives * 45)
                }
            } else {
                SoundEngine.playError()
                lives--
                if (lives <= 0) {
                    completed = true
                    onFinished(false, foundIndices.size * 70)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Found: ${foundIndices.size}/${puzzle.diffIndices.size}",
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMonoFamily,
                color = ElectricCyan
            )
            Text(
                text = "❤️".repeat(lives.coerceAtLeast(0)) + "🖤".repeat((5 - lives).coerceAtLeast(0)),
                style = MaterialTheme.typography.titleMedium
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
        ) {
            val sideBySide = maxWidth >= 560.dp
            if (sideBySide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    MosaicBoard(
                        title = "MATRIX A",
                        gridSize = puzzle.gridSize,
                        cells = puzzle.leftGrid,
                        foundIndices = foundIndices,
                        hintedIdx = hintedIdx,
                        onTap = handleTap,
                        modifier = Modifier.weight(1f)
                    )
                    MosaicBoard(
                        title = "MATRIX B",
                        gridSize = puzzle.gridSize,
                        cells = puzzle.rightGrid,
                        foundIndices = foundIndices,
                        hintedIdx = hintedIdx,
                        onTap = handleTap,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MosaicBoard(
                        title = "MATRIX A",
                        gridSize = puzzle.gridSize,
                        cells = puzzle.leftGrid,
                        foundIndices = foundIndices,
                        hintedIdx = hintedIdx,
                        onTap = handleTap,
                        modifier = Modifier.widthIn(max = 310.dp).fillMaxWidth()
                    )
                    MosaicBoard(
                        title = "MATRIX B — Tap any anomaly",
                        gridSize = puzzle.gridSize,
                        cells = puzzle.rightGrid,
                        foundIndices = foundIndices,
                        hintedIdx = hintedIdx,
                        onTap = handleTap,
                        modifier = Modifier.widthIn(max = 310.dp).fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun MosaicBoard(
    title: String,
    gridSize: Int,
    cells: List<MosaicCell>,
    foundIndices: Set<Int>,
    hintedIdx: Int,
    onTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
                .border(1.4.dp, NeonPurple.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                .padding(6.dp)
        ) {
            val gap = 4.dp
            val cellSize = (maxWidth - gap * (gridSize - 1)) / gridSize
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                for (r in 0 until gridSize) {
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        for (c in 0 until gridSize) {
                            val idx = r * gridSize + c
                            val cell = cells[idx]
                            val isFound = idx in foundIndices
                            val isHint = idx == hintedIdx
                            Box(
                                modifier = Modifier
                                    .size(cellSize)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            isFound -> EmeraldNeon.copy(alpha = 0.22f)
                                            isHint -> SolarGold.copy(alpha = 0.24f)
                                            else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                                        }
                                    )
                                    .border(
                                        width = if (isFound || isHint) 2.dp else 0.6.dp,
                                        color = when {
                                            isFound -> EmeraldNeon
                                            isHint -> SolarGold
                                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                        },
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { onTap(idx) }
                                    .testTag("diff_cell_$idx")
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
                                    drawMosaicGlyph(cell)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawMosaicGlyph(cell: MosaicCell) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = minOf(size.width, size.height) * 0.36f
    rotate(degrees = cell.rotationDeg, pivot = Offset(cx, cy)) {
        when (cell.shapeType) {
            0 -> drawCircle(color = cell.color, radius = r, style = Stroke(width = 4f))
            1 -> {
                val p = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r, cy)
                    lineTo(cx, cy + r)
                    lineTo(cx - r, cy)
                    close()
                }
                drawPath(p, color = cell.color, style = Stroke(width = 4f))
            }
            2 -> {
                val p = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r, cy + r * 0.85f)
                    lineTo(cx - r, cy + r * 0.85f)
                    close()
                }
                drawPath(p, color = cell.color, style = Stroke(width = 4f))
            }
            else -> {
                drawRect(
                    color = cell.color,
                    topLeft = Offset(cx - r * 0.8f, cy - r * 0.8f),
                    size = Size(r * 1.6f, r * 1.6f),
                    style = Stroke(width = 4f)
                )
            }
        }
    }
    if (cell.hasCenterDot) {
        drawCircle(color = cell.color, radius = r * 0.28f, center = Offset(cx, cy))
    }
}

private fun generateDifferencePuzzle(difficulty: Difficulty, seed: Long): DifferencePuzzle {
    val rng = Random(seed)
    val gridSize = when (difficulty) {
        Difficulty.EASY -> 4
        Difficulty.MEDIUM -> 5
        Difficulty.HARD -> 6
        Difficulty.EXPERT -> 6
    }
    val diffCount = when (difficulty) {
        Difficulty.EASY -> 3
        Difficulty.MEDIUM -> 5
        Difficulty.HARD -> 6
        Difficulty.EXPERT -> 8
    }
    val colors = listOf(ElectricCyan, NeonPurple, CyberPink, SolarGold, EmeraldNeon, NeonBlue)
    val total = gridSize * gridSize
    val left = List(total) {
        MosaicCell(
            shapeType = rng.nextInt(4),
            color = colors[rng.nextInt(colors.size)],
            rotationDeg = listOf(0f, 45f, 90f, 180f)[rng.nextInt(4)],
            hasCenterDot = rng.nextBoolean()
        )
    }
    val diffIndices = (0 until total).shuffled(rng).take(diffCount).toSet()
    val right = left.mapIndexed { idx, cell ->
        if (idx !in diffIndices) cell
        else {
            when (rng.nextInt(3)) {
                0 -> cell.copy(shapeType = (cell.shapeType + 1 + rng.nextInt(3)) % 4)
                1 -> {
                    val altColors = colors.filter { it != cell.color }
                    cell.copy(color = altColors[rng.nextInt(altColors.size)])
                }
                else -> cell.copy(hasCenterDot = !cell.hasCenterDot)
            }
        }
    }
    return DifferencePuzzle(gridSize, left, right, diffIndices)
}
