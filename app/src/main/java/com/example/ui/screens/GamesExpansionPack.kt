package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.model.GameRoom
import com.example.data.model.LeaderboardEntry
import com.example.data.model.UiState
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGlowButton
import com.example.ui.theme.LocalMastiColors
import kotlin.random.Random

@Composable
fun TicTacToeArenaCard(
    currentUserId: String,
    waitingRoomsState: UiState<List<GameRoom>>,
    myRoomsState: UiState<List<GameRoom>>,
    onCreateRoom: () -> Unit,
    onJoinRoom: (String) -> Unit,
    onMakeMove: (GameRoom, Int) -> Unit,
    onWinRecorded: () -> Unit
) {
    val masti = LocalMastiColors.current
    val myRooms = (myRoomsState as? UiState.Success)?.data.orEmpty()
    val waitingRooms = (waitingRoomsState as? UiState.Success)?.data.orEmpty().filter { it.hostUid != currentUserId }
    val activeRoom = myRooms.firstOrNull { it.status == "active" || it.status == "waiting" } ?: myRooms.firstOrNull()
    var recordedWinRoomId by remember { mutableStateOf("") }

    if (activeRoom != null && activeRoom.status == "finished" && activeRoom.winnerUid == currentUserId && recordedWinRoomId != activeRoom.id) {
        recordedWinRoomId = activeRoom.id
        onWinRecorded()
    }

    GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Tic Tac Toe Multiplayer", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Create a room or join an open friend room", style = MaterialTheme.typography.bodyMedium, color = masti.mutedText)
            }
            NeonGlowButton(text = "New Room", onClick = onCreateRoom, testTag = "create_ttt_room_button")
        }

        if (activeRoom != null) {
            Spacer(Modifier.height(12.dp))
            val statusLabel = when (activeRoom.status) {
                "waiting" -> "Room ${activeRoom.roomCode} • Waiting for opponent to join..."
                "finished" -> when (activeRoom.winnerUid) {
                    currentUserId -> "Room ${activeRoom.roomCode} • You won! 🎉"
                    "draw" -> "Room ${activeRoom.roomCode} • Draw match!"
                    else -> "Room ${activeRoom.roomCode} • Opponent won!"
                }
                else -> if (activeRoom.turnUid == currentUserId) "Room ${activeRoom.roomCode} • Your Turn!" else "Room ${activeRoom.roomCode} • Opponent's Turn"
            }
            Text(statusLabel, style = MaterialTheme.typography.labelLarge, color = masti.neonPurple)
            Spacer(Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (r in 0..2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        for (c in 0..2) {
                            val idx = r * 3 + c
                            val mark = activeRoom.board.getOrNull(idx).orEmpty()
                            val canPlay = activeRoom.status == "active" && activeRoom.turnUid == currentUserId && mark.isBlank()
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(masti.secondaryBackground)
                                    .clickable(enabled = canPlay) { onMakeMove(activeRoom, idx) }
                            ) {
                                Text(
                                    text = mark.ifBlank { "·" },
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = when (mark) {
                                        "X" -> masti.neonPurple
                                        "O" -> masti.cyanPulse
                                        else -> masti.mutedText
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (waitingRooms.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text("Open Friend Rooms", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            waitingRooms.take(4).forEach { room ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Groups, contentDescription = null, tint = masti.cyanPulse, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("${room.hostName} (${room.roomCode})", style = MaterialTheme.typography.bodyMedium)
                    }
                    OutlinedButton(onClick = { onJoinRoom(room.id) }) { Text("Join") }
                }
            }
        }
    }
}

@Composable
fun RockPaperScissorsCard(onWinRecorded: () -> Unit) {
    val masti = LocalMastiColors.current
    val choices = listOf("Rock" to "🪨", "Paper" to "📄", "Scissors" to "✂️")
    var playerPick by remember { mutableStateOf<String?>(null) }
    var botPick by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf("Pick your move to start a neon duel!") }
    var wins by remember { mutableIntStateOf(0) }

    GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
        Text("Rock Paper Scissors", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Wins this session: $wins", style = MaterialTheme.typography.labelLarge, color = masti.neonPurple)
        Spacer(Modifier.height(10.dp))
        Text(result, style = MaterialTheme.typography.titleMedium)
        if (playerPick != null && botPick != null) {
            Text("You: $playerPick  vs  CPU: $botPick", style = MaterialTheme.typography.bodyMedium, color = masti.mutedText)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            choices.forEach { (name, emoji) ->
                OutlinedButton(
                    onClick = {
                        val cpu = choices[Random.nextInt(3)].first
                        playerPick = name
                        botPick = cpu
                        result = when {
                            name == cpu -> "Tie! Go again."
                            (name == "Rock" && cpu == "Scissors") ||
                                (name == "Paper" && cpu == "Rock") ||
                                (name == "Scissors" && cpu == "Paper") -> {
                                wins += 1
                                onWinRecorded()
                                "Victory! +20 Arcade Points 🎉"
                            }
                            else -> "CPU takes this round!"
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("$emoji $name", maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun EmojiChallengeCard(onScorePoints: (Long) -> Unit) {
    val masti = LocalMastiColors.current
    val puzzles = remember {
        listOf(
            Triple("🎸 ⚡ 💜", "Neon Rock Concert", listOf("Neon Rock Concert", "Rainy Morning", "Cooking Show")),
            Triple("🚀 🪐 🎮", "Space Arcade", listOf("Traffic Jam", "Space Arcade", "Bakery")),
            Triple("🦁 👑 🌅", "The Lion King", listOf("The Lion King", "Winter Sports", "Space Station"))
        )
    }
    var idx by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf("Decode the emoji combo:") }
    val current = puzzles[idx % puzzles.size]

    GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
        Text("Emoji Challenge", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(current.first, style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(6.dp))
        Text(feedback, style = MaterialTheme.typography.bodyMedium, color = masti.neonPurple)
        Spacer(Modifier.height(10.dp))
        current.third.forEach { option ->
            Surface(
                color = masti.secondaryBackground,
                border = BorderStroke(1.dp, masti.glowBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable {
                    if (option == current.second) {
                        feedback = "Spot on! +15 pts ✨"
                        onScorePoints(15L)
                        idx += 1
                    } else {
                        feedback = "Try another combo!"
                    }
                }
            ) {
                Text(option, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
fun WordChallengeCard(onScorePoints: (Long) -> Unit) {
    val masti = LocalMastiColors.current
    val words = remember { listOf("MASTI", "NEON", "ARCADE", "FRIEND", "VIDEO") }
    var idx by remember { mutableIntStateOf(0) }
    var guess by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Unscramble the cyber word!") }
    val target = words[idx % words.size]
    val scrambled = remember(target) { target.toList().reversed().joinToString(" ") }

    GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
        Text("Word Scramble Blitz", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Letters: $scrambled", style = MaterialTheme.typography.headlineSmall, color = masti.cyanPulse, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(status, style = MaterialTheme.typography.bodyMedium, color = masti.mutedText)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = guess,
            onValueChange = { guess = it.uppercase() },
            label = { Text("Your Answer") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        NeonGlowButton(
            text = "Check Word",
            onClick = {
                if (guess.trim().equals(target, ignoreCase = true)) {
                    status = "Correct! \"$target\" +20 pts!"
                    onScorePoints(20L)
                    guess = ""
                    idx += 1
                } else {
                    status = "Not quite — look closely at the letters!"
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun LeaderboardTabCard(leaderboardState: UiState<List<LeaderboardEntry>>) {
    val masti = LocalMastiColors.current
    GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = masti.warnAmber)
            Spacer(Modifier.width(8.dp))
            Text("Global Masti Leaderboard", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        when (leaderboardState) {
            is UiState.Loading -> Text("Syncing rankings...", color = masti.mutedText)
            is UiState.Error -> Text("Could not load leaderboard: ${leaderboardState.message}")
            is UiState.Success -> {
                if (leaderboardState.data.isEmpty()) {
                    Text("Play any mini-game to claim #1 on the leaderboard!", color = masti.mutedText)
                } else {
                    leaderboardState.data.forEachIndexed { index, entry ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "#${index + 1}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (index == 0) masti.warnAmber else masti.neonPurple,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(entry.displayName, style = MaterialTheme.typography.titleMedium)
                                    Text("@${entry.username} • ${entry.dailyStreak}d streak", style = MaterialTheme.typography.labelSmall, color = masti.mutedText)
                                }
                            }
                            Text(
                                text = "${entry.totalPoints} pts",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
