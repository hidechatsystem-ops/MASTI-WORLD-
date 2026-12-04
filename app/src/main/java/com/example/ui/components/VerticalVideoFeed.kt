package com.example.ui.components

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.VideoPost
import com.example.ui.theme.LocalMastiColors

fun resolvePlaceholderThumbnailUrl(video: VideoPost): String {
    if (video.thumbnailUrl.startsWith("https://")) return video.thumbnailUrl
    val seed = when (video.thumbnailKey) {
        "creator_vibe" -> "masti_vibe_${video.id.take(8).ifBlank { "stage" }}"
        "neon_arena" -> "masti_arena_${video.id.take(8).ifBlank { "arcade" }}"
        else -> "masti_neon_${video.id.take(8).ifBlank { "drop" }}"
    }
    return "https://picsum.photos/seed/$seed/720/960"
}

val starterPlaceholderFeedVideos: List<VideoPost> = listOf(
    VideoPost(
        id = "featured_coil_1",
        userId = "creator_zoya",
        creatorUsername = "zoya_beats",
        creatorDisplayName = "Zoya Beats",
        title = "Midnight Neon Synth Session",
        caption = "Live 128 BPM purple stage visualizer — tap heart or share with your crew!",
        category = "music",
        visibility = "public",
        ownershipConfirmed = true,
        likesCount = 428L,
        viewsCount = 5140L,
        thumbnailKey = "creator_vibe",
        thumbnailUrl = "https://picsum.photos/seed/masti_synth_stage/720/960",
        qualityPreset = "1080p"
    ),
    VideoPost(
        id = "featured_coil_2",
        userId = "creator_kabir",
        creatorUsername = "kabir_gg",
        creatorDisplayName = "Kabir GG",
        title = "Cyber Arcade Speedrun Highlight",
        caption = "New 320-point Neon Tap Blitz streak recorded live.",
        category = "gaming",
        visibility = "public",
        ownershipConfirmed = true,
        likesCount = 319L,
        viewsCount = 3820L,
        thumbnailKey = "neon_arena",
        thumbnailUrl = "https://picsum.photos/seed/masti_cyber_arcade/720/960",
        qualityPreset = "720p"
    ),
    VideoPost(
        id = "featured_coil_3",
        userId = "creator_meera",
        creatorUsername = "meera_sparks",
        creatorDisplayName = "Meera Sparks",
        title = "Backstage Laser Dance Drop",
        caption = "Weekend warm-up choreography under blacklight.",
        category = "dance",
        visibility = "public",
        ownershipConfirmed = true,
        likesCount = 592L,
        viewsCount = 7410L,
        thumbnailKey = "neon_stage",
        thumbnailUrl = "https://picsum.photos/seed/masti_laser_dance/720/960",
        qualityPreset = "auto"
    )
)

@Composable
fun VerticalVideoFeed(
    videos: List<VideoPost>,
    currentUserId: String,
    savedVideoIds: Set<String> = emptySet(),
    isMuted: Boolean = true,
    activeQuality: String = "auto",
    swipeMode: Boolean = false,
    reducedMotion: Boolean = false,
    onToggleMute: () -> Unit = {},
    onCycleQuality: () -> Unit = {},
    onSelectVideo: (VideoPost) -> Unit,
    onLikeVideo: (VideoPost) -> Unit,
    onToggleSaveVideo: (VideoPost) -> Unit = {},
    onOpenComments: (VideoPost) -> Unit = {},
    onOpenCreator: (VideoPost) -> Unit = {},
    onShareVideo: (VideoPost) -> Unit = {},
    onDeleteVideo: (VideoPost) -> Unit,
    onReportVideo: (VideoPost) -> Unit,
    onBlockCreator: (VideoPost) -> Unit,
    modifier: Modifier = Modifier,
    headerContent: (@Composable () -> Unit)? = null
) {
    val context = LocalContext.current
    val likedOverrides = remember { mutableStateMapOf<String, Boolean>() }

    fun triggerShare(video: VideoPost) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, video.title)
            putExtra(Intent.EXTRA_TEXT, "Watch \"${video.title}\" by @${video.creatorUsername} on MASTI WORLD!")
        }
        runCatching { context.startActivity(Intent.createChooser(shareIntent, "Share Masti Video")) }
        onShareVideo(video)
    }

    if (swipeMode && videos.isNotEmpty()) {
        val pagerState = rememberPagerState(pageCount = { videos.size })
        Column(modifier = modifier.fillMaxSize()) {
            if (headerContent != null) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    headerContent()
                }
            }
            VerticalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                pageSpacing = 14.dp,
                modifier = Modifier.weight(1f).fillMaxWidth().testTag("vertical_swipe_pager")
            ) { page ->
                val video = videos[page]
                val isLiked = likedOverrides[video.id] == true
                VerticalVideoFeedCard(
                    video = video,
                    isLiked = isLiked,
                    isSaved = video.id in savedVideoIds,
                    isOwner = video.userId == currentUserId,
                    isMuted = isMuted,
                    activeQuality = activeQuality,
                    reducedMotion = reducedMotion,
                    onToggleMute = onToggleMute,
                    onCycleQuality = onCycleQuality,
                    onSelect = { onSelectVideo(video) },
                    onLike = {
                        val alreadyLiked = likedOverrides[video.id] == true
                        likedOverrides[video.id] = !alreadyLiked
                        if (!alreadyLiked && !video.id.startsWith("featured_coil_")) onLikeVideo(video)
                    },
                    onToggleSave = { onToggleSaveVideo(video) },
                    onOpenComments = { onOpenComments(video) },
                    onOpenCreator = { onOpenCreator(video) },
                    onShare = { triggerShare(video) },
                    onDelete = { onDeleteVideo(video) },
                    onReport = { onReportVideo(video) },
                    onBlockCreator = { onBlockCreator(video) }
                )
            }
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = modifier.fillMaxSize().testTag("vertical_video_feed")
    ) {
        if (headerContent != null) {
            item(key = "feed_header") { headerContent() }
        }

        items(videos, key = { it.id }) { video ->
            val isLiked = likedOverrides[video.id] == true
            val isOwner = video.userId == currentUserId
            VerticalVideoFeedCard(
                video = video,
                isLiked = isLiked,
                isSaved = video.id in savedVideoIds,
                isOwner = isOwner,
                isMuted = isMuted,
                activeQuality = activeQuality,
                reducedMotion = reducedMotion,
                onToggleMute = onToggleMute,
                onCycleQuality = onCycleQuality,
                onSelect = { onSelectVideo(video) },
                onLike = {
                    val alreadyLiked = likedOverrides[video.id] == true
                    likedOverrides[video.id] = !alreadyLiked
                    if (!alreadyLiked && !video.id.startsWith("featured_coil_")) onLikeVideo(video)
                },
                onToggleSave = { onToggleSaveVideo(video) },
                onOpenComments = { onOpenComments(video) },
                onOpenCreator = { onOpenCreator(video) },
                onShare = { triggerShare(video) },
                onDelete = { onDeleteVideo(video) },
                onReport = { onReportVideo(video) },
                onBlockCreator = { onBlockCreator(video) }
            )
        }
    }
}

@Composable
fun VerticalVideoFeedCard(
    video: VideoPost,
    isLiked: Boolean,
    isSaved: Boolean = false,
    isOwner: Boolean,
    isMuted: Boolean = true,
    activeQuality: String = "auto",
    reducedMotion: Boolean = false,
    onToggleMute: () -> Unit = {},
    onCycleQuality: () -> Unit = {},
    onSelect: () -> Unit,
    onLike: () -> Unit,
    onToggleSave: () -> Unit = {},
    onOpenComments: () -> Unit = {},
    onOpenCreator: () -> Unit = {},
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onReport: () -> Unit,
    onBlockCreator: () -> Unit
) {
    val mastiColors = LocalMastiColors.current
    val context = LocalContext.current
    val fallbackRes = resolveMastiDrawable(video.thumbnailKey)
    val thumbnailUrl = remember(video.id, video.thumbnailKey, video.thumbnailUrl) {
        resolvePlaceholderThumbnailUrl(video)
    }
    val heartScale by animateFloatAsState(
        targetValue = if (isLiked && !reducedMotion) 1.2f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "like_heart_scale"
    )
    val heartColor by animateColorAsState(
        targetValue = if (isLiked) mastiColors.magentaSpark else Color.White,
        label = "like_heart_color"
    )
    val displayedLikes = video.likesCount + if (isLiked) 1L else 0L

    GlassCard(
        glowingBorder = isOwner || isLiked,
        onClick = onSelect,
        contentPadding = 0.dp,
        modifier = Modifier.fillMaxWidth().testTag("video_feed_card_${video.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 5f)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(thumbnailUrl)
                    .crossfade(!reducedMotion)
                    .build(),
                placeholder = painterResource(id = fallbackRes),
                error = painterResource(id = fallbackRes),
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.30f), Color.Transparent, Color.Black.copy(alpha = 0.85f))
                    )
                )
            )

            // Top row: Category Pill + Mute & Quality Pills
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().align(Alignment.TopStart).padding(12.dp)
            ) {
                Surface(
                    color = mastiColors.electricPurple.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, mastiColors.neonPurple),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = video.category.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onCycleQuality)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                            Icon(Icons.Filled.HighQuality, contentDescription = "Video quality", tint = mastiColors.cyanPulse, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(activeQuality.uppercase(), style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                    }
                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = CircleShape,
                        modifier = Modifier.size(32.dp).clip(CircleShape).clickable(onClick = onToggleMute)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = if (isMuted) "Unmute auto-play" else "Mute auto-play",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Center Play Pill
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(mastiColors.electricPurple.copy(alpha = 0.85f))
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = "Play ${video.title}", tint = Color.White, modifier = Modifier.size(32.dp))
            }

            // Right-side vertical interaction column (Like, Comment, Save, Share)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 14.dp)
            ) {
                CircleActionPill(
                    icon = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDesc = if (isLiked) "Unlike video" else "Like video",
                    tint = heartColor,
                    label = "$displayedLikes",
                    highlighted = isLiked,
                    iconModifier = Modifier.scale(heartScale),
                    tag = "video_like_button_${video.id}",
                    onClick = onLike
                )
                CircleActionPill(
                    icon = Icons.Filled.ChatBubbleOutline,
                    contentDesc = "Comments",
                    tint = Color.White,
                    label = "${video.commentsCount}",
                    tag = "video_comment_button_${video.id}",
                    onClick = onOpenComments
                )
                CircleActionPill(
                    icon = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    contentDesc = if (isSaved) "Remove from saved" else "Save video",
                    tint = if (isSaved) mastiColors.warnAmber else Color.White,
                    label = if (isSaved) "Saved" else "Save",
                    highlighted = isSaved,
                    tag = "video_save_button_${video.id}",
                    onClick = onToggleSave
                )
                CircleActionPill(
                    icon = Icons.Filled.Share,
                    contentDesc = "Share video",
                    tint = Color.White,
                    label = "Share",
                    tag = "video_share_button_${video.id}",
                    onClick = onShare
                )
            }

            // Bottom-left creator & title overlay
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 14.dp, end = 76.dp, bottom = 16.dp)
            ) {
                Text(
                    text = "@${video.creatorUsername}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = mastiColors.neonPurple,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = onOpenCreator)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (video.caption.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = video.caption,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Bottom Safety & Action Strip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = mastiColors.electricPurple.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(10.dp)).clickable(onClick = onOpenComments)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null, tint = mastiColors.neonPurple, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Comments (${video.commentsCount})", style = MaterialTheme.typography.labelMedium)
                    }
                }
                Surface(
                    color = mastiColors.glassSurface,
                    border = BorderStroke(1.dp, mastiColors.subtleBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(10.dp)).clickable(onClick = onToggleSave)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Icon(
                            if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = null,
                            tint = if (isSaved) mastiColors.warnAmber else mastiColors.cyanPulse,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isSaved) "Saved" else "Save", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isOwner) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete your video", tint = mastiColors.dangerRose)
                    }
                } else {
                    IconButton(onClick = onReport) {
                        Icon(Icons.Filled.Flag, contentDescription = "Report video", tint = mastiColors.warnAmber)
                    }
                    IconButton(onClick = onBlockCreator) {
                        Icon(Icons.Filled.Block, contentDescription = "Block creator", tint = mastiColors.dangerRose)
                    }
                }
            }
        }
    }
}

@Composable
private fun CircleActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    tint: Color,
    label: String,
    highlighted: Boolean = false,
    iconModifier: Modifier = Modifier,
    tag: String,
    onClick: () -> Unit
) {
    val mastiColors = LocalMastiColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            color = Color.Black.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, if (highlighted) tint else mastiColors.subtleBorder),
            shape = CircleShape,
            modifier = Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onClick).testTag(tag)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(imageVector = icon, contentDescription = contentDesc, tint = tint, modifier = iconModifier.size(22.dp))
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
    }
}
