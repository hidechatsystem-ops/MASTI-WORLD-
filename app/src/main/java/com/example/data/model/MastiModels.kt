package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val bio: String = "",
    val avatarKey: String = "emblem",
    val visibility: String = "public",
    val postsCount: Long = 0L,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val privateAccount: Boolean = false,
    val profileTheme: String = "obsidian_neon",
    val profileFrame: String = "none",
    val voiceStatusText: String = "",
    val voiceStatusDurationSec: Long = 0L,
    val voiceStatusExpiresAtMs: Long = 0L,
    val birthdayMonthDay: String = "",
    val onlineVisible: Boolean = true,
    val lastActiveMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoURL: String = "",
    val privateAccount: Boolean = false,
    val friendRequestPolicy: String = "everyone",
    val restrictUnknownDms: Boolean = true,
    val contentModerationEnabled: Boolean = true,
    val darkThemeEnabled: Boolean = true,
    val highScore: Long = 0L,
    val showOnlineStatus: Boolean = true,
    val birthdayMonthDay: String = "",
    val profileTheme: String = "obsidian_neon",
    val profileFrame: String = "none",
    val aiUsageToday: Long = 0L,
    val aiUsageDate: String = "",
    val dailyStreakCount: Long = 1L,
    val lastChallengeDate: String = "",
    val role: String = "member",
    val membershipTier: String = "free",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlockedUser(
    @DocumentId val id: String = "",
    val blockedUid: String = "",
    val blockedUsername: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedVideo(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val title: String = "",
    val creatorUsername: String = "",
    val thumbnailKey: String = "neon_stage",
    val category: String = "vibes",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val creatorUsername: String = "",
    val creatorDisplayName: String = "",
    val avatarKey: String = "emblem",
    val caption: String = "",
    val mediaKey: String = "creator_vibe",
    val storyType: String = "vibe",
    val closeFriendsOnly: Boolean = false,
    val audienceUids: List<String> = emptyList(),
    val visibility: String = "public",
    val reactionsCount: Long = 0L,
    val expiresAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowRelation(
    @DocumentId val id: String = "",
    val followerUid: String = "",
    val targetUid: String = "",
    val targetUsername: String = "",
    val targetDisplayName: String = "",
    val closeFriend: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val creatorUsername: String = "",
    val creatorDisplayName: String = "",
    val title: String = "",
    val caption: String = "",
    val category: String = "vibes",
    val visibility: String = "public",
    val ownershipConfirmed: Boolean = true,
    val likesCount: Long = 0L,
    val viewsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val thumbnailKey: String = "neon_stage",
    val thumbnailUrl: String = "",
    val qualityPreset: String = "auto",
    val durationSec: Long = 15L,
    val compressedSizeKb: Long = 1280L,
    val flaggedForReview: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoComment(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val videoOwnerId: String = "",
    val videoVisibility: String = "public",
    val userId: String = "",
    val authorUsername: String = "",
    val authorDisplayName: String = "",
    val text: String = "",
    val reactionEmoji: String = "💜",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SafetyReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "video",
    val targetId: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "submitted",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendRequest(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val fromUsername: String = "",
    val fromDisplayName: String = "",
    val toUid: String = "",
    val toUsername: String = "",
    val status: String = "pending",
    val participantUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val participantNames: List<String> = emptyList(),
    val lastMessage: String = "",
    val unknownSender: Boolean = false,
    val groupTitle: String = "",
    val groupChat: Boolean = false,
    val pinnedByUids: List<String> = emptyList(),
    val typingUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val participantUids: List<String> = emptyList(),
    val messageType: String = "text",
    val mediaLabel: String = "",
    val voiceDurationSec: Long = 0L,
    val replyToMessageId: String = "",
    val replyToPreview: String = "",
    val reactionEmoji: String = "",
    val readByUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val gameType: String = "tic_tac_toe",
    val hostUid: String = "",
    val hostName: String = "",
    val guestUid: String = "",
    val guestName: String = "",
    val participantUids: List<String> = emptyList(),
    val board: List<String> = List(9) { "" },
    val turnUid: String = "",
    val status: String = "waiting",
    val winnerUid: String = "",
    val hostMove: String = "",
    val guestMove: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val avatarKey: String = "emblem",
    val blitzScore: Long = 0L,
    val quizScore: Long = 0L,
    val ticTacToeWins: Long = 0L,
    val rpsWins: Long = 0L,
    val emojiScore: Long = 0L,
    val wordScore: Long = 0L,
    val dailyStreak: Long = 0L,
    val totalPoints: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WatchRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val title: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val videoId: String = "",
    val videoTitle: String = "",
    val videoCategory: String = "vibes",
    val thumbnailKey: String = "neon_stage",
    val playing: Boolean = true,
    val positionMs: Long = 0L,
    val status: String = "active",
    val participantUids: List<String> = emptyList(),
    val participantNames: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppFeatureConfig(
    @DocumentId val id: String = "",
    val key: String = "",
    val enabled: Boolean = true,
    val label: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class MiniGameInfo(
    val id: String,
    val title: String,
    val subtitle: String,
    val playersOnline: String,
    val badge: String,
    val thumbnailKey: String
)

data class FriendActivityItem(
    val userId: String,
    val displayName: String,
    val username: String,
    val activityText: String,
    val avatarKey: String,
    val online: Boolean
)

data class AppNotificationItem(
    val id: String,
    val title: String,
    val body: String,
    val timeAgo: String
)

@Keep
@IgnoreExtraProperties
data class InstagramReel(
    @DocumentId val id: String = "",
    val url: String = "",
    val status: String = "published",
    val category: String = "Entertainment",
    val title: String = "",
    val caption: String = "",
    val addedBy: String = "",
    val likesCount: Long = 0L,
    val viewsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

