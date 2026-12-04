package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppNotificationItem
import com.example.data.model.BlockedUser
import com.example.data.model.FriendActivityItem
import com.example.data.model.MiniGameInfo
import com.example.data.model.PublicProfile
import com.example.data.model.StoryItem
import com.example.data.model.UiState
import com.example.data.model.VideoPost
import com.example.ui.components.AnimatedFrameAvatar
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGlowButton
import com.example.ui.components.ShimmerPlaceholderCard
import com.example.ui.components.StoryViewerDialog
import com.example.ui.components.resolveMastiDrawable
import com.example.ui.theme.LocalMastiColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    profileState: UiState<PublicProfile?>,
    profilePhotoUrl: String = "",
    videosState: UiState<List<VideoPost>>,
    storiesState: UiState<List<StoryItem>>,
    publicProfilesState: UiState<List<PublicProfile>>,
    blockedUsers: List<BlockedUser>,
    friendsActivity: List<FriendActivityItem>,
    popularGames: List<MiniGameInfo>,
    notifications: List<AppNotificationItem>,
    isAdmin: Boolean = false,
    onOpenSearch: () -> Unit,
    onOpenQuickUpload: () -> Unit,
    onOpenGamesTab: () -> Unit,
    onOpenVideosTab: () -> Unit,
    onSelectVideo: (VideoPost) -> Unit,
    onLikeVideo: (VideoPost) -> Unit,
    onReportVideo: (VideoPost) -> Unit,
    onOpenStoryCreator: () -> Unit,
    onReactStory: (String) -> Unit,
    onOpenVoiceStatus: () -> Unit,
    onOpenAiStudio: () -> Unit,
    onOpenWatchTogether: () -> Unit,
    onOpenMembership: () -> Unit,
    onOpenAdminDashboard: () -> Unit
) {
    val mastiColors = LocalMastiColors.current
    var showNotifications by remember { mutableStateOf(false) }
    var activeStory by remember { mutableStateOf<StoryItem?>(null) }
    val blockedIds = remember(blockedUsers) { blockedUsers.map { it.blockedUid }.toSet() }
    val profile = (profileState as? UiState.Success)?.data
    val stories = (storiesState as? UiState.Success)?.data.orEmpty().filterNot { it.userId in blockedIds }
    val allProfiles = (publicProfilesState as? UiState.Success)?.data.orEmpty().filterNot { it.userId in blockedIds }

    val todayMonthDay = remember { SimpleDateFormat("MM-dd", Locale.US).format(Date()) }
    val birthdayProfiles = remember(allProfiles, profile, todayMonthDay) {
        allProfiles.filter { it.birthdayMonthDay == todayMonthDay && it.birthdayMonthDay.isNotBlank() }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Welcome Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    AnimatedFrameAvatar(
                        profileFrame = profile?.profileFrame ?: "none",
                        avatarKey = profile?.avatarKey ?: "emblem",
                        photoUrl = profilePhotoUrl,
                        size = 52.dp,
                        contentDescription = "Your profile avatar"
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Hey, ${profile?.displayName?.ifBlank { "Creator" } ?: "Creator"}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Your Friends. Your Videos. Your Masti.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = mastiColors.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.testTag("home_search_button")
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = "Search Masti World")
                    }
                    IconButton(
                        onClick = { showNotifications = true },
                        modifier = Modifier.testTag("home_notifications_button")
                    ) {
                        Icon(
                            Icons.Filled.Notifications,
                            contentDescription = "Notifications",
                            tint = mastiColors.neonPurple
                        )
                    }
                }
            }
        }

        // Voice Status Chip & 24h Stories Strip
        item {
            Surface(
                color = mastiColors.electricPurple.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, mastiColors.glowBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenVoiceStatus)
                    .testTag("home_voice_status_chip")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = mastiColors.neonPurple)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (!profile?.voiceStatusText.isNullOrBlank()) {
                                "Voice Status (${profile?.voiceStatusDurationSec ?: 8}s): ${profile?.voiceStatusText}"
                            } else {
                                "Set your 24h Voice Status"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Tap to update audio mood note",
                            style = MaterialTheme.typography.labelSmall,
                            color = mastiColors.mutedText
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            SectionHeader(title = "24h Stories", actionLabel = "Add Story", onAction = onOpenStoryCreator)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                item(key = "add_story_pill") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(72.dp)
                            .clickable(onClick = onOpenStoryCreator)
                            .testTag("home_add_story_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(mastiColors.electricPurple.copy(alpha = 0.25f))
                                .border(2.dp, mastiColors.neonPurple, CircleShape)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Create story", tint = Color.White)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Your Story", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
                items(stories, key = { it.id }) { story ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(74.dp)
                            .clickable { activeStory = story }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 2.5.dp,
                                    color = if (story.closeFriendsOnly) mastiColors.safeGreen else mastiColors.neonPurple,
                                    shape = CircleShape
                                )
                                .padding(3.dp)
                        ) {
                            Image(
                                painter = painterResource(id = resolveMastiDrawable(story.mediaKey)),
                                contentDescription = story.creatorDisplayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "@${story.creatorUsername}",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Birthday Reminder Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Cake, contentDescription = null, tint = mastiColors.magentaSpark)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        val bdayText = if (birthdayProfiles.isNotEmpty()) {
                            "Birthday today: ${birthdayProfiles.joinToString { "@${it.username}" }} 🎉"
                        } else if (!profile?.birthdayMonthDay.isNullOrBlank()) {
                            "Your birthday reminder (${profile?.birthdayMonthDay}) is active for friends."
                        } else {
                            "Birthday Reminders: Add your MM-DD date in Edit Profile."
                        }
                        Text("Birthday Radar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(bdayText, style = MaterialTheme.typography.bodyMedium, color = mastiColors.mutedText)
                    }
                }
            }
        }

        // Quick Upload Hero Banner
        item {
            GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Drop Your Next Vibe", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Adaptive video quality, compression preview & ownership protection.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = mastiColors.mutedText
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    NeonGlowButton(
                        text = "Upload",
                        icon = Icons.Filled.Add,
                        onClick = onOpenQuickUpload,
                        testTag = "home_quick_upload_button"
                    )
                }
            }
        }

        // Masti 2.0 Experiences Hub
        item {
            SectionHeader(title = "Masti Experiences", actionLabel = null, onAction = {})
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HubShortcutCard(
                    title = "Masti AI",
                    subtitle = "Captions, Replies & Art",
                    icon = Icons.Filled.AutoAwesome,
                    tint = mastiColors.neonPurple,
                    onClick = onOpenAiStudio,
                    modifier = Modifier.weight(1f).testTag("home_ai_hub_card")
                )
                HubShortcutCard(
                    title = "Watch Party",
                    subtitle = "Sync Rooms",
                    icon = Icons.Filled.LiveTv,
                    tint = mastiColors.cyanPulse,
                    onClick = onOpenWatchTogether,
                    modifier = Modifier.weight(1f).testTag("home_watch_hub_card")
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HubShortcutCard(
                    title = "Masti+",
                    subtitle = "Themes & Frames",
                    icon = Icons.Filled.WorkspacePremium,
                    tint = mastiColors.warnAmber,
                    onClick = onOpenMembership,
                    modifier = Modifier.weight(1f).testTag("home_membership_hub_card")
                )
                if (isAdmin) {
                    HubShortcutCard(
                        title = "Admin Panel",
                        subtitle = "Reports & Toggles",
                        icon = Icons.Filled.AdminPanelSettings,
                        tint = mastiColors.safeGreen,
                        onClick = onOpenAdminDashboard,
                        modifier = Modifier.weight(1f).testTag("home_admin_hub_card")
                    )
                } else {
                    HubShortcutCard(
                        title = "Arcade",
                        subtitle = "${popularGames.size} Mini-Games",
                        icon = Icons.Filled.SportsEsports,
                        tint = mastiColors.magentaSpark,
                        onClick = onOpenGamesTab,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Trending Videos Section
        item {
            SectionHeader(title = "Trending Videos", actionLabel = "See All", onAction = onOpenVideosTab)
            Spacer(Modifier.height(10.dp))
            when (videosState) {
                is UiState.Loading -> ShimmerPlaceholderCard(height = 160.dp)
                is UiState.Error -> GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Unable to load trending videos: ${videosState.message}")
                }
                is UiState.Success -> {
                    val visibleVideos = videosState.data.filterNot { it.userId in blockedIds }
                    if (visibleVideos.isEmpty()) {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("No trending drops yet. Tap Upload above to share the first clip!", color = mastiColors.mutedText)
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(visibleVideos.take(6), key = { it.id }) { video ->
                                TrendingVideoCard(video = video, onClick = { onSelectVideo(video) })
                            }
                        }
                    }
                }
            }
        }

        // Friends Activity Section
        item {
            SectionHeader(title = "Friends Activity", actionLabel = null, onAction = {})
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(friendsActivity.filterNot { it.userId in blockedIds }, key = { it.userId }) { friend ->
                    GlassCard(contentPadding = 12.dp, modifier = Modifier.width(185.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box {
                                Image(
                                    painter = painterResource(id = resolveMastiDrawable(friend.avatarKey)),
                                    contentDescription = friend.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(40.dp).clip(CircleShape)
                                )
                                if (friend.online) {
                                    Box(
                                        modifier = Modifier
                                            .size(11.dp)
                                            .align(Alignment.BottomEnd)
                                            .clip(CircleShape)
                                            .background(mastiColors.safeGreen)
                                            .border(1.5.dp, MaterialTheme.colorScheme.background, CircleShape)
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(friend.displayName, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("@${friend.username}", style = MaterialTheme.typography.labelSmall, color = mastiColors.neonPurple, maxLines = 1)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(friend.activityText, style = MaterialTheme.typography.bodyMedium, color = mastiColors.mutedText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Popular Games Section (2 spotlight cards)
        item {
            SectionHeader(title = "Popular Games", actionLabel = "Arcade", onAction = onOpenGamesTab)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                popularGames.take(2).forEach { game ->
                    GlassCard(
                        glowingBorder = true,
                        onClick = onOpenGamesTab,
                        contentPadding = 12.dp,
                        modifier = Modifier.weight(1f).testTag("home_game_${game.id}")
                    ) {
                        Image(
                            painter = painterResource(id = resolveMastiDrawable(game.thumbnailKey)),
                            contentDescription = game.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(84.dp).clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.height(8.dp))
                        Surface(color = mastiColors.electricPurple.copy(alpha = 0.28f), shape = RoundedCornerShape(6.dp)) {
                            Text(game.badge, style = MaterialTheme.typography.labelSmall, color = mastiColors.neonPurple, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(game.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(game.playersOnline, style = MaterialTheme.typography.labelSmall, color = mastiColors.mutedText)
                    }
                }
            }
        }

        // Recommended Content Section
        item {
            SectionHeader(title = "Recommended For You", actionLabel = null, onAction = {})
        }

        val recommended = (videosState as? UiState.Success)?.data
            ?.filterNot { it.userId in blockedIds }
            .orEmpty()

        if (recommended.isEmpty()) {
            item {
                GlassCard(onClick = onOpenGamesTab, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = mastiColors.neonPurple, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Jump into Neon Tap Blitz", style = MaterialTheme.typography.titleMedium)
                            Text("Set a new high score while community videos load.", style = MaterialTheme.typography.bodyMedium, color = mastiColors.mutedText)
                        }
                    }
                }
            }
        } else {
            items(recommended.take(4), key = { "rec_${it.id}" }) { video ->
                GlassCard(onClick = { onSelectVideo(video) }, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = resolveMastiDrawable(video.thumbnailKey)),
                            contentDescription = video.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(width = 104.dp, height = 74.dp).clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(video.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("@${video.creatorUsername} • ${video.category}", style = MaterialTheme.typography.labelMedium, color = mastiColors.neonPurple)
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onLikeVideo(video) }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Filled.Favorite, contentDescription = "Like video", tint = mastiColors.magentaSpark, modifier = Modifier.size(18.dp))
                                }
                                Text("${video.likesCount}", style = MaterialTheme.typography.labelMedium)
                                Spacer(Modifier.width(10.dp))
                                IconButton(onClick = { onReportVideo(video) }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Filled.Flag, contentDescription = "Report video", tint = mastiColors.mutedText, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    activeStory?.let { story ->
        StoryViewerDialog(
            story = story,
            onDismiss = { activeStory = null },
            onReact = { onReactStory(story.id) }
        )
    }

    if (showNotifications) {
        AlertDialog(
            onDismissRequest = { showNotifications = false },
            containerColor = mastiColors.secondaryBackground,
            title = { Text("Notifications", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    notifications.forEach { item ->
                        Surface(
                            color = mastiColors.glassSurface,
                            border = BorderStroke(1.dp, mastiColors.subtleBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(item.title, style = MaterialTheme.typography.labelLarge)
                                    Text(item.timeAgo, style = MaterialTheme.typography.labelSmall, color = mastiColors.mutedText)
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(item.body, style = MaterialTheme.typography.bodyMedium, color = mastiColors.mutedText)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showNotifications = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun HubShortcutCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(glowingBorder = true, onClick = onClick, contentPadding = 12.dp, modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.22f))
            ) {
                Icon(icon, contentDescription = title, tint = tint)
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = LocalMastiColors.current.mutedText, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, actionLabel: String?, onAction: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (actionLabel != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, color = LocalMastiColors.current.neonPurple)
            }
        }
    }
}

@Composable
private fun TrendingVideoCard(video: VideoPost, onClick: () -> Unit) {
    val mastiColors = LocalMastiColors.current
    GlassCard(glowingBorder = true, onClick = onClick, contentPadding = 10.dp, modifier = Modifier.width(210.dp)) {
        Box(modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(14.dp))) {
            Image(
                painter = painterResource(id = resolveMastiDrawable(video.thumbnailKey)),
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f)))
                )
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(38.dp).align(Alignment.Center).clip(CircleShape)
                    .background(mastiColors.electricPurple.copy(alpha = 0.85f))
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White)
            }
            Text(
                text = video.category.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(video.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("@${video.creatorUsername} • ${video.likesCount} likes", style = MaterialTheme.typography.labelSmall, color = mastiColors.mutedText, maxLines = 1)
    }
}
