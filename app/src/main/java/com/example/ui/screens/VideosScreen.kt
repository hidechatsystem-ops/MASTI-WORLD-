package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwipeVertical
import androidx.compose.material.icons.filled.ViewStream
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BlockedUser
import com.example.data.model.FollowRelation
import com.example.data.model.SavedVideo
import com.example.data.model.UiState
import com.example.data.model.VideoPost
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGlowButton
import com.example.ui.components.ShimmerPlaceholderCard
import com.example.ui.components.VerticalVideoFeed
import com.example.ui.components.starterPlaceholderFeedVideos
import com.example.ui.theme.LocalMastiColors

@Composable
fun VideosScreen(
    videosState: UiState<List<VideoPost>>,
    followsState: UiState<List<FollowRelation>>,
    savedVideosState: UiState<List<SavedVideo>>,
    currentUserId: String,
    blockedUsers: List<BlockedUser>,
    reducedMotion: Boolean = false,
    onOpenSearch: () -> Unit,
    onOpenQuickUpload: () -> Unit,
    onSelectVideo: (VideoPost) -> Unit,
    onLikeVideo: (VideoPost) -> Unit,
    onShareVideo: (VideoPost) -> Unit,
    onToggleSaveVideo: (VideoPost) -> Unit,
    onOpenComments: (VideoPost) -> Unit,
    onOpenCreator: (VideoPost) -> Unit,
    onDeleteVideo: (VideoPost) -> Unit,
    onReportVideo: (VideoPost) -> Unit,
    onBlockCreator: (VideoPost) -> Unit
) {
    val mastiColors = LocalMastiColors.current
    val feedChannels = listOf("for_you" to "For You", "following" to "Following", "trending" to "Trending", "saved" to "Saved")
    val categories = listOf("all", "vibes", "dance", "music", "gaming", "comedy")
    val qualities = listOf("auto", "1080p", "720p", "480p")

    var selectedChannel by remember { mutableStateOf("for_you") }
    var selectedCategory by remember { mutableStateOf("all") }
    var swipeMode by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(true) }
    var qualityIndex by remember { mutableStateOf(0) }

    val blockedIds = remember(blockedUsers) { blockedUsers.map { it.blockedUid }.toSet() }
    val followingIds = remember(followsState) {
        (followsState as? UiState.Success)?.data?.map { it.targetUid }?.toSet().orEmpty()
    }
    val savedIds = remember(savedVideosState) {
        (savedVideosState as? UiState.Success)?.data?.map { it.videoId }?.toSet().orEmpty()
    }
    val activeQuality = qualities[qualityIndex % qualities.size]

    val headerSection: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(text = "Videos", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (swipeMode) "Full-screen swipe reels • ${activeQuality.uppercase()}" else "Creator feed • ${activeQuality.uppercase()} adaptive",
                        style = MaterialTheme.typography.bodyMedium,
                        color = mastiColors.mutedText
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { swipeMode = !swipeMode },
                        modifier = Modifier.testTag("toggle_swipe_reels_button")
                    ) {
                        Icon(
                            imageVector = if (swipeMode) Icons.Filled.ViewStream else Icons.Filled.SwipeVertical,
                            contentDescription = if (swipeMode) "Switch to feed list" else "Switch to swipe reels",
                            tint = mastiColors.neonPurple
                        )
                    }
                    IconButton(onClick = onOpenSearch) {
                        Icon(Icons.Filled.Search, contentDescription = "Search videos")
                    }
                    NeonGlowButton(
                        text = "Upload",
                        icon = Icons.Filled.Add,
                        onClick = onOpenQuickUpload,
                        testTag = "videos_upload_button"
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(feedChannels) { (key, label) ->
                    FilterChip(
                        selected = selectedChannel == key,
                        onClick = { selectedChannel = key },
                        label = { Text(label) }
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
        }
    }

    when (videosState) {
        is UiState.Loading -> {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp)) {
                headerSection()
                Spacer(Modifier.height(14.dp))
                ShimmerPlaceholderCard(height = 240.dp)
                Spacer(Modifier.height(14.dp))
                ShimmerPlaceholderCard(height = 180.dp)
            }
        }
        is UiState.Error -> {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp)) {
                headerSection()
                Spacer(Modifier.height(14.dp))
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Could not load videos: ${videosState.message}")
                }
            }
        }
        is UiState.Success -> {
            val firestoreVideos = videosState.data.filterNot { it.userId in blockedIds }
            val feedSource = remember(firestoreVideos, blockedIds) {
                val starter = starterPlaceholderFeedVideos.filterNot { it.userId in blockedIds }
                firestoreVideos + starter
            }
            val channelFiltered = when (selectedChannel) {
                "following" -> feedSource.filter { it.userId in followingIds || it.userId == currentUserId }
                "trending" -> feedSource.sortedByDescending { it.likesCount + it.sharesCount }
                "saved" -> feedSource.filter { it.id in savedIds }
                else -> feedSource
            }
            val filtered = channelFiltered.filter { selectedCategory == "all" || it.category == selectedCategory }

            if (filtered.isEmpty()) {
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp)) {
                    headerSection()
                    Spacer(Modifier.height(14.dp))
                    GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = when (selectedChannel) {
                                "following" -> "Follow creators to see their drops here"
                                "saved" -> "No saved videos yet"
                                else -> "No videos in this category yet"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Tap Bookmark on any video to save it, or Upload an original clip.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = mastiColors.mutedText
                        )
                    }
                }
            } else {
                VerticalVideoFeed(
                    videos = filtered,
                    currentUserId = currentUserId,
                    savedVideoIds = savedIds,
                    isMuted = isMuted,
                    activeQuality = activeQuality,
                    swipeMode = swipeMode,
                    reducedMotion = reducedMotion,
                    onToggleMute = { isMuted = !isMuted },
                    onCycleQuality = { qualityIndex = (qualityIndex + 1) % qualities.size },
                    onSelectVideo = onSelectVideo,
                    onLikeVideo = onLikeVideo,
                    onShareVideo = onShareVideo,
                    onToggleSaveVideo = onToggleSaveVideo,
                    onOpenComments = onOpenComments,
                    onOpenCreator = onOpenCreator,
                    onDeleteVideo = onDeleteVideo,
                    onReportVideo = onReportVideo,
                    onBlockCreator = onBlockCreator,
                    headerContent = headerSection
                )
            }
        }
    }
}
