package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.MastiExpansionRepository
import com.example.data.firebase.MastiRepository
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.configureAppCheck
import com.example.data.firebase.signOut
import com.example.data.local.MastiPreferences
import com.example.data.local.NetworkConnectivityObserver
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.data.model.VideoPost
import com.example.ui.components.CreatorProfileDialog
import com.example.ui.components.EditProfileDialog
import com.example.ui.components.MastiAmbientBackground
import com.example.ui.components.MastiBottomNavBar
import com.example.ui.components.MastiNavRail
import com.example.ui.components.MastiTab
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.QuickUploadVideoDialog
import com.example.ui.components.ReportTargetDialog
import com.example.ui.components.StoryCreatorDialog
import com.example.ui.components.VideoCommentsDialog
import com.example.ui.components.VideoPreviewDialog
import com.example.ui.components.VoiceStatusDialog
import com.example.ui.components.rememberReducedMotion
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthFlowScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.GamesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MastiAiScreen
import com.example.ui.screens.MembershipScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.VideosScreen
import com.example.ui.screens.WatchTogetherScreen
import com.example.ui.theme.MastiWorldTheme
import com.example.ui.viewmodel.MastiAiViewModel
import com.example.ui.viewmodel.MastiViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // CRITICAL: Initialize App Check synchronously before setContent or Firebase operations.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            MastiAppRoot()
        }
    }
}

private enum class SubOverlay {
    NONE,
    SEARCH,
    SETTINGS,
    AI_STUDIO,
    MEMBERSHIP,
    WATCH_TOGETHER,
    ADMIN_DASHBOARD
}

private data class PendingReport(
    val targetType: String,
    val targetId: String,
    val title: String
)

@Composable
fun MastiAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val preferences = remember(context) { MastiPreferences(context.applicationContext) }
    val connectivityObserver = remember(context) { NetworkConnectivityObserver(context.applicationContext) }
    val isOnline by connectivityObserver.isOnline.collectAsStateWithLifecycle(initialValue = true)

    val onboardingCompleted by preferences.onboardingCompleted.collectAsStateWithLifecycle(initialValue = false)
    val rememberMeEnabled by preferences.rememberMeEnabled.collectAsStateWithLifecycle(initialValue = true)
    val rememberedEmail by preferences.rememberedEmail.collectAsStateWithLifecycle(initialValue = "")

    val firebaseReady = remember(context) {
        runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            FirebaseApp.getApps(context).isNotEmpty()
        }.getOrDefault(false)
    }

    if (!firebaseReady) {
        MastiWorldTheme(darkTheme = true) {
            MastiAmbientBackground(showParticles = false) {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize().padding(24.dp)
                ) {
                    Text(
                        text = "MASTI WORLD",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Firebase configuration is missing or unavailable on this build. Check app/google-services.json and rebuild.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
        return
    }

    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(runCatching { Firebase.auth.currentUser }.getOrNull()) }

    DisposableEffect(Unit) {
        val authInstance = runCatching { Firebase.auth }.getOrNull()
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        authInstance?.addAuthStateListener(listener)
        onDispose { authInstance?.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        runCatching {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = runCatching { Firebase.auth.currentUser }.getOrNull() },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    if (showSplash) {
        MastiWorldTheme(darkTheme = true) {
            SplashScreen(onFinished = { showSplash = false })
        }
        return
    }

    val signedInUser = currentUser
    if (signedInUser == null) {
        MastiWorldTheme(darkTheme = true) {
            if (!onboardingCompleted) {
                OnboardingScreen(
                    onComplete = { scope.launch { preferences.setOnboardingCompleted(true) } }
                )
            } else {
                AuthFlowScreen(
                    initialEmail = if (rememberMeEnabled) rememberedEmail else "",
                    initialRememberMe = rememberMeEnabled,
                    onRememberMeChange = { enabled, email ->
                        scope.launch { preferences.saveRememberMe(enabled, email) }
                    },
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                )
            }
        }
    } else {
        val sessionKey = signedInUser.uid
        val initialDisplay = signedInUser.displayName?.takeIf { it.isNotBlank() } ?: "Masti Creator"
        key(sessionKey) {
            val viewModel: MastiViewModel = viewModel(
                key = sessionKey,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        MastiViewModel(
                            repository = MastiRepository(db),
                            expansionRepository = MastiExpansionRepository(db),
                            currentUserId = sessionKey,
                            initialDisplayName = initialDisplay,
                            initialEmail = signedInUser.email.orEmpty(),
                            initialPhotoUrl = signedInUser.photoUrl?.toString().orEmpty()
                        )
                    }
                }
            )
            val aiViewModel: MastiAiViewModel = viewModel(key = "ai_$sessionKey")
            MastiAuthenticatedShell(
                viewModel = viewModel,
                aiViewModel = aiViewModel,
                isOnline = isOnline,
                fallbackPhotoUrl = signedInUser.photoUrl?.toString().orEmpty(),
                onLogout = {
                    signOut(credentialManager, scope) {
                        currentUser = null
                    }
                }
            )
        }
    }
}

@Composable
private fun MastiAuthenticatedShell(
    viewModel: MastiViewModel,
    aiViewModel: MastiAiViewModel,
    isOnline: Boolean,
    fallbackPhotoUrl: String = "",
    onLogout: () -> Unit
) {
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val publicProfilesState by viewModel.publicProfilesState.collectAsStateWithLifecycle()
    val blockedUsersState by viewModel.blockedUsersState.collectAsStateWithLifecycle()
    val publicVideosState by viewModel.publicVideosState.collectAsStateWithLifecycle()
    val myVideosState by viewModel.myVideosState.collectAsStateWithLifecycle()
    val myReportsState by viewModel.myReportsState.collectAsStateWithLifecycle()
    val friendRequestsState by viewModel.friendRequestsState.collectAsStateWithLifecycle()
    val chatsState by viewModel.chatsState.collectAsStateWithLifecycle()
    val activeChatId by viewModel.selectedChatId.collectAsStateWithLifecycle()
    val activeMessagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
    val storiesState by viewModel.storiesState.collectAsStateWithLifecycle()
    val followsState by viewModel.followsState.collectAsStateWithLifecycle()
    val savedVideosState by viewModel.savedVideosState.collectAsStateWithLifecycle()
    val waitingGameRoomsState by viewModel.waitingGameRoomsState.collectAsStateWithLifecycle()
    val myGameRoomsState by viewModel.myGameRoomsState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val watchRoomsState by viewModel.watchRoomsState.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdminState.collectAsStateWithLifecycle()
    val adminReportsState by viewModel.adminReportsState.collectAsStateWithLifecycle()
    val appConfigState by viewModel.appConfigState.collectAsStateWithLifecycle()
    val selectedCommentsState by viewModel.selectedVideoCommentsState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val darkTheme = (settingsState as? UiState.Success)?.data?.darkThemeEnabled ?: true
    val blockedUsers = (blockedUsersState as? UiState.Success)?.data.orEmpty()
    val reports = (myReportsState as? UiState.Success)?.data.orEmpty()
    val follows = (followsState as? UiState.Success)?.data.orEmpty()
    val publicProfiles = (publicProfilesState as? UiState.Success)?.data.orEmpty()
    val profile = (profileState as? UiState.Success)?.data
    val profilePhotoUrl = (settingsState as? UiState.Success)?.data?.photoURL?.takeIf { it.isNotBlank() } ?: fallbackPhotoUrl
    val reducedMotion = rememberReducedMotion()

    var currentTab by remember { mutableStateOf(MastiTab.HOME) }
    var subOverlay by remember { mutableStateOf(SubOverlay.NONE) }
    var showQuickUpload by remember { mutableStateOf(false) }
    var showEditProfile by remember { mutableStateOf(false) }
    var showStoryCreator by remember { mutableStateOf(false) }
    var showVoiceStatus by remember { mutableStateOf(false) }
    var previewVideo by remember { mutableStateOf<VideoPost?>(null) }
    var commentsVideo by remember { mutableStateOf<VideoPost?>(null) }
    var creatorModalProfile by remember { mutableStateOf<PublicProfile?>(null) }
    var pendingReport by remember { mutableStateOf<PendingReport?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    BackHandler(enabled = subOverlay != SubOverlay.NONE) {
        subOverlay = SubOverlay.NONE
    }
    BackHandler(enabled = subOverlay == SubOverlay.NONE && currentTab != MastiTab.HOME) {
        currentTab = MastiTab.HOME
    }

    MastiWorldTheme(darkTheme = darkTheme) {
        MastiAmbientBackground {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!useNavRail && subOverlay == SubOverlay.NONE) {
                            MastiBottomNavBar(
                                currentTab = currentTab,
                                onSelectTab = {
                                    currentTab = it
                                    if (it != MastiTab.CHAT) viewModel.selectChat(null)
                                }
                            )
                        }
                    }
                ) { innerPadding ->
                    Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        if (useNavRail && subOverlay == SubOverlay.NONE) {
                            MastiNavRail(
                                currentTab = currentTab,
                                onSelectTab = {
                                    currentTab = it
                                    if (it != MastiTab.CHAT) viewModel.selectChat(null)
                                }
                            )
                        }

                        Column(modifier = Modifier.fillMaxSize()) {
                            OfflineStatusBanner(isOnline = isOnline)
                            Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.weight(1f).fillMaxSize()) {
                                Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
                                    when (subOverlay) {
                                        SubOverlay.SEARCH -> SearchScreen(
                                            currentUserId = viewModel.currentUserId,
                                            publicProfilesState = publicProfilesState,
                                            publicVideosState = publicVideosState,
                                            followsState = followsState,
                                            games = viewModel.featuredGames,
                                            blockedUsers = blockedUsers,
                                            onBack = { subOverlay = SubOverlay.NONE },
                                            onSelectVideo = { previewVideo = it },
                                            onOpenGames = {
                                                subOverlay = SubOverlay.NONE
                                                currentTab = MastiTab.GAMES
                                            },
                                            onToggleFollow = { viewModel.toggleFollow(it) },
                                            onSendFriendRequest = { uid, uname -> viewModel.sendFriendRequest(uid, uname) },
                                            onOpenChat = { uid, name ->
                                                viewModel.startOrOpenChat(uid, name, unknownSender = false)
                                                subOverlay = SubOverlay.NONE
                                                currentTab = MastiTab.CHAT
                                            },
                                            onBlockUser = { uid, uname -> viewModel.blockUser(uid, uname, "Blocked from Search") },
                                            onReportUser = { uid, name -> pendingReport = PendingReport("user", uid, name) }
                                        )
                                        SubOverlay.SETTINGS -> SettingsScreen(
                                            settingsState = settingsState,
                                            blockedUsers = blockedUsers,
                                            reports = reports,
                                            onBack = { subOverlay = SubOverlay.NONE },
                                            onSaveSettings = { priv, policy, restrictDm, mod, dark, online ->
                                                viewModel.updateSettings(priv, policy, restrictDm, mod, dark, online)
                                            },
                                            onUnblockUser = { viewModel.unblockUser(it) },
                                            onDeleteAccount = { viewModel.deleteAccount(onLogout) },
                                            onLogout = onLogout
                                        )
                                        SubOverlay.AI_STUDIO -> MastiAiScreen(
                                            aiViewModel = aiViewModel,
                                            settingsState = settingsState,
                                            onRecordAiUsage = { viewModel.recordAiUsage() },
                                            onBack = { subOverlay = SubOverlay.NONE }
                                        )
                                        SubOverlay.MEMBERSHIP -> MembershipScreen(
                                            profileState = profileState,
                                            settingsState = settingsState,
                                            profilePhotoUrl = profilePhotoUrl,
                                            onBack = { subOverlay = SubOverlay.NONE }
                                        )
                                        SubOverlay.WATCH_TOGETHER -> WatchTogetherScreen(
                                            currentUserId = viewModel.currentUserId,
                                            watchRoomsState = watchRoomsState,
                                            publicVideosState = publicVideosState,
                                            onCreateRoom = { title, video -> viewModel.createWatchRoom(title, video) },
                                            onJoinRoom = { viewModel.joinWatchRoom(it) },
                                            onLeaveRoom = { viewModel.leaveWatchRoom(it) },
                                            onSyncPlayback = { id, playing, pos -> viewModel.syncWatchPlayback(id, playing, pos) },
                                            onBack = { subOverlay = SubOverlay.NONE }
                                        )
                                        SubOverlay.ADMIN_DASHBOARD -> AdminDashboardScreen(
                                            isAdmin = isAdmin,
                                            publicProfilesState = publicProfilesState,
                                            publicVideosState = publicVideosState,
                                            adminReportsState = adminReportsState,
                                            appConfigState = appConfigState,
                                            onUpdateReportStatus = { id, st -> viewModel.adminUpdateReportStatus(id, st) },
                                            onToggleFeatureConfig = { k, lbl, en -> viewModel.adminToggleFeatureConfig(k, lbl, en) },
                                            onBack = { subOverlay = SubOverlay.NONE }
                                        )
                                        SubOverlay.NONE -> {
                                            Crossfade(targetState = currentTab, label = "tab_crossfade") { tab ->
                                                when (tab) {
                                                    MastiTab.HOME -> HomeScreen(
                                                        profileState = profileState,
                                                        profilePhotoUrl = profilePhotoUrl,
                                                        videosState = publicVideosState,
                                                        storiesState = storiesState,
                                                        publicProfilesState = publicProfilesState,
                                                        blockedUsers = blockedUsers,
                                                        friendsActivity = viewModel.friendsActivity,
                                                        popularGames = viewModel.featuredGames,
                                                        notifications = viewModel.notifications,
                                                        isAdmin = isAdmin,
                                                        onOpenSearch = { subOverlay = SubOverlay.SEARCH },
                                                        onOpenQuickUpload = { showQuickUpload = true },
                                                        onOpenGamesTab = { currentTab = MastiTab.GAMES },
                                                        onOpenVideosTab = { currentTab = MastiTab.VIDEOS },
                                                        onSelectVideo = { previewVideo = it },
                                                        onLikeVideo = { viewModel.likeVideo(it.id) },
                                                        onReportVideo = { pendingReport = PendingReport("video", it.id, it.title) },
                                                        onOpenStoryCreator = { showStoryCreator = true },
                                                        onReactStory = { viewModel.reactToStory(it) },
                                                        onOpenVoiceStatus = { showVoiceStatus = true },
                                                        onOpenAiStudio = { subOverlay = SubOverlay.AI_STUDIO },
                                                        onOpenWatchTogether = { subOverlay = SubOverlay.WATCH_TOGETHER },
                                                        onOpenMembership = { subOverlay = SubOverlay.MEMBERSHIP },
                                                        onOpenAdminDashboard = { subOverlay = SubOverlay.ADMIN_DASHBOARD }
                                                    )
                                                    MastiTab.VIDEOS -> VideosScreen(
                                                        videosState = publicVideosState,
                                                        followsState = followsState,
                                                        savedVideosState = savedVideosState,
                                                        currentUserId = viewModel.currentUserId,
                                                        blockedUsers = blockedUsers,
                                                        reducedMotion = reducedMotion,
                                                        onOpenSearch = { subOverlay = SubOverlay.SEARCH },
                                                        onOpenQuickUpload = { showQuickUpload = true },
                                                        onSelectVideo = { previewVideo = it },
                                                        onLikeVideo = { viewModel.likeVideo(it.id) },
                                                        onShareVideo = { viewModel.shareVideo(it.id) },
                                                        onToggleSaveVideo = { viewModel.toggleSaveVideo(it) },
                                                        onOpenComments = { video ->
                                                            viewModel.selectVideoForComments(video.id)
                                                            commentsVideo = video
                                                        },
                                                        onOpenCreator = { video ->
                                                            creatorModalProfile = publicProfiles.firstOrNull { it.userId == video.userId }
                                                                ?: PublicProfile(
                                                                    userId = video.userId,
                                                                    displayName = video.creatorDisplayName,
                                                                    username = video.creatorUsername,
                                                                    avatarKey = video.thumbnailKey
                                                                )
                                                        },
                                                        onDeleteVideo = { viewModel.deleteVideo(it.id) },
                                                        onReportVideo = { pendingReport = PendingReport("video", it.id, it.title) },
                                                        onBlockCreator = { viewModel.blockUser(it.userId, it.creatorUsername, "Blocked from Videos") }
                                                    )
                                                    MastiTab.GAMES -> GamesScreen(
                                                        currentUserId = viewModel.currentUserId,
                                                        settingsState = settingsState,
                                                        waitingRoomsState = waitingGameRoomsState,
                                                        myRoomsState = myGameRoomsState,
                                                        leaderboardState = leaderboardState,
                                                        onSaveHighScore = { viewModel.saveHighScore(it) },
                                                        onRecordGameScore = { q, t, r, e, w -> viewModel.recordGameScore(q, t, r, e, w) },
                                                        onCompleteDailyChallenge = { viewModel.completeDailyChallenge() },
                                                        onCreateGameRoom = { viewModel.createGameRoom("tic_tac_toe") },
                                                        onJoinGameRoom = { viewModel.joinGameRoom(it) },
                                                        onMakeTicTacToeMove = { room, cell -> viewModel.makeTicTacToeMove(room, cell) }
                                                    )
                                                    MastiTab.CHAT -> ChatScreen(
                                                        currentUserId = viewModel.currentUserId,
                                                        chatsState = chatsState,
                                                        friendRequestsState = friendRequestsState,
                                                        publicProfilesState = publicProfilesState,
                                                        activeChatId = activeChatId,
                                                        activeMessagesState = activeMessagesState,
                                                        settingsState = settingsState,
                                                        blockedUsers = blockedUsers,
                                                        onSelectChat = { viewModel.selectChat(it) },
                                                        onStartGroupChat = { title, members -> viewModel.startGroupChat(title, members) },
                                                        onTogglePinChat = { viewModel.togglePinChat(it) },
                                                        onSendMessage = { cid, text, uids, type, mediaLbl, voiceSec, replyId, replyPrev ->
                                                            viewModel.sendMessage(cid, text, uids, type, mediaLbl, voiceSec, replyId, replyPrev)
                                                        },
                                                        onReactToMessage = { cid, mid, emoji -> viewModel.reactToMessage(cid, mid, emoji) },
                                                        onMarkMessageRead = { cid, msg -> viewModel.markMessageRead(cid, msg) },
                                                        onRespondFriendRequest = { reqId, accept -> viewModel.respondToFriendRequest(reqId, accept) },
                                                        onBlockUser = { uid, uname -> viewModel.blockUser(uid, uname, "Blocked from Chat") },
                                                        onReportUser = { uid, label -> pendingReport = PendingReport("user", uid, label) }
                                                    )
                                                    MastiTab.PROFILE -> ProfileScreen(
                                                        profileState = profileState,
                                                        profilePhotoUrl = profilePhotoUrl,
                                                        myVideosState = myVideosState,
                                                        savedVideosState = savedVideosState,
                                                        followsState = followsState,
                                                        isAdmin = isAdmin,
                                                        onEditProfile = { showEditProfile = true },
                                                        onOpenVoiceStatus = { showVoiceStatus = true },
                                                        onOpenSettings = { subOverlay = SubOverlay.SETTINGS },
                                                        onOpenQuickUpload = { showQuickUpload = true },
                                                        onOpenMembership = { subOverlay = SubOverlay.MEMBERSHIP },
                                                        onOpenAdminDashboard = { subOverlay = SubOverlay.ADMIN_DASHBOARD },
                                                        onSelectVideo = { previewVideo = it },
                                                        onDeleteVideo = { viewModel.deleteVideo(it.id) },
                                                        onToggleCloseFriend = { uid, cf -> viewModel.toggleCloseFriend(uid, cf) }
                                                    )
                                                    MastiTab.AI -> MastiAiScreen(
                                                        aiViewModel = aiViewModel,
                                                        settingsState = settingsState,
                                                        onRecordAiUsage = { viewModel.recordAiUsage() },
                                                        onBack = { currentTab = MastiTab.HOME }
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
            }
        }
    }

    if (showQuickUpload) {
        QuickUploadVideoDialog(
            onDismiss = { showQuickUpload = false },
            onSubmit = { title, caption, category, isPrivate, ownershipConfirmed, thumbKey, qualityPreset, compressedKb ->
                viewModel.uploadVideo(title, caption, category, isPrivate, ownershipConfirmed, thumbKey, qualityPreset, compressedKb)
            }
        )
    }

    if (showEditProfile) {
        EditProfileDialog(
            profile = profile,
            onDismiss = { showEditProfile = false },
            onSave = { displayName, username, bio, avatarKey, privateAccount, theme, frame, bday ->
                viewModel.updateProfile(displayName, username, bio, avatarKey, privateAccount, theme, frame, bday)
            }
        )
    }

    if (showStoryCreator) {
        StoryCreatorDialog(
            onDismiss = { showStoryCreator = false },
            onPostStory = { caption, mediaKey, storyType, cfOnly ->
                viewModel.createStory(caption, mediaKey, storyType, cfOnly)
            }
        )
    }

    if (showVoiceStatus) {
        VoiceStatusDialog(
            currentStatus = profile?.voiceStatusText.orEmpty(),
            onDismiss = { showVoiceStatus = false },
            onSaveVoiceStatus = { statusText, sec -> viewModel.updateVoiceStatus(statusText, sec) }
        )
    }

    commentsVideo?.let { vid ->
        VideoCommentsDialog(
            video = vid,
            commentsState = selectedCommentsState,
            onDismiss = {
                commentsVideo = null
                viewModel.selectVideoForComments(null)
            },
            onAddComment = { text, emoji -> viewModel.addVideoComment(vid, text, emoji) }
        )
    }

    creatorModalProfile?.let { creator ->
        val rel = follows.firstOrNull { it.targetUid == creator.userId }
        CreatorProfileDialog(
            creator = creator,
            followRelation = rel,
            onDismiss = { creatorModalProfile = null },
            onToggleFollow = { viewModel.toggleFollow(creator) },
            onToggleCloseFriend = { cf -> viewModel.toggleCloseFriend(creator.userId, cf) },
            onSendFriendRequest = { viewModel.sendFriendRequest(creator.userId, creator.username) },
            onOpenChat = {
                creatorModalProfile = null
                viewModel.startOrOpenChat(creator.userId, creator.displayName, unknownSender = false)
                subOverlay = SubOverlay.NONE
                currentTab = MastiTab.CHAT
            }
        )
    }

    previewVideo?.let { video ->
        VideoPreviewDialog(
            video = video,
            isOwner = video.userId == viewModel.currentUserId,
            onDismiss = { previewVideo = null },
            onLike = { viewModel.likeVideo(video.id) },
            onReport = {
                previewVideo = null
                pendingReport = PendingReport("video", video.id, video.title)
            },
            onBlockCreator = {
                previewVideo = null
                viewModel.blockUser(video.userId, video.creatorUsername, "Blocked from video preview")
            }
        )
    }

    pendingReport?.let { target ->
        ReportTargetDialog(
            targetTitle = target.title,
            onDismiss = { pendingReport = null },
            onSubmitReport = { reason, details ->
                viewModel.submitReport(target.targetType, target.targetId, reason, details)
            }
        )
    }
}
