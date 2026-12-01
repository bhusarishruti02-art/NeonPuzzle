package com.example.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SolarGold
import kotlin.random.Random

private data class SecretWordEntry(val word: String, val clue: String)

private enum class LetterEval { NONE, ABSENT, PRESENT, CORRECT }

@Composable
fun WordPuzzleGame(
    difficulty: Difficulty,
    seed: Long,
    resetSignal: Int,
    hintSignal: Int,
    isPaused: Boolean,
    onFinished: (won: Boolean, baseScore: Int) -> Unit,
) {
    val wordLength = if (difficulty == Difficulty.HARD || difficulty == Difficulty.EXPERT) 6 else 5
    val maxAttempts = 6
    val secret = remember(difficulty, seed, resetSignal) {
        pickWordForSeed(wordLength, seed + resetSignal)
    }

    var guesses by remember(difficulty, seed, resetSignal) { mutableStateOf<List<String>>(emptyList()) }
    var currentGuess by remember(difficulty, seed, resetSignal) { mutableStateOf("") }
    var hintedLetters by remember(difficulty, seed, resetSignal) { mutableStateOf<Map<Int, Char>>(emptyMap()) }
    var statusMessage by remember(difficulty, seed, resetSignal) { mutableStateOf("Clue: ${secret.clue}") }
    var completed by remember(difficulty, seed, resetSignal) { mutableStateOf(false) }

    LaunchedEffect(hintSignal) {
        if (hintSignal > 0 && !completed) {
            val unrevealed = (0 until wordLength).filter { pos ->
                pos !in hintedLetters && guesses.none { g -> g.getOrNull(pos) == secret.word[pos] }
            }
            if (unrevealed.isNotEmpty()) {
                val pos = unrevealed.first()
                hintedLetters = hintedLetters + (pos to secret.word[pos])
                statusMessage = "Hint: Letter #${pos + 1} is '${secret.word[pos]}'!"
            }
        }
    }

    val keyStates = remember(guesses, secret) {
        val map = mutableMapOf<Char, LetterEval>()
        guesses.forEach { guess ->
            val eval = evaluateGuess(guess, secret.word)
            guess.forEachIndexed { idx, ch ->
                val prev = map[ch] ?: LetterEval.NONE
                val next = eval[idx]
                if (next.ordinal > prev.ordinal) map[ch] = next
            }
        }
        map
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            color = NeonPurple.copy(alpha = 0.16f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
        ) {
            Text(
                text = statusMessage,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = ElectricCyan,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Letter Grid
        Column(
            modifier = Modifier.widthIn(max = 380.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            for (row in 0 until maxAttempts) {
                val rowWord = when {
                    row < guesses.size -> guesses[row]
                    row == guesses.size -> currentGuess
                    else -> ""
                }
                val eval = if (row < guesses.size) evaluateGuess(rowWord, secret.word) else List(wordLength) { LetterEval.NONE }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (col in 0 until wordLength) {
                        val typedChar = rowWord.getOrNull(col)
                        val hintChar = if (row == guesses.size && typedChar == null) hintedLetters[col] else null
                        val displayChar = typedChar ?: hintChar

                        val cellBg = when (eval[col]) {
                            LetterEval.CORRECT -> EmeraldNeon.copy(alpha = 0.85f)
                            LetterEval.PRESENT -> SolarGold.copy(alpha = 0.85f)
                            LetterEval.ABSENT -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.45f)
                            LetterEval.NONE -> if (hintChar != null) ElectricCyan.copy(alpha = 0.18f)
                            else MaterialTheme.colorScheme.surfaceVariant
                        }
                        val border = when {
                            eval[col] != LetterEval.NONE -> Color.Transparent
                            hintChar != null -> ElectricCyan
                            row == guesses.size && col == currentGuess.length -> NeonPurple
                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                        }
                        val boxSize = if (wordLength == 6) 46.dp else 52.dp

                        Box(
                            modifier = Modifier
                                .size(boxSize)
                                .clip(RoundedCornerShape(10.dp))
                                .background(cellBg)
                                .border(1.5.dp, border, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = displayChar?.toString() ?: "",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = when {
                                    eval[col] == LetterEval.CORRECT || eval[col] == LetterEval.PRESENT -> Color(0xFF090714)
                                    hintChar != null -> ElectricCyan.copy(alpha = 0.7f)
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Custom Neon QWERTY Keyboard
        val keyboardRows = listOf(
            "QWERTYUIOP",
            "ASDFGHJKL",
            "ZXCVBNM"
        )
        Column(
            modifier = Modifier.widthIn(max = 460.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            keyboardRows.forEachIndexed { rIdx, rowChars ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                ) {
                    if (rIdx == 2) {
                        Button(
                            onClick = {
                                if (!isPaused && !completed && currentGuess.length == wordLength) {
                                    val submitted = currentGuess
                                    val nextGuesses = guesses + submitted
                                    guesses = nextGuesses
                                    currentGuess = ""
                                    if (submitted == secret.word) {
                                        SoundEngine.playVictory()
                                        completed = true
                                        onFinished(true, 760 - (nextGuesses.size - 1) * 90)
                                    } else if (nextGuesses.size >= maxAttempts) {
                                        SoundEngine.playError()
                                        statusMessage = "Secret word was: ${secret.word}"
                                        completed = true
                                        onFinished(false, 100)
                                    } else {
                                        SoundEngine.playSlide()
                                    }
                                } else {
                                    SoundEngine.playError()
                                }
                            },
                            enabled = !isPaused && !completed,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = Color(0xFF090714)
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .height(46.dp)
                                .testTag("word_enter")
                        ) {
                            Text("GO", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }

                    rowChars.forEach { ch ->
                        val st = keyStates[ch] ?: LetterEval.NONE
                        val keyBg = when (st) {
                            LetterEval.CORRECT -> EmeraldNeon
                            LetterEval.PRESENT -> SolarGold
                            LetterEval.ABSENT -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.45f)
                            LetterEval.NONE -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                        val keyFg = if (st == LetterEval.CORRECT || st == LetterEval.PRESENT) {
                            Color(0xFF090714)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                        Button(
                            onClick = {
                                if (!isPaused && !completed && currentGuess.length < wordLength) {
                                    SoundEngine.playTap()
                                    currentGuess += ch
                                }
                            },
                            enabled = !isPaused && !completed,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = keyBg, contentColor = keyFg),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Text(ch.toString(), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }

                    if (rIdx == 2) {
                        Button(
                            onClick = {
                                if (!isPaused && !completed && currentGuess.isNotEmpty()) {
                                    SoundEngine.playTap()
                                    currentGuess = currentGuess.dropLast(1)
                                }
                            },
                            enabled = !isPaused && !completed,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonPurple.copy(alpha = 0.3f),
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .height(46.dp)
                                .testTag("word_backspace")
                        ) {
                            Text("⌫", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }
}

private fun evaluateGuess(guess: String, secret: String): List<LetterEval> {
    val res = MutableList(secret.length) { LetterEval.ABSENT }
    val remaining = mutableMapOf<Char, Int>()
    for (i in secret.indices) {
        if (guess.getOrNull(i) == secret[i]) {
            res[i] = LetterEval.CORRECT
        } else {
            remaining[secret[i]] = (remaining[secret[i]] ?: 0) + 1
        }
    }
    for (i in secret.indices) {
        if (res[i] != LetterEval.CORRECT) {
            val ch = guess.getOrNull(i) ?: continue
            val count = remaining[ch] ?: 0
            if (count > 0) {
                res[i] = LetterEval.PRESENT
                remaining[ch] = count - 1
            }
        }
    }
    return res
}

private fun pickWordForSeed(length: Int, seed: Long): SecretWordEntry {
    val bank5 = listOf(
        SecretWordEntry("CYBER", "Digital neon tech"),
        SecretWordEntry("PULSE", "Rhythmic beat or energy"),
        SecretWordEntry("LASER", "Focused light beam"),
        SecretWordEntry("PRISM", "Splits light into colors"),
        SecretWordEntry("QUEST", "Heroic mission"),
        SecretWordEntry("NEXUS", "Central connection point"),
        SecretWordEntry("SPARK", "Tiny flash of electricity"),
        SecretWordEntry("LOGIC", "Structured reasoning"),
        SecretWordEntry("BRAIN", "Organ of thought"),
        SecretWordEntry("GHOST", "Spectral phantom"),
        SecretWordEntry("ORBIT", "Path around a planet"),
        SecretWordEntry("FLARE", "Sudden bright burst"),
        SecretWordEntry("PIXEL", "Tiny screen dot"),
        SecretWordEntry("CHESS", "Classic strategy board game"),
        SecretWordEntry("VAULT", "Secure treasure chamber"),
        SecretWordEntry("TITAN", "Giant mythic powerhouse"),
        SecretWordEntry("SHIFT", "Slide or change position"),
        SecretWordEntry("SOLAR", "Powered by the sun"),
        SecretWordEntry("HYPER", "Ultra energetic"),
        SecretWordEntry("BLAZE", "Intense neon flame"),
        SecretWordEntry("DELTA", "Difference or change"),
        SecretWordEntry("TOKEN", "Digital or arcade piece"),
        SecretWordEntry("SCORE", "Points tally"),
        SecretWordEntry("CROWN", "Champion's headpiece"),
    )
    val bank6 = listOf(
        SecretWordEntry("MATRIX", "Grid of values"),
        SecretWordEntry("CIPHER", "Secret coded message"),
        SecretWordEntry("VECTOR", "Direction and magnitude"),
        SecretWordEntry("ZENITH", "Highest peak"),
        SecretWordEntry("ARCADE", "Classic gaming hall"),
        SecretWordEntry("PUZZLE", "Challenge for the mind"),
        SecretWordEntry("PHOTON", "Particle of light"),
        SecretWordEntry("QUANTM", "No wait"), // replaced below
    ).filter { it.word != "QUANTM" } + listOf(
        SecretWordEntry("GALAXY", "Billions of stars"),
        SecretWordEntry("NEBULA", "Glowing cosmic cloud"),
        SecretWordEntry("COSMOS", "The entire universe"),
        SecretWordEntry("PORTAL", "Gateway between worlds"),
        SecretWordEntry("STREAK", "Consecutive wins"),
        SecretWordEntry("BEACON", "Guiding light signal"),
        SecretWordEntry("BINARY", "Zeros and ones"),
        SecretWordEntry("VERTEX", "Corner point of a shape"),
        SecretWordEntry("ENIGMA", "Mysterious riddle"),
        SecretWordEntry("SHIELD", "Protective barrier"),
        SecretWordEntry("TROPHY", "Victory prize"),
        SecretWordEntry("SIGNAL", "Transmitted pulse"),
    )
    val pool = if (length == 6) bank6 else bank5
    val rng = Random(seed)
    return pool[rng.nextInt(pool.size)]
}
