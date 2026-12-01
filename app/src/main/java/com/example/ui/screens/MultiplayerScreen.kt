package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Difficulty
import com.example.model.GameCategory
import com.example.model.MultiplayerRoom
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.NeonStatPill
import com.example.ui.theme.CrimsonNeon
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SolarGold
import com.example.viewmodel.UiState

@Composable
fun MultiplayerScreen(
    currentUserId: String,
    waitingRoomsState: UiState<List<MultiplayerRoom>>,
    myRoomsState: UiState<List<MultiplayerRoom>>,
    onCreateRoom: (GameCategory, Difficulty) -> Unit,
    onJoinRoom: (MultiplayerRoom) -> Unit,
    onJoinByCode: (String) -> Unit,
    onPlayRoom: (MultiplayerRoom) -> Unit,
    onCancelRoom: (String) -> Unit,
) {
    var selectedGame by remember { mutableStateOf(GameCategory.SLIDING) }
    var selectedDiff by remember { mutableStateOf(Difficulty.MEDIUM) }
    var codeInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Groups,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Multiplayer Arena",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Compete 1v1 on identical seeded puzzle boards",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Create Challenge Room Card
        item {
            NeonGlassCard(
                modifier = Modifier.fillMaxWidth(),
                glowStart = NeonPurple,
                glowEnd = ElectricCyan
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "HOST A 1v1 DUEL",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GameCategory.entries.forEach { cat ->
                            val sel = cat == selectedGame
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (sel) cat.accentColor.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (sel) cat.accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier.clickable { selectedGame = cat }
                            ) {
                                Text(
                                    text = "${cat.emoji} ${cat.title}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (sel) cat.accentColor else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Difficulty.entries.forEach { diff ->
                            val sel = diff == selectedDiff
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) diff.accentColor.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (sel) diff.accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedDiff = diff }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = diff.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (sel) diff.accentColor else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    NeonGradientButton(
                        onClick = { onCreateRoom(selectedGame, selectedDiff) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_multiplayer_room_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Create Challenge Room", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Join by Room Code Card
        item {
            NeonGlassCard(
                modifier = Modifier.fillMaxWidth(),
                glowStart = ElectricCyan,
                glowEnd = SolarGold
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it.uppercase().take(8) },
                        label = { Text("Room Code") },
                        placeholder = { Text("e.g. NP4291") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("room_code_input")
                    )
                    NeonGradientButton(
                        onClick = { onJoinByCode(codeInput) },
                        enabled = codeInput.trim().length >= 4,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        modifier = Modifier.testTag("join_room_code_button")
                    ) {
                        Text("Join", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // My Active / Recent Duels
        item {
            Text(
                text = "YOUR DUELS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        when (myRoomsState) {
            is UiState.Loading -> {
                item { CircularProgressIndicator(color = ElectricCyan) }
            }
            is UiState.Error -> {
                item { Text(myRoomsState.message, color = MaterialTheme.colorScheme.error) }
            }
            is UiState.Success -> {
                if (myRoomsState.data.isEmpty()) {
                    item {
                        Text(
                            text = "No active duels yet. Create a room or join an open lobby below!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(myRoomsState.data, key = { it.id }) { room ->
                        MyDuelCard(
                            room = room,
                            currentUserId = currentUserId,
                            onPlay = { onPlayRoom(room) },
                            onCancel = { onCancelRoom(room.id) }
                        )
                    }
                }
            }
        }

        // Open Waiting Lobby
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "OPEN LOBBIES",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        when (waitingRoomsState) {
            is UiState.Loading -> {
                item { CircularProgressIndicator(color = NeonPurple) }
            }
            is UiState.Error -> {
                item { Text(waitingRoomsState.message, color = MaterialTheme.colorScheme.error) }
            }
            is UiState.Success -> {
                val othersWaiting = waitingRoomsState.data.filter { it.hostId != currentUserId }
                if (othersWaiting.isEmpty()) {
                    item {
                        Text(
                            text = "No other open lobbies right now — share your room code with a friend!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(othersWaiting, key = { it.id }) { room ->
                        val cat = GameCategory.fromId(room.gameId)
                        val diff = Difficulty.fromId(room.difficulty)
                        NeonGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            glowStart = cat.accentColor,
                            glowEnd = ElectricCyan
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${cat.emoji} ${cat.title} • ${diff.label}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Host: ${room.hostName} • Code: ${room.roomCode}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                NeonGradientButton(
                                    onClick = { onJoinRoom(room) },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Text("Join Duel", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MyDuelCard(
    room: MultiplayerRoom,
    currentUserId: String,
    onPlay: () -> Unit,
    onCancel: () -> Unit,
) {
    val cat = GameCategory.fromId(room.gameId)
    val diff = Difficulty.fromId(room.difficulty)
    val isHost = room.hostId == currentUserId
    val iFinished = if (isHost) room.hostFinished else room.guestFinished

    NeonGlassCard(
        modifier = Modifier.fillMaxWidth(),
        glowStart = if (room.status == "finished") EmeraldNeon else cat.accentColor,
        glowEnd = ElectricCyan
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${cat.emoji} ${cat.title} (${diff.label})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                NeonStatPill(
                    accent = when (room.status) {
                        "waiting" -> SolarGold
                        "playing" -> ElectricCyan
                        else -> EmeraldNeon
                    }
                ) {
                    Text(
                        text = if (room.status == "waiting") "CODE: ${room.roomCode}" else room.status.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = Color.White
                    )
                }
            }

            if (room.status == "waiting") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Waiting for opponent to enter code ${room.roomCode}...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancel Room", tint = CrimsonNeon)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${room.hostName}: ${room.hostScore} pts" + if (room.hostFinished) " ✓" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = JetBrainsMonoFamily
                    )
                    Text(
                        text = "${room.guestName ?: "Guest"}: ${room.guestScore} pts" + if (room.guestFinished) " ✓" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = JetBrainsMonoFamily
                    )
                }

                if (room.status == "playing" && !iFinished) {
                    NeonGradientButton(
                        onClick = onPlay,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play Match Now", fontWeight = FontWeight.Bold)
                    }
                } else if (room.status == "playing") {
                    Text(
                        text = "Score locked! Waiting for opponent to finish...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ElectricCyan
                    )
                } else {
                    val outcome = when (room.winnerId) {
                        "DRAW" -> "Match Draw!"
                        currentUserId -> "🏆 You Won the Duel!"
                        else -> "Opponent Won — Rematch Anytime!"
                    }
                    Text(
                        text = outcome,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (room.winnerId == currentUserId) SolarGold else ElectricCyan
                    )
                }
            }
        }
    }
}
