package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.FollowRelation
import com.example.data.model.PublicProfile
import com.example.data.model.StoryItem
import com.example.data.model.UiState
import com.example.data.model.VideoComment
import com.example.data.model.VideoPost
import com.example.ui.theme.LocalMastiColors

@Composable
fun StoryCreatorDialog(
    onDismiss: () -> Unit,
    onPostStory: (caption: String, mediaKey: String, storyType: String, closeFriendsOnly: Boolean) -> Unit
) {
    val masti = LocalMastiColors.current
    var caption by remember { mutableStateOf("") }
    var mediaKey by remember { mutableStateOf("creator_vibe") }
    var storyType by remember { mutableStateOf("vibe") }
    var closeFriendsOnly by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = masti.secondaryBackground,
        title = { Text("Share 24h Masti Story", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = caption,
                    onValueChange = { if (it.length <= 160) caption = it },
                    label = { Text("What's your vibe right now?") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("story_caption_input")
                )
                Text("Story Type", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("vibe" to "Vibe", "clip" to "Clip", "poll" to "Prompt").forEach { (k, lbl) ->
                        FilterChip(selected = storyType == k, onClick = { storyType = k }, label = { Text(lbl) })
                    }
                }
                Text("Backdrop Art", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("creator_vibe" to "Studio", "neon_stage" to "Stage", "neon_arena" to "Arcade").forEach { (k, lbl) ->
                        FilterChip(selected = mediaKey == k, onClick = { mediaKey = k }, label = { Text(lbl) })
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close Friends Only", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = closeFriendsOnly, onCheckedChange = { closeFriendsOnly = it })
                }
            }
        },
        confirmButton = {
            NeonGlowButton(
                text = "Post Story",
                enabled = caption.trim().isNotEmpty(),
                onClick = {
                    onPostStory(caption.trim(), mediaKey, storyType, closeFriendsOnly)
                    onDismiss()
                },
                testTag = "post_story_button"
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun StoryViewerDialog(
    story: StoryItem,
    onDismiss: () -> Unit,
    onReact: () -> Unit
) {
    val masti = LocalMastiColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = masti.secondaryBackground,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("@${story.creatorUsername}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (story.closeFriendsOnly) {
                    Surface(
                        color = masti.safeGreen.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            "Close Friends",
                            style = MaterialTheme.typography.labelSmall,
                            color = masti.safeGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(story.caption, style = MaterialTheme.typography.titleMedium)
                Text(
                    "Type: ${story.storyType.uppercase()} • ${story.reactionsCount} reactions",
                    style = MaterialTheme.typography.labelMedium,
                    color = masti.neonPurple
                )
            }
        },
        confirmButton = {
            NeonGlowButton(
                text = "React (${story.reactionsCount})",
                icon = Icons.Filled.Favorite,
                onClick = {
                    onReact()
                    onDismiss()
                }
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun VoiceStatusDialog(
    currentStatus: String,
    onDismiss: () -> Unit,
    onSaveVoiceStatus: (statusText: String, durationSec: Long) -> Unit
) {
    val masti = LocalMastiColors.current
    var note by remember { mutableStateOf(currentStatus) }
    var duration by remember { mutableLongStateOf(8L) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = masti.secondaryBackground,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = masti.neonPurple)
                Spacer(Modifier.width(8.dp))
                Text("24h Voice Status", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Set a quick audio mood summary shown on your profile for 24 hours.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = masti.mutedText
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 120) note = it },
                    label = { Text("Voice status caption (e.g. Chilling to synthwave)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Clip Length", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5L, 8L, 15L).forEach { sec ->
                        FilterChip(
                            selected = duration == sec,
                            onClick = { duration = sec },
                            label = { Text("${sec}s") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            NeonGlowButton(
                text = "Save Status",
                enabled = note.trim().isNotEmpty(),
                onClick = {
                    onSaveVoiceStatus(note.trim(), duration)
                    onDismiss()
                }
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun VideoCommentsDialog(
    video: VideoPost,
    commentsState: UiState<List<VideoComment>>,
    onDismiss: () -> Unit,
    onAddComment: (text: String, emoji: String) -> Unit
) {
    val masti = LocalMastiColors.current
    var draft by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("💜") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = masti.secondaryBackground,
        title = { Text("Comments • ${video.title}", maxLines = 1, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                when (commentsState) {
                    is UiState.Loading -> CircularProgressIndicator(color = masti.neonPurple)
                    is UiState.Error -> Text("Could not load comments: ${commentsState.message}")
                    is UiState.Success -> {
                        if (commentsState.data.isEmpty()) {
                            Text("Be the first to react & comment!", color = masti.mutedText)
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp)
                            ) {
                                items(commentsState.data, key = { it.id }) { comment ->
                                    Surface(
                                        color = masti.glassSurface,
                                        border = BorderStroke(1.dp, masti.subtleBorder),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                "${comment.reactionEmoji} @${comment.authorUsername}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = masti.neonPurple
                                            )
                                            Text(comment.text, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("💜", "🔥", "😂", "⚡").forEach { item ->
                        FilterChip(selected = emoji == item, onClick = { emoji = item }, label = { Text(item) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { if (it.length <= 240) draft = it },
                        placeholder = { Text("Add a comment...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (draft.trim().isNotEmpty()) {
                                onAddComment(draft.trim(), emoji)
                                draft = ""
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Post comment", tint = masti.neonPurple)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
fun CreatorProfileDialog(
    creator: PublicProfile,
    followRelation: FollowRelation?,
    onDismiss: () -> Unit,
    onToggleFollow: () -> Unit,
    onToggleCloseFriend: (Boolean) -> Unit,
    onSendFriendRequest: () -> Unit,
    onOpenChat: () -> Unit
) {
    val masti = LocalMastiColors.current
    val isFollowing = followRelation != null
    val isCloseFriend = followRelation?.closeFriend == true

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = masti.secondaryBackground,
        title = { Text(creator.displayName, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedFrameAvatar(
                        profileFrame = creator.profileFrame,
                        avatarKey = creator.avatarKey,
                        photoUrl = "",
                        size = 64.dp,
                        contentDescription = creator.displayName
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("@${creator.username}", color = masti.neonPurple, style = MaterialTheme.typography.labelLarge)
                        Text(creator.bio.ifBlank { "MASTI WORLD Creator" }, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${creator.followersCount} followers • ${creator.postsCount} posts",
                            style = MaterialTheme.typography.labelSmall,
                            color = masti.mutedText
                        )
                    }
                }
                if (isFollowing) {
                    Surface(
                        color = masti.glassSurface,
                        border = BorderStroke(1.dp, masti.subtleBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().clickable { onToggleCloseFriend(!isCloseFriend) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Star, contentDescription = null, tint = masti.safeGreen)
                                Spacer(Modifier.width(8.dp))
                                Text("Close Friend")
                            }
                            Switch(checked = isCloseFriend, onCheckedChange = onToggleCloseFriend)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onSendFriendRequest, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Friend")
                    }
                    OutlinedButton(onClick = onOpenChat, modifier = Modifier.weight(1f)) {
                        Text("Message")
                    }
                }
            }
        },
        confirmButton = {
            NeonGlowButton(
                text = if (isFollowing) "Following" else "Follow",
                onClick = onToggleFollow
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
