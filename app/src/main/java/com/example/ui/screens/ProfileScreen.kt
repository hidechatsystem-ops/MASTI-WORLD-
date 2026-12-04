package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FollowRelation
import com.example.data.model.PublicProfile
import com.example.data.model.SavedVideo
import com.example.data.model.UiState
import com.example.data.model.VideoPost
import com.example.ui.components.AnimatedFrameAvatar
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGlowButton
import com.example.ui.components.ShimmerPlaceholderCard
import com.example.ui.components.frameLabel
import com.example.ui.components.profileThemePalette
import com.example.ui.components.resolveMastiDrawable
import com.example.ui.theme.LocalMastiColors

@Composable
fun ProfileScreen(
    profileState: UiState<PublicProfile?>,
    profilePhotoUrl: String = "",
    myVideosState: UiState<List<VideoPost>>,
    savedVideosState: UiState<List<SavedVideo>>,
    followsState: UiState<List<FollowRelation>>,
    isAdmin: Boolean = false,
    onEditProfile: () -> Unit,
    onOpenVoiceStatus: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenQuickUpload: () -> Unit,
    onOpenMembership: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onSelectVideo: (VideoPost) -> Unit,
    onDeleteVideo: (VideoPost) -> Unit,
    onToggleCloseFriend: (targetUid: String, closeFriend: Boolean) -> Unit
) {
    val mastiColors = LocalMastiColors.current
    val profile = (profileState as? UiState.Success)?.data
    val myVideos = (myVideosState as? UiState.Success)?.data.orEmpty()
    val savedVideos = (savedVideosState as? UiState.Success)?.data.orEmpty()
    val follows = (followsState as? UiState.Success)?.data.orEmpty()
    val themePalette = profileThemePalette(profile?.profileTheme ?: "obsidian_neon")

    var activeSection by remember { mutableStateOf("videos") }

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
                Text(text = "Profile", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("profile_settings_button")) {
                    Icon(Icons.Filled.Settings, contentDescription = "Open Settings")
                }
            }
        }

        item {
            if (profileState is UiState.Loading) {
                ShimmerPlaceholderCard(height = 190.dp)
            } else {
                GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimatedFrameAvatar(
                            profileFrame = profile?.profileFrame ?: "none",
                            avatarKey = profile?.avatarKey ?: "emblem",
                            photoUrl = profilePhotoUrl,
                            size = 82.dp,
                            contentDescription = "Profile photo"
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = profile?.displayName?.ifBlank { "Masti Creator" } ?: "Masti Creator",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (profile?.privateAccount == true) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.Filled.Lock, contentDescription = "Private Account", tint = themePalette.accent, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(
                                text = "@${profile?.username?.ifBlank { "masti_creator" } ?: "masti_creator"}",
                                style = MaterialTheme.typography.labelLarge,
                                color = themePalette.accent
                            )
                            Text(
                                text = "${themePalette.label} • ${frameLabel(profile?.profileFrame ?: "none")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = mastiColors.mutedText
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = profile?.bio?.ifBlank { "Ready for Masti World!" } ?: "Ready for Masti World!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = mastiColors.mutedText
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            color = themePalette.accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, themePalette.accent.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).clickable(onClick = onOpenVoiceStatus)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = themePalette.accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = profile?.voiceStatusText?.ifBlank { "Add Voice Status" } ?: "Add Voice Status",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (!profile?.birthdayMonthDay.isNullOrBlank()) {
                            Surface(
                                color = mastiColors.magentaSpark.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                                    Icon(Icons.Filled.Cake, contentDescription = "Birthday", tint = mastiColors.magentaSpark, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(profile?.birthdayMonthDay.orEmpty(), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                        ProfileStatItem(count = maxOf(profile?.postsCount ?: 0L, myVideos.size.toLong()), label = "Posts")
                        ProfileStatItem(count = profile?.followersCount ?: 0L, label = "Followers")
                        ProfileStatItem(count = maxOf(profile?.followingCount ?: 0L, follows.size.toLong()), label = "Following")
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onEditProfile,
                            border = BorderStroke(1.dp, themePalette.accent),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit")
                        }
                        NeonGlowButton(
                            text = "Upload",
                            icon = Icons.Filled.Add,
                            onClick = onOpenQuickUpload,
                            testTag = "profile_upload_button",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onOpenMembership,
                            border = BorderStroke(1.dp, mastiColors.warnAmber.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = mastiColors.warnAmber, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Masti+")
                        }
                        if (isAdmin) {
                            OutlinedButton(
                                onClick = onOpenAdminDashboard,
                                border = BorderStroke(1.dp, mastiColors.safeGreen),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = mastiColors.safeGreen, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Admin")
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = activeSection == "videos", onClick = { activeSection = "videos" }, label = { Text("My Videos (${myVideos.size})") })
                FilterChip(selected = activeSection == "saved", onClick = { activeSection = "saved" }, label = { Text("Saved (${savedVideos.size})") })
                FilterChip(selected = activeSection == "following", onClick = { activeSection = "following" }, label = { Text("Circle (${follows.size})") })
            }
        }

        when (activeSection) {
            "videos" -> {
                if (myVideos.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("No uploaded videos yet", style = MaterialTheme.typography.titleMedium)
                            Text("Tap Upload to publish your first original clip.", style = MaterialTheme.typography.bodyMedium, color = mastiColors.mutedText)
                        }
                    }
                } else {
                    items(myVideos, key = { it.id }) { video ->
                        GlassCard(onClick = { onSelectVideo(video) }, modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(id = resolveMastiDrawable(video.thumbnailKey)),
                                    contentDescription = video.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(width = 96.dp, height = 66.dp).clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(video.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${video.category.uppercase()} • ${video.qualityPreset.uppercase()} • ${video.likesCount} likes", style = MaterialTheme.typography.labelSmall, color = mastiColors.neonPurple)
                                }
                                IconButton(onClick = { onDeleteVideo(video) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete video", tint = mastiColors.dangerRose)
                                }
                            }
                        }
                    }
                }
            }
            "saved" -> {
                if (savedVideos.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("No saved videos yet", style = MaterialTheme.typography.titleMedium)
                            Text("Bookmark videos in the Videos feed to keep favorites handy.", style = MaterialTheme.typography.bodyMedium, color = mastiColors.mutedText)
                        }
                    }
                } else {
                    items(savedVideos, key = { it.id }) { saved ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(id = resolveMastiDrawable(saved.thumbnailKey)),
                                    contentDescription = saved.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(width = 84.dp, height = 58.dp).clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(saved.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("@${saved.creatorUsername} • ${saved.category}", style = MaterialTheme.typography.labelSmall, color = mastiColors.neonPurple)
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                if (follows.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Not following anyone yet", style = MaterialTheme.typography.titleMedium)
                            Text("Discover creators in Search and tap Follow or mark them as Close Friends.", style = MaterialTheme.typography.bodyMedium, color = mastiColors.mutedText)
                        }
                    }
                } else {
                    items(follows, key = { it.id }) { rel ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rel.targetDisplayName, style = MaterialTheme.typography.titleMedium)
                                    Text("@${rel.targetUsername}", style = MaterialTheme.typography.labelSmall, color = mastiColors.neonPurple)
                                }
                                IconButton(onClick = { onToggleCloseFriend(rel.targetUid, !rel.closeFriend) }) {
                                    Icon(
                                        imageVector = if (rel.closeFriend) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                        contentDescription = if (rel.closeFriend) "Remove Close Friend" else "Add to Close Friends",
                                        tint = if (rel.closeFriend) mastiColors.safeGreen else mastiColors.mutedText
                                    )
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
private fun ProfileStatItem(count: Long, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = count.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = LocalMastiColors.current.mutedText)
    }
}
