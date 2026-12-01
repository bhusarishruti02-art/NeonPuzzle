package com.example.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.SoundEngine
import com.example.model.Difficulty
import com.example.ui.components.NeonGlassCard
import com.example.ui.theme.CrimsonNeon
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SolarGold
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class BrainQuestion(
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val clue: String,
)

@Composable
fun BrainTeaserGame(
    difficulty: Difficulty,
    seed: Long,
    resetSignal: Int,
    hintSignal: Int,
    isPaused: Boolean,
    onFinished: (won: Boolean, baseScore: Int) -> Unit,
) {
    val totalRounds = 5
    val questions = remember(difficulty, seed, resetSignal) {
        buildBrainTeasers(difficulty, seed + resetSignal, totalRounds)
    }

    var round by remember(difficulty, seed, resetSignal) { mutableIntStateOf(0) }
    var lives by remember(difficulty, seed, resetSignal) { mutableIntStateOf(3) }
    var score by remember(difficulty, seed, resetSignal) { mutableIntStateOf(0) }
    var selectedIdx by remember(difficulty, seed, resetSignal) { mutableIntStateOf(-1) }
    var eliminatedIndices by remember(difficulty, seed, resetSignal) { mutableStateOf(emptySet<Int>()) }
    var showClue by remember(difficulty, seed, resetSignal) { mutableStateOf(false) }
    var completed by remember(difficulty, seed, resetSignal) { mutableStateOf(false) }

    LaunchedEffect(hintSignal) {
        if (hintSignal > 0 && !completed && selectedIdx == -1) {
            val q = questions[round]
            val wrong = q.options.indices.filter { it != q.correctIndex && it !in eliminatedIndices }
            eliminatedIndices = eliminatedIndices + wrong.take(2)
            showClue = true
        }
    }

    LaunchedEffect(selectedIdx) {
        if (selectedIdx != -1 && !completed) {
            val q = questions[round]
            val isCorrect = selectedIdx == q.correctIndex
            delay(750)
            if (isCorrect) {
                score += 140
            } else {
                lives--
            }
            if (lives <= 0) {
                completed = true
                onFinished(false, score)
            } else if (round + 1 >= totalRounds) {
                completed = true
                onFinished(true, score + lives * 50)
            } else {
                round++
                selectedIdx = -1
                eliminatedIndices = emptySet()
                showClue = false
            }
        }
    }

    val currentQ = questions[round]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Round ${round + 1}/$totalRounds",
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = JetBrainsMonoFamily,
                    color = ElectricCyan
                )
                Text(
                    text = "❤️".repeat(lives.coerceAtLeast(0)) + "🖤".repeat((3 - lives).coerceAtLeast(0)),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (round + 1f) / totalRounds },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = ElectricCyan,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )

            Spacer(modifier = Modifier.height(18.dp))

            NeonGlassCard(
                modifier = Modifier.fillMaxWidth(),
                glowStart = NeonPurple,
                glowEnd = ElectricCyan
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = currentQ.prompt,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (showClue) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = SolarGold.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "Hint: ${currentQ.clue}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SolarGold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            currentQ.options.forEachIndexed { idx, opt ->
                val isEliminated = idx in eliminatedIndices
                val isSelected = idx == selectedIdx
                val isCorrect = idx == currentQ.correctIndex
                val bgColor = when {
                    selectedIdx != -1 && isCorrect -> EmeraldNeon.copy(alpha = 0.25f)
                    isSelected && !isCorrect -> CrimsonNeon.copy(alpha = 0.25f)
                    isEliminated -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
                }
                val borderColor = when {
                    selectedIdx != -1 && isCorrect -> EmeraldNeon
                    isSelected && !isCorrect -> CrimsonNeon
                    isEliminated -> MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    else -> NeonPurple.copy(alpha = 0.55f)
                }

                Button(
                    onClick = {
                        if (!isPaused && !completed && selectedIdx == -1 && !isEliminated) {
                            selectedIdx = idx
                            if (idx == currentQ.correctIndex) SoundEngine.playMatch()
                            else SoundEngine.playError()
                        }
                    },
                    enabled = !isPaused && !isEliminated && selectedIdx == -1,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = bgColor,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        disabledContainerColor = bgColor,
                        disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(
                            alpha = if (isEliminated) 0.35f else 1f
                        )
                    ),
                    border = BorderStroke(1.4.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .height(54.dp)
                        .testTag("brain_option_$idx")
                ) {
                    Text(
                        text = opt,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private fun buildBrainTeasers(difficulty: Difficulty, seed: Long, count: Int): List<BrainQuestion> {
    val rng = Random(seed)
    val bank = when (difficulty) {
        Difficulty.EASY -> listOf(
            BrainQuestion("If 3 cats catch 3 mice in 3 minutes, how many minutes does 1 cat take to catch 1 mouse?", listOf("1 minute", "3 minutes", "9 minutes", "6 minutes"), 1, "Each cat works at the same time in parallel."),
            BrainQuestion("What comes next in the sequence: 2, 6, 12, 20, 30, ?", listOf("40", "42", "36", "44"), 1, "Add consecutive even numbers: +4, +6, +8, +10..."),
            BrainQuestion("A bat and ball cost $1.10 total. The bat costs $1.00 more than the ball. How much does the ball cost?", listOf("$0.10", "$0.05", "$0.15", "$0.01"), 1, "If ball = x, then x + (x + 1.00) = 1.10."),
            BrainQuestion("Which month has 28 days?", listOf("Only February", "February in leap years", "All 12 months", "December"), 2, "Every month has at least 28 days!"),
            BrainQuestion("You overtake the person in 2nd place in a race. What place are you in now?", listOf("1st place", "2nd place", "3rd place", "4th place"), 1, "You took the spot of the runner you passed.")
        )
        Difficulty.MEDIUM -> listOf(
            BrainQuestion("Find the missing number: 4, 9, 19, 39, 79, ?", listOf("159", "149", "169", "129"), 0, "Each term is (previous × 2) + 1."),
            BrainQuestion("A clock shows 3:15. What is the angle between the hour and minute hands?", listOf("0°", "7.5°", "15°", "22.5°"), 1, "At 3:15, the hour hand moved a quarter of the way past 3."),
            BrainQuestion("If DAY = 30 and NIGHT = 58, what is DUSK? (A=1..Z=26)", listOf("51", "55", "48", "62"), 1, "Sum the alphabet positions: D(4)+U(21)+S(19)+K(11)."),
            BrainQuestion("Lily pads double in size every day. If a pond is full on Day 48, when was it half full?", listOf("Day 24", "Day 47", "Day 46", "Day 36"), 1, "Doubling once from half fills the pond."),
            BrainQuestion("A farmer has 17 sheep. All but 9 run away. How many sheep remain?", listOf("8", "9", "17", "0"), 1, "Read 'all but 9' carefully.")
        )
        Difficulty.HARD -> listOf(
            BrainQuestion("Sequence: 1, 1, 2, 3, 5, 8, 13, 21, ?", listOf("32", "34", "35", "31"), 1, "Fibonacci: sum of the previous two numbers."),
            BrainQuestion("In a room of 5 people, everyone shakes hands with everyone else once. Total handshakes?", listOf("10", "15", "20", "25"), 0, "Formula: n(n - 1) / 2."),
            BrainQuestion("If 5 machines take 5 minutes to make 5 widgets, how long for 100 machines to make 100 widgets?", listOf("100 minutes", "20 minutes", "5 minutes", "1 minute"), 2, "Each machine makes 1 widget in 5 minutes."),
            BrainQuestion("What 3-digit number has digits summing to 15, tens digit double the hundreds, and ones digit 3?", listOf("483", "363", "243", "573"), 0, "Check: 4 + 8 + 3 = 15, and 8 = 2 × 4."),
            BrainQuestion("Solve: 8 ÷ 2(2 + 2) using standard left-to-right order of operations:", listOf("1", "16", "8", "4"), 1, "Evaluate parentheses first: 8 ÷ 2 × 4 left-to-right.")
        )
        Difficulty.EXPERT -> listOf(
            BrainQuestion("If 2★3 = 13, 3★4 = 25, 4★5 = 41, what is 5★6?", listOf("55", "61", "65", "59"), 1, "Operation rule: a² + b²."),
            BrainQuestion("A 3×3×3 cube is painted blue outside and cut into 27 unit cubes. How many cubes have NO paint?", listOf("0", "1", "6", "8"), 1, "Only the single center cube is completely interior."),
            BrainQuestion("Next in sequence: 2, 3, 5, 9, 17, 33, ?", listOf("63", "65", "67", "61"), 1, "Differences double each step: +1, +2, +4, +8, +16, +32."),
            BrainQuestion("Three switches control 3 bulbs in a closed room. Minimum trips into the room to map all 3?", listOf("1 trip", "2 trips", "3 trips", "4 trips"), 0, "Use heat! Turn switch 1 on for 5 mins, off, turn 2 on, enter."),
            BrainQuestion("What is the remainder when 2¹⁰ is divided by 7?", listOf("1", "2", "4", "6"), 1, "2³ = 8 ≡ 1 (mod 7), so 2¹⁰ = (2³)³ × 2.")
        )
    }

    // Add 2 dynamic seeded arithmetic/cipher teasers and pick `count`
    val a = rng.nextInt(4, 15)
    val b = rng.nextInt(3, 12)
    val ans = a * b + a
    val dynamic1 = BrainQuestion(
        prompt = "Crack the neon cipher: If ${a}⊕${b} = $ans and 2⊕5 = 12, what is ${a + 2}⊕${b + 1}?",
        options = listOf(
            ((a + 2) * (b + 1) + (a + 2)).toString(),
            ((a + 2) * (b + 1) + b).toString(),
            ((a + 2) + (b + 1) * 3).toString(),
            ((a + 2) * (b + 1)).toString(),
        ).shuffled(rng).let { shuffled ->
            return@let shuffled
        },
        correctIndex = 0,
        clue = "Formula is x × y + x."
    )
    // Fix correctIndex after shuffle
    val targetStr = ((a + 2) * (b + 1) + (a + 2)).toString()
    val dynOptions = listOf(
        targetStr,
        ((a + 2) * (b + 1) + b + 3).toString(),
        ((a + 2) * (b + 1) - 2).toString(),
        ((a + 2) + (b + 1) * 4).toString(),
    ).distinct().let { list ->
        if (list.size < 4) listOf(targetStr, (targetStr.toInt() + 4).toString(), (targetStr.toInt() - 3).toString(), (targetStr.toInt() + 9).toString())
        else list
    }.shuffled(rng)
    val fixedDynamic = dynamic1.copy(
        options = dynOptions,
        correctIndex = dynOptions.indexOf(targetStr)
    )

    return (bank.shuffled(rng).take(count - 1) + fixedDynamic).shuffled(rng)
}
