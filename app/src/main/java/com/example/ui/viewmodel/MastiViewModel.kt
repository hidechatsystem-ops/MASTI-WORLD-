package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.MastiExpansionRepository
import com.example.data.firebase.MastiRepository
import com.example.data.model.AppFeatureConfig
import com.example.data.model.AppNotificationItem
import com.example.data.model.BlockedUser
import com.example.data.model.ChatMessage
import com.example.data.model.ChatThread
import com.example.data.model.FollowRelation
import com.example.data.model.FriendActivityItem
import com.example.data.model.FriendRequest
import com.example.data.model.GameRoom
import com.example.data.model.InstagramReel
import com.example.data.model.LeaderboardEntry
import com.example.data.model.MiniGameInfo
import com.example.data.model.PublicProfile
import com.example.data.model.SafetyReport
import com.example.data.model.SavedVideo
import com.example.data.model.StoryItem
import com.example.data.model.UiState
import com.example.data.model.UserSettings
import com.example.data.model.VideoComment
import com.example.data.model.VideoPost
import com.example.data.model.WatchRoom
import com.example.data.safety.ContentModerator
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class MastiViewModel(
    private val repository: MastiRepository,
    private val expansionRepository: MastiExpansionRepository,
    val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String = "",
    initialPhotoUrl: String = ""
) : ViewModel() {

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _selectedChatId = MutableStateFlow<String?>(null)
    val selectedChatId: StateFlow<String?> = _selectedChatId.asStateFlow()

    private val _selectedVideoIdForComments = MutableStateFlow<String?>(null)
    val selectedVideoIdForComments: StateFlow<String?> = _selectedVideoIdForComments.asStateFlow()

    val featuredGames = listOf(
        MiniGameInfo("neon_tap_blitz", "Neon Tap Blitz", "20s cyber reflex combo challenge", "2.4k playing", "REFLEX", "neon_arena"),
        MiniGameInfo("tic_tac_toe", "Tic Tac Toe Arena", "Real-time multiplayer friends rooms", "1.9k playing", "2P ROOMS", "neon_stage"),
        MiniGameInfo("rps_duel", "Rock Paper Scissors", "Instant best-of-3 neon duel", "1.4k playing", "DUEL", "creator_vibe"),
        MiniGameInfo("masti_vibe_quiz", "Quick Vibe Quiz", "Creator, music & pop culture trivia", "1.8k playing", "QUIZ", "creator_vibe"),
        MiniGameInfo("emoji_challenge", "Emoji Challenge", "Decode movie & music emoji combos", "1.1k playing", "PUZZLE", "neon_stage"),
        MiniGameInfo("word_challenge", "Word Scramble Blitz", "Unscramble neon social words fast", "980 playing", "WORDS", "neon_arena")
    )

    val friendsActivity = listOf(
        FriendActivityItem("creator_zoya", "Zoya Beats", "zoya_beats", "Watching Synthwave Drop", "creator_vibe", true),
        FriendActivityItem("creator_kabir", "Kabir GG", "kabir_gg", "Playing Neon Tap Blitz", "neon_arena", true),
        FriendActivityItem("creator_meera", "Meera Sparks", "meera_sparks", "Posted a comedy clip", "neon_stage", false)
    )

    val notifications = listOf(
        AppNotificationItem("n1", "Zoya Beats liked your vibe", "Your latest drop hit trending highlights", "2m ago"),
        AppNotificationItem("n2", "Neon Tap Blitz Challenge", "Kabir GG set a 240 pt score to beat", "18m ago"),
        AppNotificationItem("n3", "Safety Shield Active", "Unknown DM protection is enabled for your account", "1h ago")
    )

    init {
        viewModelScope.launch {
            repository.ensureUserInitialized(
                userId = currentUserId,
                initialDisplayName = initialDisplayName,
                email = initialEmail,
                photoUrl = initialPhotoUrl
            ).onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Unable to initialize cloud profile."
            }
        }
    }

    private fun <T> unwrapFirestoreError(tag: String, flow: Flow<T>): StateFlow<UiState<T>> {
        return flow
            .map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(tag, "Stream error", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to sync data"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    }

    val profileState: StateFlow<UiState<PublicProfile?>> =
        unwrapFirestoreError("ProfileVM", repository.observeMyProfile(currentUserId))

    val settingsState: StateFlow<UiState<UserSettings?>> =
        unwrapFirestoreError("SettingsVM", repository.observeUserSettings(currentUserId))

    val publicProfilesState: StateFlow<UiState<List<PublicProfile>>> =
        unwrapFirestoreError("PublicProfilesVM", repository.observePublicProfiles(currentUserId))

    val blockedUsersState: StateFlow<UiState<List<BlockedUser>>> =
        unwrapFirestoreError("BlockedVM", repository.observeBlockedUsers(currentUserId))

    val publicVideosState: StateFlow<UiState<List<VideoPost>>> =
        unwrapFirestoreError("VideosVM", repository.observePublicVideos(currentUserId))

    val myVideosState: StateFlow<UiState<List<VideoPost>>> =
        unwrapFirestoreError("MyVideosVM", repository.observeMyVideos(currentUserId))

    val myReportsState: StateFlow<UiState<List<SafetyReport>>> =
        unwrapFirestoreError("ReportsVM", repository.observeMyReports(currentUserId))

    val friendRequestsState: StateFlow<UiState<List<FriendRequest>>> =
        unwrapFirestoreError("FriendsVM", repository.observeFriendRequests(currentUserId))

    val chatsState: StateFlow<UiState<List<ChatThread>>> =
        unwrapFirestoreError("ChatsVM", repository.observeChats(currentUserId))

    val storiesState: StateFlow<UiState<List<StoryItem>>> = unwrapFirestoreError(
        "StoriesVM",
        combine(
            expansionRepository.observeActiveStories(currentUserId),
            expansionRepository.observeCloseFriendStories(currentUserId)
        ) { pub, cf -> (cf + pub).distinctBy { it.id }.sortedByDescending { it.createdAt?.seconds ?: 0L } }
    )

    val followsState: StateFlow<UiState<List<FollowRelation>>> =
        unwrapFirestoreError("FollowsVM", expansionRepository.observeMyFollows(currentUserId))

    val savedVideosState: StateFlow<UiState<List<SavedVideo>>> =
        unwrapFirestoreError("SavedVideosVM", expansionRepository.observeSavedVideos(currentUserId))

    val waitingGameRoomsState: StateFlow<UiState<List<GameRoom>>> =
        unwrapFirestoreError("WaitingGamesVM", expansionRepository.observeWaitingGameRooms(currentUserId))

    val myGameRoomsState: StateFlow<UiState<List<GameRoom>>> =
        unwrapFirestoreError("MyGamesVM", expansionRepository.observeMyGameRooms(currentUserId))

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        unwrapFirestoreError("LeaderboardVM", expansionRepository.observeLeaderboard(currentUserId))

    val watchRoomsState: StateFlow<UiState<List<WatchRoom>>> =
        unwrapFirestoreError("WatchRoomsVM", expansionRepository.observeActiveWatchRooms(currentUserId))

    val isAdminState: StateFlow<Boolean> = expansionRepository.observeIsAdmin(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val adminReportsState: StateFlow<UiState<List<SafetyReport>>> = isAdminState
        .flatMapLatest { isAdmin ->
            if (!isAdmin) flowOf(UiState.Success(emptyList()))
            else expansionRepository.observeAdminReports(currentUserId, true)
                .map<List<SafetyReport>, UiState<List<SafetyReport>>> { UiState.Success(it) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(UiState.Error(e.localizedMessage ?: "Admin sync error"))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    val appConfigState: StateFlow<UiState<List<AppFeatureConfig>>> =
        unwrapFirestoreError("AppConfigVM", expansionRepository.observeAppFeatureConfig(currentUserId))

    val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> = _selectedChatId
        .flatMapLatest { chatId ->
            if (chatId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else repository.observeMessages(chatId, currentUserId)
                .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    emit(UiState.Error(fe?.message ?: error.message ?: "Failed to load messages"))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    val selectedVideoCommentsState: StateFlow<UiState<List<VideoComment>>> = _selectedVideoIdForComments
        .flatMapLatest { videoId ->
            if (videoId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else expansionRepository.observeVideoComments(videoId, currentUserId)
                .map<List<VideoComment>, UiState<List<VideoComment>>> { UiState.Success(it) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    emit(UiState.Error(fe?.message ?: error.message ?: "Failed to load comments"))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    fun clearBanner() { _statusBanner.value = null }
    fun selectChat(chatId: String?) { _selectedChatId.value = chatId }
    fun selectVideoForComments(videoId: String?) { _selectedVideoIdForComments.value = videoId }

    fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        avatarKey: String,
        privateAccount: Boolean,
        profileTheme: String? = null,
        profileFrame: String? = null,
        birthdayMonthDay: String? = null
    ) {
        val modEnabled = (settingsState.value as? UiState.Success)?.data?.contentModerationEnabled ?: true
        val modCheck = ContentModerator.checkText("$displayName $bio", modEnabled)
        if (!modCheck.allowed) { _statusBanner.value = modCheck.reason; return }
        if (!ContentModerator.isValidUsername(username.trim())) {
            _statusBanner.value = "Username must be 3-24 letters, numbers, or underscores."
            return
        }
        viewModelScope.launch {
            repository.updateProfile(
                currentUserId, displayName, username, bio, avatarKey, privateAccount,
                profileTheme, profileFrame, birthdayMonthDay
            )
                .onSuccess { _statusBanner.value = "Profile updated!" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update profile." }
        }
    }

    fun updateVoiceStatus(statusText: String, durationSec: Long) {
        val modEnabled = (settingsState.value as? UiState.Success)?.data?.contentModerationEnabled ?: true
        val modCheck = ContentModerator.checkText(statusText, modEnabled)
        if (!modCheck.allowed) { _statusBanner.value = modCheck.reason; return }
        viewModelScope.launch {
            repository.updateVoiceStatus(currentUserId, statusText, durationSec)
                .onSuccess { _statusBanner.value = "Voice status updated for 24h!" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update voice status." }
        }
    }

    fun updateSettings(
        privateAccount: Boolean,
        friendRequestPolicy: String,
        restrictUnknownDms: Boolean,
        contentModerationEnabled: Boolean,
        darkThemeEnabled: Boolean,
        showOnlineStatus: Boolean = true
    ) {
        viewModelScope.launch {
            repository.updateSettings(
                currentUserId, privateAccount, friendRequestPolicy,
                restrictUnknownDms, contentModerationEnabled, darkThemeEnabled, showOnlineStatus
            ).onSuccess { _statusBanner.value = "Safety & theme settings saved." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Unable to save settings." }
        }
    }

    fun saveHighScore(newScore: Long) {
        val currentBest = (settingsState.value as? UiState.Success)?.data?.highScore ?: 0L
        viewModelScope.launch {
            if (newScore > currentBest) {
                repository.updateHighScore(currentUserId, newScore)
                    .onSuccess { _statusBanner.value = "New Neon Tap Blitz high score: $newScore!" }
            }
            val p = (profileState.value as? UiState.Success)?.data
            expansionRepository.upsertLeaderboardStats(
                userId = currentUserId,
                username = p?.username ?: "creator",
                displayName = p?.displayName ?: "Masti Creator",
                avatarKey = p?.avatarKey ?: "emblem",
                blitzDelta = newScore
            )
        }
    }

    fun recordGameScore(quizDelta: Long = 0L, tttWinsDelta: Long = 0L, rpsWinsDelta: Long = 0L, emojiDelta: Long = 0L, wordDelta: Long = 0L) {
        val p = (profileState.value as? UiState.Success)?.data
        viewModelScope.launch {
            expansionRepository.upsertLeaderboardStats(
                userId = currentUserId,
                username = p?.username ?: "creator",
                displayName = p?.displayName ?: "Masti Creator",
                avatarKey = p?.avatarKey ?: "emblem",
                quizDelta = quizDelta,
                tttWinsDelta = tttWinsDelta,
                rpsWinsDelta = rpsWinsDelta,
                emojiDelta = emojiDelta,
                wordDelta = wordDelta
            ).onSuccess { _statusBanner.value = "Arcade stats synced to leaderboard!" }
        }
    }

    fun completeDailyChallenge() {
        val settings = (settingsState.value as? UiState.Success)?.data
        val today = todayIso()
        if (settings?.lastChallengeDate == today) {
            _statusBanner.value = "Today's Daily Challenge is already claimed!"
            return
        }
        val nextStreak = (settings?.dailyStreakCount ?: 0L) + 1L
        val p = (profileState.value as? UiState.Success)?.data
        viewModelScope.launch {
            repository.recordDailyChallengeStreak(currentUserId, today, nextStreak)
                .onSuccess {
                    expansionRepository.upsertLeaderboardStats(
                        userId = currentUserId,
                        username = p?.username ?: "creator",
                        displayName = p?.displayName ?: "Masti Creator",
                        avatarKey = p?.avatarKey ?: "emblem",
                        streakDelta = 1L
                    )
                    _statusBanner.value = "Daily Challenge complete! Streak: ${nextStreak}d 🔥"
                }
        }
    }

    fun recordAiUsage() {
        val settings = (settingsState.value as? UiState.Success)?.data
        val today = todayIso()
        val nextCount = if (settings?.aiUsageDate == today) (settings.aiUsageToday + 1L) else 1L
        viewModelScope.launch { repository.incrementAiUsage(currentUserId, today, nextCount) }
    }

    fun createStory(caption: String, mediaKey: String, storyType: String, closeFriendsOnly: Boolean) {
        val p = (profileState.value as? UiState.Success)?.data
        val closeUids = (followsState.value as? UiState.Success)?.data?.filter { it.closeFriend }?.map { it.targetUid }.orEmpty()
        viewModelScope.launch {
            expansionRepository.createStory(
                userId = currentUserId,
                username = p?.username ?: "masti_creator",
                displayName = p?.displayName ?: "Masti Creator",
                avatarKey = p?.avatarKey ?: "emblem",
                caption = caption,
                mediaKey = mediaKey,
                storyType = storyType,
                closeFriendsOnly = closeFriendsOnly,
                closeFriendUids = closeUids
            ).onSuccess { _statusBanner.value = "24-hour Story shared!" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Could not post story." }
        }
    }

    fun reactToStory(storyId: String) {
        viewModelScope.launch { expansionRepository.reactToStory(storyId) }
    }

    fun toggleFollow(targetProfile: PublicProfile) {
        val follows = (followsState.value as? UiState.Success)?.data.orEmpty()
        val currentlyFollowing = follows.any { it.targetUid == targetProfile.userId }
        viewModelScope.launch {
            expansionRepository.toggleFollow(
                userId = currentUserId,
                targetUid = targetProfile.userId,
                targetUsername = targetProfile.username,
                targetDisplayName = targetProfile.displayName,
                currentlyFollowing = currentlyFollowing
            ).onSuccess { nowFollowing ->
                _statusBanner.value = if (nowFollowing) "Following @${targetProfile.username}" else "Unfollowed @${targetProfile.username}"
            }
        }
    }

    fun toggleCloseFriend(targetUid: String, closeFriend: Boolean) {
        viewModelScope.launch {
            expansionRepository.toggleCloseFriend(currentUserId, targetUid, closeFriend)
                .onSuccess { _statusBanner.value = if (closeFriend) "Added to Close Friends" else "Removed from Close Friends" }
        }
    }

    fun uploadVideo(
        title: String,
        caption: String,
        category: String,
        isPrivate: Boolean,
        ownershipConfirmed: Boolean,
        thumbnailKey: String,
        qualityPreset: String = "auto",
        compressedSizeKb: Long = 1280L
    ) {
        if (!ownershipConfirmed) {
            _statusBanner.value = "Please confirm you own or have permission to share this video."
            return
        }
        val modEnabled = (settingsState.value as? UiState.Success)?.data?.contentModerationEnabled ?: true
        val modCheck = ContentModerator.checkText("$title $caption", modEnabled)
        if (!modCheck.allowed) { _statusBanner.value = modCheck.reason; return }
        val profile = (profileState.value as? UiState.Success)?.data
        viewModelScope.launch {
            repository.uploadVideo(
                userId = currentUserId,
                creatorUsername = profile?.username ?: "masti_creator",
                creatorDisplayName = profile?.displayName ?: "Masti Creator",
                title = title,
                caption = caption,
                category = category,
                visibility = if (isPrivate) "private" else "public",
                ownershipConfirmed = true,
                thumbnailKey = thumbnailKey,
                qualityPreset = qualityPreset,
                compressedSizeKb = compressedSizeKb
            ).onSuccess { _statusBanner.value = "Video published to Masti World!" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to publish video." }
        }
    }

    fun likeVideo(videoId: String) {
        viewModelScope.launch { repository.likeVideo(videoId) }
    }

    fun shareVideo(videoId: String) {
        viewModelScope.launch { repository.shareVideo(videoId) }
    }

    fun toggleSaveVideo(video: VideoPost) {
        val saved = (savedVideosState.value as? UiState.Success)?.data.orEmpty()
        val currentlySaved = saved.any { it.videoId == video.id }
        viewModelScope.launch {
            expansionRepository.toggleSaveVideo(
                userId = currentUserId,
                videoId = video.id,
                title = video.title,
                creatorUsername = video.creatorUsername,
                thumbnailKey = video.thumbnailKey,
                category = video.category,
                currentlySaved = currentlySaved
            ).onSuccess { isNowSaved ->
                _statusBanner.value = if (isNowSaved) "Saved to Favorites!" else "Removed from Saved."
            }
        }
    }

    fun addVideoComment(video: VideoPost, text: String, emoji: String = "💜") {
        val modEnabled = (settingsState.value as? UiState.Success)?.data?.contentModerationEnabled ?: true
        val modCheck = ContentModerator.checkText(text, modEnabled)
        if (!modCheck.allowed) { _statusBanner.value = modCheck.reason; return }
        val profile = (profileState.value as? UiState.Success)?.data
        viewModelScope.launch {
            expansionRepository.addVideoComment(
                videoId = video.id,
                videoOwnerId = video.userId,
                videoVisibility = video.visibility,
                userId = currentUserId,
                authorUsername = profile?.username ?: "creator",
                authorDisplayName = profile?.displayName ?: "Masti Creator",
                text = text,
                reactionEmoji = emoji
            ).onFailure { _statusBanner.value = it.localizedMessage ?: "Comment failed." }
        }
    }

    fun deleteVideo(videoId: String) {
        viewModelScope.launch {
            repository.deleteVideo(currentUserId, videoId)
                .onSuccess { _statusBanner.value = "Video deleted." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Delete failed." }
        }
    }

    fun blockUser(blockedUid: String, blockedUsername: String, reason: String) {
        if (blockedUid == currentUserId) { _statusBanner.value = "You cannot block your own account."; return }
        viewModelScope.launch {
            repository.blockUser(currentUserId, blockedUid, blockedUsername, reason)
                .onSuccess { _statusBanner.value = "Blocked @$blockedUsername." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Block failed." }
        }
    }

    fun unblockUser(blockedUid: String) {
        viewModelScope.launch {
            repository.unblockUser(currentUserId, blockedUid)
                .onSuccess { _statusBanner.value = "User unblocked." }
        }
    }

    fun submitReport(targetType: String, targetId: String, reason: String, details: String) {
        viewModelScope.launch {
            repository.submitReport(currentUserId, targetType, targetId, reason, details)
                .onSuccess { _statusBanner.value = "Safety report submitted. Thank you!" }
        }
    }

    fun sendFriendRequest(toUid: String, toUsername: String) {
        val profile = (profileState.value as? UiState.Success)?.data
        viewModelScope.launch {
            repository.sendFriendRequest(
                currentUserId,
                profile?.username ?: "masti_creator",
                profile?.displayName ?: "Masti Creator",
                toUid,
                toUsername
            ).onSuccess { _statusBanner.value = "Friend request sent to @$toUsername." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Could not send request." }
        }
    }

    fun respondToFriendRequest(requestId: String, accept: Boolean) {
        viewModelScope.launch {
            repository.respondToFriendRequest(requestId, accept)
                .onSuccess { _statusBanner.value = if (accept) "Friend request accepted!" else "Friend request declined." }
        }
    }

    fun startOrOpenChat(otherUid: String, otherDisplayName: String, unknownSender: Boolean = false) {
        val myDisplay = (profileState.value as? UiState.Success)?.data?.displayName ?: "Me"
        viewModelScope.launch {
            repository.startChatThread(currentUserId, myDisplay, otherUid, otherDisplayName, unknownSender)
                .onSuccess { _selectedChatId.value = it }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Could not open chat." }
        }
    }

    fun startGroupChat(groupTitle: String, members: List<PublicProfile>) {
        val myDisplay = (profileState.value as? UiState.Success)?.data?.displayName ?: "Me"
        viewModelScope.launch {
            repository.startGroupChat(
                myUid = currentUserId,
                myDisplayName = myDisplay,
                memberUids = members.map { it.userId },
                memberNames = members.map { it.displayName },
                groupTitle = groupTitle
            ).onSuccess { chatId ->
                _selectedChatId.value = chatId
                _statusBanner.value = "Group chat created!"
            }.onFailure { _statusBanner.value = it.localizedMessage ?: "Group creation failed." }
        }
    }

    fun togglePinChat(thread: ChatThread) {
        viewModelScope.launch { repository.togglePinChat(thread.id, thread.pinnedByUids, currentUserId) }
    }

    fun sendMessage(
        chatId: String,
        text: String,
        participantUids: List<String>,
        messageType: String = "text",
        mediaLabel: String = "",
        voiceDurationSec: Long = 0L,
        replyToMessageId: String = "",
        replyToPreview: String = ""
    ) {
        val modEnabled = (settingsState.value as? UiState.Success)?.data?.contentModerationEnabled ?: true
        val modCheck = ContentModerator.checkText(text, modEnabled)
        if (!modCheck.allowed) { _statusBanner.value = modCheck.reason; return }
        val myDisplay = (profileState.value as? UiState.Success)?.data?.displayName ?: "Me"
        viewModelScope.launch {
            repository.sendMessage(
                chatId, currentUserId, myDisplay, text, participantUids,
                messageType, mediaLabel, voiceDurationSec, replyToMessageId, replyToPreview
            ).onFailure { _statusBanner.value = it.localizedMessage ?: "Message failed." }
        }
    }

    fun reactToMessage(chatId: String, messageId: String, emoji: String) {
        viewModelScope.launch { repository.reactToMessage(chatId, messageId, emoji) }
    }

    fun markMessageRead(chatId: String, message: ChatMessage) {
        viewModelScope.launch { repository.markMessageRead(chatId, message, currentUserId) }
    }

    fun createGameRoom(gameType: String = "tic_tac_toe") {
        val myDisplay = (profileState.value as? UiState.Success)?.data?.displayName ?: "Host"
        viewModelScope.launch {
            expansionRepository.createGameRoom(currentUserId, myDisplay, gameType)
                .onSuccess { _statusBanner.value = "Game room created! Friends can join now." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to create room." }
        }
    }

    fun joinGameRoom(roomId: String) {
        val myDisplay = (profileState.value as? UiState.Success)?.data?.displayName ?: "Player"
        viewModelScope.launch {
            expansionRepository.joinGameRoom(roomId, currentUserId, myDisplay)
                .onSuccess { _statusBanner.value = "Joined multiplayer room!" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Could not join room." }
        }
    }

    fun makeTicTacToeMove(room: GameRoom, cellIndex: Int) {
        viewModelScope.launch {
            expansionRepository.makeTicTacToeMove(room, currentUserId, cellIndex)
        }
    }

    fun createWatchRoom(title: String, video: VideoPost) {
        val myDisplay = (profileState.value as? UiState.Success)?.data?.displayName ?: "Host"
        viewModelScope.launch {
            expansionRepository.createWatchRoom(
                userId = currentUserId,
                hostName = myDisplay,
                title = title,
                videoId = video.id,
                videoTitle = video.title,
                videoCategory = video.category,
                thumbnailKey = video.thumbnailKey
            ).onSuccess { _statusBanner.value = "Watch Party started!" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to create Watch Room." }
        }
    }

    fun joinWatchRoom(room: WatchRoom) {
        val myDisplay = (profileState.value as? UiState.Success)?.data?.displayName ?: "Viewer"
        viewModelScope.launch { expansionRepository.joinWatchRoom(room, currentUserId, myDisplay) }
    }

    fun leaveWatchRoom(room: WatchRoom) {
        viewModelScope.launch { expansionRepository.leaveWatchRoom(room, currentUserId) }
    }

    fun syncWatchPlayback(roomId: String, playing: Boolean, positionMs: Long) {
        viewModelScope.launch { expansionRepository.syncWatchPlayback(roomId, playing, positionMs) }
    }

    fun adminUpdateReportStatus(reportId: String, status: String) {
        viewModelScope.launch {
            expansionRepository.adminUpdateReportStatus(reportId, status)
                .onSuccess { _statusBanner.value = "Report marked as $status." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Admin check failed." }
        }
    }

    fun adminToggleFeatureConfig(key: String, label: String, enabled: Boolean) {
        viewModelScope.launch {
            expansionRepository.adminToggleFeatureConfig(key, label, enabled)
                .onSuccess { _statusBanner.value = "$label updated." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Admin permission required." }
        }
    }

    fun deleteAccount(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteAccountData(currentUserId)
                .onSuccess {
                    _statusBanner.value = "Account profile data removed."
                    onDeleted()
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Account deletion failed." }
        }
    }

    private fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}
