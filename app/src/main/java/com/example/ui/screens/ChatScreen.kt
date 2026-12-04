package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.BlockedUser
import com.example.data.model.ChatMessage
import com.example.data.model.ChatThread
import com.example.data.model.FriendRequest
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.data.model.UserSettings
import com.example.ui.components.ForwardMessageDialog
import com.example.ui.components.GlassCard
import com.example.ui.components.GroupChatDialog
import com.example.ui.theme.LocalMastiColors
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun ChatScreen(
    currentUserId: String,
    chatsState: UiState<List<ChatThread>>,
    friendRequestsState: UiState<List<FriendRequest>>,
    publicProfilesState: UiState<List<PublicProfile>>,
    activeChatId: String?,
    activeMessagesState: UiState<List<ChatMessage>>,
    settingsState: UiState<UserSettings?>,
    blockedUsers: List<BlockedUser>,
    onSelectChat: (String?) -> Unit,
    onStartGroupChat: (title: String, members: List<PublicProfile>) -> Unit,
    onTogglePinChat: (ChatThread) -> Unit,
    onSendMessage: (
        chatId: String,
        text: String,
        participantUids: List<String>,
        messageType: String,
        mediaLabel: String,
        voiceDurationSec: Long,
        replyToMessageId: String,
        replyToPreview: String
    ) -> Unit,
    onReactToMessage: (chatId: String, messageId: String, emoji: String) -> Unit,
    onMarkMessageRead: (chatId: String, message: ChatMessage) -> Unit,
    onRespondFriendRequest: (requestId: String, accept: Boolean) -> Unit,
    onBlockUser: (uid: String, username: String) -> Unit,
    onReportUser: (uid: String, label: String) -> Unit
) {
    val mastiColors = LocalMastiColors.current
    val context = LocalContext.current
    val settings = (settingsState as? UiState.Success)?.data
    val restrictUnknown = settings?.restrictUnknownDms ?: true
    val showOnlineStatus = settings?.showOnlineStatus ?: true
    val blockedIds = remember(blockedUsers) { blockedUsers.map { it.blockedUid }.toSet() }
    var showFilteredUnknown by remember { mutableStateOf(false) }
    var showGroupDialog by remember { mutableStateOf(false) }
    var threadSearch by remember { mutableStateOf("") }

    val allChats = (chatsState as? UiState.Success)?.data.orEmpty()
    val candidates = (publicProfilesState as? UiState.Success)?.data.orEmpty()
        .filter { it.userId != currentUserId && it.userId !in blockedIds }
    val activeThread = allChats.firstOrNull { it.id == activeChatId }

    if (activeThread != null) {
        BackHandler { onSelectChat(null) }
        val otherUid = activeThread.participantUids.firstOrNull { it != currentUserId } ?: ""
        val chatTitle = if (activeThread.groupChat && activeThread.groupTitle.isNotBlank()) {
            activeThread.groupTitle
        } else {
            activeThread.participantNames.lastOrNull() ?: "Friend"
        }
        val otherOnline = candidates.firstOrNull { it.userId == otherUid }?.onlineVisible ?: true
        val isPinned = currentUserId in activeThread.pinnedByUids

        var draft by remember { mutableStateOf("") }
        var msgSearch by remember { mutableStateOf("") }
        var showMsgSearch by remember { mutableStateOf(false) }
        var replyTarget by remember { mutableStateOf<ChatMessage?>(null) }
        var forwardTarget by remember { mutableStateOf<ChatMessage?>(null) }
        var isRecordingVoice by remember { mutableStateOf(false) }
        var recordSec by remember { mutableLongStateOf(0L) }
        var micRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
        var voicePermissionNotice by remember { mutableStateOf<String?>(null) }

        fun stopAndReleaseRecorder() {
            runCatching { micRecorder?.stop() }
            runCatching { micRecorder?.release() }
            micRecorder = null
        }

        DisposableEffect(activeThread.id) {
            onDispose { stopAndReleaseRecorder() }
        }

        LaunchedEffect(isRecordingVoice) {
            if (isRecordingVoice) {
                recordSec = 0L
                while (isRecordingVoice) {
                    delay(1000L)
                    recordSec += 1L
                }
            }
        }

        val micPermissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                voicePermissionNotice = null
                val outFile = File(context.cacheDir, "masti_voice_${System.currentTimeMillis()}.m4a")
                val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    MediaRecorder(context)
                } else {
                    @Suppress("DEPRECATION")
                    MediaRecorder()
                }
                val started = runCatching {
                    recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
                    recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    recorder.setOutputFile(outFile.absolutePath)
                    recorder.prepare()
                    recorder.start()
                }.isSuccess
                if (started) {
                    micRecorder = recorder
                    isRecordingVoice = true
                } else {
                    runCatching { recorder.release() }
                    voicePermissionNotice = "Mic hardware unavailable — sent audio mood note instead."
                    onSendMessage(activeThread.id, "Voice Note (5s)", activeThread.participantUids, "voice", "Audio Note", 5L, "", "")
                }
            } else {
                voicePermissionNotice = "Microphone permission denied. Sending typed messages & photo/video works anytime!"
            }
        }

        val mediaPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                val isVid = context.contentResolver.getType(uri)?.startsWith("video") == true
                onSendMessage(
                    activeThread.id,
                    if (isVid) "Shared a video clip" else "Shared a photo",
                    activeThread.participantUids,
                    if (isVid) "video" else "image",
                    uri.lastPathSegment ?: "media_attachment",
                    0L,
                    replyTarget?.id.orEmpty(),
                    replyTarget?.text.orEmpty()
                )
                replyTarget = null
            }
        }

        val messages = (activeMessagesState as? UiState.Success)?.data.orEmpty()
        LaunchedEffect(messages.size, activeThread.id) {
            messages.filter { it.senderId != currentUserId && currentUserId !in it.readByUids }
                .forEach { onMarkMessageRead(activeThread.id, it) }
        }

        val filteredMessages = messages.filter {
            msgSearch.isBlank() || it.text.contains(msgSearch, ignoreCase = true)
        }

        Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = { onSelectChat(null) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to chats")
                    }
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(chatTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (showOnlineStatus && otherOnline && !activeThread.groupChat) {
                                Spacer(Modifier.width(6.dp))
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(mastiColors.safeGreen))
                            }
                        }
                        if (draft.isNotEmpty()) {
                            Text("Composing message...", style = MaterialTheme.typography.labelSmall, color = mastiColors.neonPurple)
                        } else if (showOnlineStatus && !activeThread.groupChat) {
                            Text(if (otherOnline) "Online now" else "Offline", style = MaterialTheme.typography.labelSmall, color = mastiColors.mutedText)
                        }
                    }
                }
                Row {
                    IconButton(onClick = { showMsgSearch = !showMsgSearch }) {
                        Icon(Icons.Filled.Search, contentDescription = "Search messages")
                    }
                    IconButton(onClick = { onTogglePinChat(activeThread) }) {
                        Icon(
                            if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (isPinned) "Unpin chat" else "Pin chat",
                            tint = if (isPinned) mastiColors.warnAmber else mastiColors.mutedText
                        )
                    }
                    if (!activeThread.groupChat && otherUid.isNotBlank()) {
                        IconButton(onClick = { onReportUser(otherUid, chatTitle) }) {
                            Icon(Icons.Filled.Flag, contentDescription = "Report user", tint = mastiColors.warnAmber)
                        }
                        IconButton(onClick = {
                            onBlockUser(otherUid, chatTitle.lowercase().replace(" ", "_"))
                            onSelectChat(null)
                        }) {
                            Icon(Icons.Filled.Block, contentDescription = "Block user", tint = mastiColors.dangerRose)
                        }
                    }
                }
            }

            if (showMsgSearch) {
                OutlinedTextField(
                    value = msgSearch,
                    onValueChange = { msgSearch = it },
                    placeholder = { Text("Search inside conversation...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                )
            }

            if (voicePermissionNotice != null) {
                Text(
                    text = voicePermissionNotice.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = mastiColors.warnAmber,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            Spacer(Modifier.height(6.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                items(filteredMessages, key = { it.id }) { msg ->
                    val isMine = msg.senderId == currentUserId
                    val isReadByOther = msg.readByUids.any { it != currentUserId }
                    Row(
                        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = if (isMine) mastiColors.electricPurple else mastiColors.secondaryBackground,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, mastiColors.subtleBorder),
                            modifier = Modifier.widthIn(max = 290.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                if (!isMine) {
                                    Text(msg.senderName, style = MaterialTheme.typography.labelSmall, color = mastiColors.neonPurple)
                                }
                                if (msg.replyToPreview.isNotBlank()) {
                                    Surface(color = Color.Black.copy(alpha = 0.25f), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                                        Text("Replying: ${msg.replyToPreview}", style = MaterialTheme.typography.labelSmall, color = mastiColors.cyanPulse, modifier = Modifier.padding(6.dp), maxLines = 1)
                                    }
                                }
                                if (msg.messageType != "text") {
                                    Text(
                                        text = when (msg.messageType) {
                                            "voice" -> "🎙 Voice Note (${msg.voiceDurationSec}s)"
                                            "image" -> "🖼 Photo: ${msg.mediaLabel}"
                                            "video" -> "🎬 Video: ${msg.mediaLabel}"
                                            else -> msg.mediaLabel
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mastiColors.warnAmber
                                    )
                                }
                                Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface)
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("💜", "🔥", "😂").forEach { em ->
                                        Text(
                                            text = em,
                                            modifier = Modifier.clickable { onReactToMessage(activeThread.id, msg.id, em) }
                                        )
                                    }
                                    if (msg.reactionEmoji.isNotBlank()) {
                                        Surface(color = Color.Black.copy(alpha = 0.28f), shape = RoundedCornerShape(8.dp)) {
                                            Text(msg.reactionEmoji, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Icon(
                                        Icons.AutoMirrored.Filled.Reply,
                                        contentDescription = "Reply",
                                        tint = Color.White.copy(alpha = 0.8f),
                                        modifier = Modifier.size(16.dp).clickable { replyTarget = msg }
                                    )
                                    Icon(
                                        Icons.AutoMirrored.Filled.Forward,
                                        contentDescription = "Forward",
                                        tint = Color.White.copy(alpha = 0.8f),
                                        modifier = Modifier.size(16.dp).clickable { forwardTarget = msg }
                                    )
                                    if (isMine) {
                                        Icon(
                                            imageVector = if (isReadByOther) Icons.Filled.DoneAll else Icons.Filled.Done,
                                            contentDescription = if (isReadByOther) "Read" else "Sent",
                                            tint = if (isReadByOther) mastiColors.cyanPulse else Color.White.copy(alpha = 0.7f),
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            replyTarget?.let { rep ->
                Surface(
                    color = mastiColors.electricPurple.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Text("Replying to: ${rep.text}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        IconButton(onClick = { replyTarget = null }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = "Cancel reply", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = { mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = "Share photo or video", tint = mastiColors.cyanPulse)
                }
                IconButton(onClick = {
                    if (isRecordingVoice) {
                        isRecordingVoice = false
                        stopAndReleaseRecorder()
                        val sec = recordSec.coerceAtLeast(1L)
                        onSendMessage(activeThread.id, "Voice Note (${sec}s)", activeThread.participantUids, "voice", "Voice Clip", sec, "", "")
                    } else {
                        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                }) {
                    Icon(
                        imageVector = if (isRecordingVoice) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = if (isRecordingVoice) "Stop recording voice note" else "Record voice note",
                        tint = if (isRecordingVoice) mastiColors.dangerRose else mastiColors.neonPurple
                    )
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 500) draft = it },
                    placeholder = { Text(if (isRecordingVoice) "Recording ${recordSec}s..." else "Send safe message...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("chat_message_input")
                )
                Spacer(Modifier.width(6.dp))
                IconButton(
                    onClick = {
                        if (draft.trim().isNotEmpty()) {
                            onSendMessage(
                                activeThread.id, draft.trim(), activeThread.participantUids,
                                "text", "", 0L, replyTarget?.id.orEmpty(), replyTarget?.text.orEmpty()
                            )
                            draft = ""
                            replyTarget = null
                        }
                    },
                    modifier = Modifier.size(48.dp).background(mastiColors.neonPurple, RoundedCornerShape(14.dp)).testTag("chat_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message", tint = Color.White)
                }
            }
        }

        forwardTarget?.let { msg ->
            ForwardMessageDialog(
                messagePreview = msg.text,
                threads = allChats,
                currentUserId = currentUserId,
                onDismiss = { forwardTarget = null },
                onSelectThread = { targetThread ->
                    onSendMessage(targetThread.id, "Forwarded: ${msg.text}", targetThread.participantUids, msg.messageType, msg.mediaLabel, msg.voiceDurationSec, "", "")
                }
            )
        }
        return
    }

    val pendingRequests = (friendRequestsState as? UiState.Success)?.data
        ?.filter { it.status == "pending" && it.toUid == currentUserId && it.fromUid !in blockedIds }
        .orEmpty()

    val visibleChats = allChats
        .filter { thread ->
            val otherUid = thread.participantUids.firstOrNull { it != currentUserId }
            thread.groupChat || otherUid !in blockedIds
        }
        .filter { thread -> !restrictUnknown || showFilteredUnknown || !thread.unknownSender }
        .filter { thread ->
            threadSearch.isBlank() ||
                thread.groupTitle.contains(threadSearch, ignoreCase = true) ||
                thread.participantNames.any { it.contains(threadSearch, ignoreCase = true) } ||
                thread.lastMessage.contains(threadSearch, ignoreCase = true)
        }
        .sortedByDescending { currentUserId in it.pinnedByUids }

    val hiddenUnknownCount = allChats.count { it.unknownSender && restrictUnknown }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Friends & Chat", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text(text = "1-to-1, groups, voice notes & safety shields", style = MaterialTheme.typography.bodyMedium, color = mastiColors.mutedText)
                }
                OutlinedButton(onClick = { showGroupDialog = true }, modifier = Modifier.testTag("create_group_chat_button")) {
                    Icon(Icons.Filled.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Group")
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = threadSearch,
                onValueChange = { threadSearch = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("Search chats & messages...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = mastiColors.safeGreen)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (restrictUnknown) "Unknown DMs Restricted" else "All DMs Allowed",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (restrictUnknown && hiddenUnknownCount > 0) "$hiddenUnknownCount message(s) from unknown senders filtered."
                            else "Manage DM & Online visibility anytime in Settings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = mastiColors.mutedText
                        )
                    }
                    if (restrictUnknown && hiddenUnknownCount > 0) {
                        TextButton(onClick = { showFilteredUnknown = !showFilteredUnknown }) {
                            Text(if (showFilteredUnknown) "Hide" else "Review")
                        }
                    }
                }
            }
        }

        if (pendingRequests.isNotEmpty()) {
            item { Text("Friend Requests", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            items(pendingRequests, key = { it.id }) { req ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(req.fromDisplayName, style = MaterialTheme.typography.titleMedium)
                            Text("@${req.fromUsername}", style = MaterialTheme.typography.labelMedium, color = mastiColors.neonPurple)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onRespondFriendRequest(req.id, false) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Decline")
                            }
                            OutlinedButton(onClick = { onRespondFriendRequest(req.id, true) }) {
                                Icon(Icons.Filled.Check, contentDescription = "Accept", tint = mastiColors.safeGreen)
                            }
                        }
                    }
                }
            }
        }

        item { Text("Messages", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }

        if (visibleChats.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No active conversations yet", style = MaterialTheme.typography.titleMedium)
                    Text("Find friends in Search or create a Group Squad above.", style = MaterialTheme.typography.bodyMedium, color = mastiColors.mutedText)
                }
            }
        } else {
            items(visibleChats, key = { it.id }) { thread ->
                val isPinned = currentUserId in thread.pinnedByUids
                val title = if (thread.groupChat && thread.groupTitle.isNotBlank()) thread.groupTitle else thread.participantNames.lastOrNull() ?: "Masti Friend"
                GlassCard(
                    glowingBorder = isPinned,
                    onClick = { onSelectChat(thread.id) },
                    modifier = Modifier.fillMaxWidth().testTag("chat_thread_${thread.id}")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isPinned) {
                                    Icon(Icons.Filled.PushPin, contentDescription = "Pinned", tint = mastiColors.warnAmber, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                if (thread.unknownSender) {
                                    Spacer(Modifier.width(8.dp))
                                    Surface(color = mastiColors.warnAmber.copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)) {
                                        Text("Unknown", style = MaterialTheme.typography.labelSmall, color = mastiColors.warnAmber, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(thread.lastMessage, style = MaterialTheme.typography.bodyMedium, color = mastiColors.mutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }

    if (showGroupDialog) {
        GroupChatDialog(
            candidates = candidates,
            onDismiss = { showGroupDialog = false },
            onCreateGroup = onStartGroupChat
        )
    }
}
