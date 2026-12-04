package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.UiState
import com.example.data.model.VideoPost
import com.example.data.model.WatchRoom
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGlowButton
import com.example.ui.components.resolveMastiDrawable
import com.example.ui.components.starterPlaceholderFeedVideos
import com.example.ui.theme.LocalMastiColors

@Composable
fun WatchTogetherScreen(
    currentUserId: String,
    watchRoomsState: UiState<List<WatchRoom>>,
    publicVideosState: UiState<List<VideoPost>>,
    onCreateRoom: (title: String, video: VideoPost) -> Unit,
    onJoinRoom: (WatchRoom) -> Unit,
    onLeaveRoom: (WatchRoom) -> Unit,
    onSyncPlayback: (roomId: String, playing: Boolean, positionMs: Long) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val masti = LocalMastiColors.current
    val rooms = (watchRoomsState as? UiState.Success)?.data.orEmpty()
    val availableVideos = ((publicVideosState as? UiState.Success)?.data.orEmpty() + starterPlaceholderFeedVideos).distinctBy { it.id }

    var roomTitle by remember { mutableStateOf("") }
    var selectedVideo by remember(availableVideos) { mutableStateOf(availableVideos.firstOrNull()) }

    val activeJoinedRoom = rooms.firstOrNull { currentUserId in it.participantUids }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("watch_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Icon(Icons.Filled.LiveTv, contentDescription = null, tint = masti.cyanPulse)
            Spacer(Modifier.width(8.dp))
            Text("Watch Together", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (activeJoinedRoom != null) {
                item {
                    GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${activeJoinedRoom.title} • ${activeJoinedRoom.roomCode}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text("Synced Video: ${activeJoinedRoom.videoTitle}", style = MaterialTheme.typography.labelMedium, color = masti.neonPurple)
                            }
                            IconButton(onClick = { onLeaveRoom(activeJoinedRoom) }) {
                                Icon(Icons.Filled.ExitToApp, contentDescription = "Leave watch room", tint = masti.dangerRose)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Box(modifier = Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(16.dp))) {
                            Image(
                                painter = painterResource(id = resolveMastiDrawable(activeJoinedRoom.thumbnailKey)),
                                contentDescription = activeJoinedRoom.videoTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                color = masti.electricPurple.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
                            ) {
                                Text(
                                    text = if (activeJoinedRoom.playing) "SYNCED PLAYING • ${activeJoinedRoom.positionMs / 1000}s" else "PAUSED • ${activeJoinedRoom.positionMs / 1000}s",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                onSyncPlayback(activeJoinedRoom.id, !activeJoinedRoom.playing, activeJoinedRoom.positionMs)
                            }) {
                                Icon(
                                    imageVector = if (activeJoinedRoom.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (activeJoinedRoom.playing) "Pause party" else "Play party",
                                    tint = masti.neonPurple
                                )
                            }
                            Slider(
                                value = (activeJoinedRoom.positionMs / 1000f).coerceIn(0f, 60f),
                                onValueChange = { sec ->
                                    onSyncPlayback(activeJoinedRoom.id, activeJoinedRoom.playing, (sec * 1000f).toLong())
                                },
                                valueRange = 0f..60f,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Groups, contentDescription = null, tint = masti.cyanPulse)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Watching (${activeJoinedRoom.participantNames.size}): ${activeJoinedRoom.participantNames.joinToString()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = masti.mutedText
                            )
                        }
                    }
                }
            }

            item {
                GlassCard(glowingBorder = activeJoinedRoom == null, modifier = Modifier.fillMaxWidth()) {
                    Text("Host a Watch Party", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = roomTitle,
                        onValueChange = { if (it.length <= 60) roomTitle = it },
                        label = { Text("Room Title (e.g. Friday Synth Night)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("watch_room_title_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Pick Public Video:", style = MaterialTheme.typography.labelMedium)
                    availableVideos.take(3).forEach { vid ->
                        FilterChip(
                            selected = selectedVideo?.id == vid.id,
                            onClick = { selectedVideo = vid },
                            label = { Text(vid.title, maxLines = 1) }
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    NeonGlowButton(
                        text = "Start Watch Room",
                        enabled = roomTitle.trim().isNotEmpty() && selectedVideo != null,
                        onClick = {
                            selectedVideo?.let {
                                onCreateRoom(roomTitle.trim(), it)
                                roomTitle = ""
                            }
                        },
                        testTag = "create_watch_room_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                Text("Active Watch Rooms (${rooms.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            items(rooms, key = { it.id }) { room ->
                val isMember = currentUserId in room.participantUids
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(room.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${room.videoTitle} • ${room.participantUids.size} watching", style = MaterialTheme.typography.labelSmall, color = masti.neonPurple)
                        }
                        if (isMember) {
                            Text("Joined", color = masti.safeGreen, style = MaterialTheme.typography.labelLarge)
                        } else {
                            OutlinedButton(onClick = { onJoinRoom(room) }) { Text("Join") }
                        }
                    }
                }
            }
        }
    }
}
