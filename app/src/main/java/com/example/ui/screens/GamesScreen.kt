package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.data.model.GameRoom
import com.example.data.model.LeaderboardEntry
import com.example.data.model.UiState
import com.example.data.model.UserSettings
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGlowButton
import com.example.ui.theme.LocalMastiColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

@Composable
fun GamesScreen(
    currentUserId: String,
    settingsState: UiState<UserSettings?>,
    waitingRoomsState: UiState<List<GameRoom>>,
    myRoomsState: UiState<List<GameRoom>>,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    onSaveHighScore: (Long) -> Unit,
    onRecordGameScore: (quizDelta: Long, tttWinsDelta: Long, rpsWinsDelta: Long, emojiDelta: Long, wordDelta: Long) -> Unit,
    onCompleteDailyChallenge: () -> Unit,
    onCreateGameRoom: () -> Unit,
    onJoinGameRoom: (String) -> Unit,
    onMakeTicTacToeMove: (GameRoom, Int) -> Unit
) {
    val mastiColors = LocalMastiColors.current
    val settings = (settingsState as? UiState.Success)?.data
    val bestScore = settings?.highScore ?: 0L
    val streak = settings?.dailyStreakCount ?: 1L
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val claimedToday = settings?.lastChallengeDate == today

    val modes = listOf(
        "blitz" to "Tap Blitz",
        "ttt" to "Tic Tac Toe",
        "rps" to "RPS Duel",
        "quiz" to "Vibe Quiz",
        "emoji" to "Emoji",
        "word" to "Word",
        "ranks" to "Leaderboard"
    )
    var activeGame by remember { mutableStateOf("blitz") }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(text = "Masti Arcade", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text(text = "Play for fun & glory • Zero betting", style = MaterialTheme.typography.bodyMedium, color = mastiColors.mutedText)
                }
                Surface(
                    color = mastiColors.electricPurple.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, mastiColors.neonPurple),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = mastiColors.warnAmber, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(text = "Best: $bestScore", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Daily Challenge Streak Card
        item {
            GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = mastiColors.warnAmber)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Daily Challenge • ${streak}d Streak", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                if (claimedToday) "Today's bonus points claimed!" else "Play a round & claim today's streak!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = mastiColors.mutedText
                            )
                        }
                    }
                    NeonGlowButton(
                        text = if (claimedToday) "Claimed" else "Claim",
                        enabled = !claimedToday,
                        onClick = onCompleteDailyChallenge,
                        testTag = "claim_daily_challenge_button"
                    )
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(modes) { (key, label) ->
                    FilterChip(
                        selected = activeGame == key,
                        onClick = { activeGame = key },
                        leadingIcon = when (key) {
                            "blitz" -> { { Icon(Icons.Filled.Bolt, contentDescription = null) } }
                            "quiz" -> { { Icon(Icons.Filled.Quiz, contentDescription = null) } }
                            "ranks" -> { { Icon(Icons.Filled.EmojiEvents, contentDescription = null) } }
                            else -> null
                        },
                        label = { Text(label) },
                        modifier = Modifier.testTag("game_tab_$key")
                    )
                }
            }
        }

        item {
            when (activeGame) {
                "blitz" -> NeonTapBlitzCard(onRoundFinished = onSaveHighScore)
                "ttt" -> TicTacToeArenaCard(
                    currentUserId = currentUserId,
                    waitingRoomsState = waitingRoomsState,
                    myRoomsState = myRoomsState,
                    onCreateRoom = onCreateGameRoom,
                    onJoinRoom = onJoinGameRoom,
                    onMakeMove = onMakeTicTacToeMove,
                    onWinRecorded = { onRecordGameScore(0L, 1L, 0L, 0L, 0L) }
                )
                "rps" -> RockPaperScissorsCard(onWinRecorded = { onRecordGameScore(0L, 0L, 1L, 0L, 0L) })
                "quiz" -> MastiVibeQuizCard(onFinished = { pts -> onRecordGameScore(pts, 0L, 0L, 0L, 0L) })
                "emoji" -> EmojiChallengeCard(onScorePoints = { pts -> onRecordGameScore(0L, 0L, 0L, pts, 0L) })
                "word" -> WordChallengeCard(onScorePoints = { pts -> onRecordGameScore(0L, 0L, 0L, 0L, pts) })
                else -> LeaderboardTabCard(leaderboardState = leaderboardState)
            }
        }
    }
}

@Composable
private fun NeonTapBlitzCard(onRoundFinished: (Long) -> Unit) {
    val mastiColors = LocalMastiColors.current
    var isPlaying by remember { mutableStateOf(false) }
    var timeLeft by remember { mutableIntStateOf(20) }
    var score by remember { mutableLongStateOf(0L) }
    var combo by remember { mutableIntStateOf(1) }
    var activeTile by remember { mutableIntStateOf(4) }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            while (timeLeft > 0) {
                delay(1000L)
                timeLeft -= 1
            }
            isPlaying = false
            onRoundFinished(score)
        }
    }

    GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
        Text("Neon Tap Blitz", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Tap the glowing purple orb before time runs out!", style = MaterialTheme.typography.bodyMedium, color = mastiColors.mutedText)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Score: $score", style = MaterialTheme.typography.titleMedium, color = mastiColors.neonPurple, fontWeight = FontWeight.Bold)
            Text("Combo x$combo", style = MaterialTheme.typography.titleMedium, color = mastiColors.cyanPulse)
            Text("${timeLeft}s", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (row in 0 until 3) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    for (col in 0 until 3) {
                        val index = row * 3 + col
                        val isTarget = isPlaying && index == activeTile
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(72.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isTarget) Brush.radialGradient(listOf(mastiColors.neonPurple, mastiColors.electricPurple))
                                    else Brush.verticalGradient(listOf(mastiColors.secondaryBackground, MaterialTheme.colorScheme.surfaceVariant))
                                )
                                .clickable(enabled = isPlaying) {
                                    if (isTarget) {
                                        score += 10L * combo
                                        combo = (combo + 1).coerceAtMost(5)
                                        var next = Random.nextInt(9)
                                        if (next == activeTile) next = (next + 1) % 9
                                        activeTile = next
                                    } else {
                                        combo = 1
                                    }
                                }
                                .testTag("blitz_tile_$index")
                        ) {
                            if (isTarget) {
                                Box(modifier = Modifier.size(28.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.9f)))
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        NeonGlowButton(
            text = if (isPlaying) "Blitz In Progress..." else if (timeLeft == 0) "Play Again" else "Start 20s Blitz",
            enabled = !isPlaying,
            onClick = {
                score = 0L; combo = 1; timeLeft = 20; activeTile = Random.nextInt(9); isPlaying = true
            },
            testTag = "start_blitz_button",
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private data class VibeQuestion(val prompt: String, val options: List<String>, val correctIndex: Int)

@Composable
private fun MastiVibeQuizCard(onFinished: (Long) -> Unit) {
    val mastiColors = LocalMastiColors.current
    val questions = remember {
        listOf(
            VibeQuestion("What is Masti World's signature vibe?", listOf("Neon Social Fun", "Spreadsheet Taxes", "Weather Radar"), 0),
            VibeQuestion("Which safety shield stops unwanted DMs from strangers?", listOf("Auto Brightness", "Restrict Unknown DMs", "Airplane Mode"), 1),
            VibeQuestion("Before uploading a video, creators must confirm:", listOf("Battery is 100%", "They own or have permission", "Screen is locked"), 1)
        )
    }
    var index by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
        Text("Masti Vibe Quiz", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        if (finished) {
            Text("You scored $score / ${questions.size}!", style = MaterialTheme.typography.headlineMedium, color = mastiColors.neonPurple, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            NeonGlowButton(
                text = "Restart Quiz",
                onClick = { index = 0; score = 0; finished = false },
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            val q = questions[index]
            Text("Question ${index + 1} of ${questions.size}", style = MaterialTheme.typography.labelMedium, color = mastiColors.neonPurple)
            Spacer(Modifier.height(6.dp))
            Text(q.prompt, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            q.options.forEachIndexed { optIdx, label ->
                Surface(
                    color = mastiColors.secondaryBackground,
                    border = BorderStroke(1.dp, mastiColors.glowBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp)).clickable {
                        if (optIdx == q.correctIndex) score++
                        if (index + 1 < questions.size) {
                            index++
                        } else {
                            finished = true
                            onFinished((score * 15L).coerceAtLeast(10L))
                        }
                    }
                ) {
                    Text(text = label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(14.dp))
                }
            }
        }
    }
}
