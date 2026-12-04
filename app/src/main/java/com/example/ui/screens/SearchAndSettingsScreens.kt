package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BlockedUser
import com.example.data.model.FollowRelation
import com.example.data.model.MiniGameInfo
import com.example.data.model.PublicProfile
import com.example.data.model.SafetyReport
import com.example.data.model.UiState
import com.example.data.model.UserSettings
import com.example.data.model.VideoPost
import com.example.ui.components.GlassCard
import com.example.ui.components.resolveMastiDrawable
import com.example.ui.theme.LocalMastiColors

@Composable
fun SearchScreen(
    currentUserId: String,
    publicProfilesState: UiState<List<PublicProfile>>,
    publicVideosState: UiState<List<VideoPost>>,
    followsState: UiState<List<FollowRelation>>,
    games: List<MiniGameInfo>,
    blockedUsers: List<BlockedUser>,
    onBack: () -> Unit,
    onSelectVideo: (VideoPost) -> Unit,
    onOpenGames: () -> Unit,
    onToggleFollow: (PublicProfile) -> Unit,
    onSendFriendRequest: (toUid: String, toUsername: String) -> Unit,
    onOpenChat: (otherUid: String, otherName: String) -> Unit,
    onBlockUser: (uid: String, username: String) -> Unit,
    onReportUser: (uid: String, displayName: String) -> Unit
) {
    BackHandler { onBack() }
    val mastiColors = LocalMastiColors.current
    var query by remember { mutableStateOf("") }
    val blockedIds = remember(blockedUsers) { blockedUsers.map { it.blockedUid }.toSet() }
    val followingIds = remember(followsState) {
        (followsState as? UiState.Success)?.data?.map { it.targetUid }?.toSet().orEmpty()
    }

    val profiles = (publicProfilesState as? UiState.Success)?.data.orEmpty()
        .filter { it.userId != currentUserId && it.userId !in blockedIds }
        .filter {
            query.isBlank() ||
                it.displayName.contains(query, ignoreCase = true) ||
                it.username.contains(query, ignoreCase = true)
        }

    val videos = (publicVideosState as? UiState.Success)?.data.orEmpty()
        .filter { it.userId !in blockedIds }
        .filter {
            query.isBlank() ||
                it.title.contains(query, ignoreCase = true) ||
                it.creatorUsername.contains(query, ignoreCase = true) ||
                it.category.contains(query, ignoreCase = true)
        }

    val matchingGames = games.filter {
        query.isBlank() || it.title.contains(query, ignoreCase = true) || it.subtitle.contains(query, ignoreCase = true)
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("search_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("Search creators, videos, games...") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("search_input")
            )
        }

        Spacer(Modifier.height(12.dp))
        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Text("Creators (Public Profiles Only)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (profiles.isEmpty()) {
                item {
                    Text("No matching public creators.", style = MaterialTheme.typography.bodyMedium, color = mastiColors.mutedText)
                }
            } else {
                items(profiles, key = { it.userId }) { creator ->
                    val isFollowing = creator.userId in followingIds
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Image(
                                        painter = painterResource(id = resolveMastiDrawable(creator.avatarKey)),
                                        contentDescription = creator.displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(44.dp).clip(CircleShape)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(creator.displayName, style = MaterialTheme.typography.titleMedium)
                                        Text("@${creator.username}", style = MaterialTheme.typography.labelMedium, color = mastiColors.neonPurple)
                                    }
                                }
                                OutlinedButton(onClick = { onToggleFollow(creator) }) {
                                    if (isFollowing) {
                                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    Text(if (isFollowing) "Following" else "Follow")
                                }
                            }
                            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                IconButton(onClick = { onSendFriendRequest(creator.userId, creator.username) }) {
                                    Icon(Icons.Filled.PersonAdd, contentDescription = "Add friend")
                                }
                                IconButton(onClick = { onOpenChat(creator.userId, creator.displayName) }) {
                                    Icon(Icons.Filled.ChatBubble, contentDescription = "Chat")
                                }
                                IconButton(onClick = { onReportUser(creator.userId, creator.displayName) }) {
                                    Icon(Icons.Filled.Flag, contentDescription = "Report user", tint = mastiColors.warnAmber)
                                }
                                IconButton(onClick = { onBlockUser(creator.userId, creator.username) }) {
                                    Icon(Icons.Filled.Block, contentDescription = "Block user", tint = mastiColors.dangerRose)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Text("Videos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(videos, key = { "search_vid_${it.id}" }) { video ->
                GlassCard(onClick = { onSelectVideo(video) }, modifier = Modifier.fillMaxWidth()) {
                    Text(video.title, style = MaterialTheme.typography.titleMedium)
                    Text("@${video.creatorUsername} • ${video.category}", style = MaterialTheme.typography.labelSmall, color = mastiColors.neonPurple)
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Text("Games", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(matchingGames, key = { "search_game_${it.id}" }) { game ->
                GlassCard(onClick = onOpenGames, modifier = Modifier.fillMaxWidth()) {
                    Text(game.title, style = MaterialTheme.typography.titleMedium)
                    Text(game.subtitle, style = MaterialTheme.typography.bodyMedium, color = mastiColors.mutedText)
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    settingsState: UiState<UserSettings?>,
    blockedUsers: List<BlockedUser>,
    reports: List<SafetyReport>,
    onBack: () -> Unit,
    onSaveSettings: (
        privateAccount: Boolean,
        friendRequestPolicy: String,
        restrictUnknownDms: Boolean,
        contentModerationEnabled: Boolean,
        darkThemeEnabled: Boolean,
        showOnlineStatus: Boolean
    ) -> Unit,
    onUnblockUser: (blockedUid: String) -> Unit,
    onDeleteAccount: () -> Unit,
    onLogout: () -> Unit
) {
    BackHandler { onBack() }
    val mastiColors = LocalMastiColors.current
    val current = (settingsState as? UiState.Success)?.data ?: UserSettings()

    var privateAccount by remember(current) { mutableStateOf(current.privateAccount) }
    var friendPolicy by remember(current) { mutableStateOf(current.friendRequestPolicy) }
    var restrictUnknownDms by remember(current) { mutableStateOf(current.restrictUnknownDms) }
    var contentModeration by remember(current) { mutableStateOf(current.contentModerationEnabled) }
    var darkTheme by remember(current) { mutableStateOf(current.darkThemeEnabled) }
    var showOnlineStatus by remember(current) { mutableStateOf(current.showOnlineStatus) }
    var showGuidelines by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Settings & Social Safety", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = mastiColors.safeGreen)
                        Spacer(Modifier.width(8.dp))
                        Text("Privacy & Safety Controls", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(12.dp))

                    SettingSwitchRow(
                        title = "Private Account",
                        subtitle = "Hide your public profile from discovery & search",
                        checked = privateAccount,
                        onCheckedChange = {
                            privateAccount = it
                            onSaveSettings(privateAccount, friendPolicy, restrictUnknownDms, contentModeration, darkTheme, showOnlineStatus)
                        }
                    )
                    SettingSwitchRow(
                        title = "Show Online Status",
                        subtitle = "Let friends see when you're active in Chat",
                        checked = showOnlineStatus,
                        onCheckedChange = {
                            showOnlineStatus = it
                            onSaveSettings(privateAccount, friendPolicy, restrictUnknownDms, contentModeration, darkTheme, showOnlineStatus)
                        }
                    )
                    SettingSwitchRow(
                        title = "Restrict DMs from Unknown Users",
                        subtitle = "Filter messages from people outside your friend circle",
                        checked = restrictUnknownDms,
                        onCheckedChange = {
                            restrictUnknownDms = it
                            onSaveSettings(privateAccount, friendPolicy, restrictUnknownDms, contentModeration, darkTheme, showOnlineStatus)
                        }
                    )
                    SettingSwitchRow(
                        title = "Content Moderation Shield",
                        subtitle = "Screen captions, bios, comments, and messages",
                        checked = contentModeration,
                        onCheckedChange = {
                            contentModeration = it
                            onSaveSettings(privateAccount, friendPolicy, restrictUnknownDms, contentModeration, darkTheme, showOnlineStatus)
                        }
                    )
                    SettingSwitchRow(
                        title = "Dark Obsidian Theme",
                        subtitle = "Toggle between Neon Obsidian Dark and Violet Light",
                        checked = darkTheme,
                        onCheckedChange = {
                            darkTheme = it
                            onSaveSettings(privateAccount, friendPolicy, restrictUnknownDms, contentModeration, darkTheme, showOnlineStatus)
                        }
                    )

                    Spacer(Modifier.height(10.dp))
                    Text("Who can send Friend Requests", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("everyone" to "Everyone", "friends_of_friends" to "Mutuals", "off" to "Nobody").forEach { (key, label) ->
                            FilterChip(
                                selected = friendPolicy == key,
                                onClick = {
                                    friendPolicy = key
                                    onSaveSettings(privateAccount, friendPolicy, restrictUnknownDms, contentModeration, darkTheme, showOnlineStatus)
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            item {
                GlassCard(onClick = { showGuidelines = true }, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Gavel, contentDescription = null, tint = mastiColors.neonPurple)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Community Guidelines & Safety Charter", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Review creator ownership, kindness & zero-gambling policies", style = MaterialTheme.typography.bodySmall, color = mastiColors.mutedText)
                        }
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Blocked Users (${blockedUsers.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    if (blockedUsers.isEmpty()) {
                        Text("No blocked accounts.", style = MaterialTheme.typography.bodyMedium, color = mastiColors.mutedText)
                    } else {
                        blockedUsers.forEach { blocked ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            ) {
                                Text("@${blocked.blockedUsername}", style = MaterialTheme.typography.bodyLarge)
                                TextButton(onClick = { onUnblockUser(blocked.blockedUid) }) { Text("Unblock") }
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Submitted Safety Reports (${reports.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    if (reports.isEmpty()) {
                        Text("No reports submitted.", style = MaterialTheme.typography.bodyMedium, color = mastiColors.mutedText)
                    } else {
                        reports.take(5).forEach { rep ->
                            Text("• ${rep.targetType.uppercase()}: ${rep.reason} (${rep.status})", style = MaterialTheme.typography.bodyMedium, color = mastiColors.mutedText)
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    border = BorderStroke(1.dp, mastiColors.warnAmber),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("delete_account_data_button")
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = mastiColors.warnAmber)
                    Spacer(Modifier.width(8.dp))
                    Text("Delete My Account Data", color = mastiColors.warnAmber, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onLogout,
                    border = BorderStroke(1.dp, mastiColors.dangerRose),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = mastiColors.dangerRose)
                    Spacer(Modifier.width(8.dp))
                    Text(text = "Log Out", color = mastiColors.dangerRose, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showGuidelines) {
        AlertDialog(
            onDismissRequest = { showGuidelines = false },
            containerColor = mastiColors.secondaryBackground,
            title = { Text("MASTI WORLD Community Guidelines", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "1. Respect everyone — zero harassment, hate speech, or spam.\n" +
                        "2. Only upload videos you created or have permission to share.\n" +
                        "3. Masti Arcade is purely for fun — no real-money wagering.\n" +
                        "4. Never share private emails or sensitive credentials publicly.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = { TextButton(onClick = { showGuidelines = false }) { Text("Got It") } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = mastiColors.secondaryBackground,
            title = { Text("Delete Account Data?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This deletes your MASTI WORLD public profile, settings, and leaderboard record from Firestore and logs you out.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteAccount()
                }) {
                    Text("Delete Permanently", color = mastiColors.dangerRose, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SettingSwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = LocalMastiColors.current.mutedText)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
