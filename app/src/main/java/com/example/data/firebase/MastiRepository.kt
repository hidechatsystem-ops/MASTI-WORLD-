package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.BlockedUser
import com.example.data.model.ChatMessage
import com.example.data.model.ChatThread
import com.example.data.model.FriendRequest
import com.example.data.model.PublicProfile
import com.example.data.model.SafetyReport
import com.example.data.model.UserSettings
import com.example.data.model.VideoPost
import com.example.data.safety.ContentModerator
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MastiRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.handleStreamErrors(
        operationType: OperationType,
        path: String,
        expectedUid: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    suspend fun ensureUserInitialized(
        userId: String,
        initialDisplayName: String,
        email: String = "",
        photoUrl: String = ""
    ): Result<Unit> {
        val profilePath = "public_profiles/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Session user mismatch." }
            val safeName = initialDisplayName.trim().ifBlank { "Masti Creator" }.take(50)
            val safeEmail = (email.ifBlank { auth.currentUser?.email.orEmpty() }).trim().take(120)
            val safePhoto = (photoUrl.ifBlank { auth.currentUser?.photoUrl?.toString().orEmpty() }).trim().take(500)
            val defaultUsername = ContentModerator.sanitizeUsername("${safeName}_${uid.take(4)}")

            val profileRef = db.collection("public_profiles").document(uid)
            val profileSnap = profileRef.get().await()
            if (!profileSnap.exists()) {
                val profilePayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "username" to defaultUsername,
                    "bio" to "Creating vibes & gaming in Masti World.",
                    "avatarKey" to "emblem",
                    "visibility" to "public",
                    "postsCount" to 0L,
                    "followersCount" to 14L,
                    "followingCount" to 9L,
                    "privateAccount" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                profileRef.set(profilePayload).await()
            }

            val settingsRef = db.collection("users").document(uid)
            val settingsSnap = settingsRef.get().await()
            if (!settingsSnap.exists()) {
                val settingsPayload = mapOf(
                    "userId" to uid,
                    "uid" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "photoURL" to safePhoto,
                    "privateAccount" to false,
                    "friendRequestPolicy" to "everyone",
                    "restrictUnknownDms" to true,
                    "contentModerationEnabled" to true,
                    "darkThemeEnabled" to true,
                    "highScore" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                settingsRef.set(settingsPayload).await()
            } else {
                settingsRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "photoURL" to safePhoto,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, profilePath)
            Result.failure(e)
        }
    }

    fun observeMyProfile(userId: String): Flow<PublicProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "public_profiles/$uid"
        emitAll(
            db.collection("public_profiles").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .handleStreamErrors(OperationType.GET, path, uid)
        )
    }

    fun observePublicProfiles(userId: String): Flow<List<PublicProfile>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "public_profiles"
        emitAll(
            db.collection("public_profiles")
                .whereEqualTo("visibility", "public")
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleStreamErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeUserSettings(userId: String): Flow<UserSettings?> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .handleStreamErrors(OperationType.GET, path, uid)
        )
    }

    fun observeBlockedUsers(userId: String): Flow<List<BlockedUser>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/blocked_users"
        emitAll(
            db.collection("users").document(uid).collection("blocked_users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BlockedUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleStreamErrors(OperationType.LIST, path, uid)
        )
    }

    fun observePublicVideos(userId: String): Flow<List<VideoPost>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "videos"
        emitAll(
            db.collection("videos")
                .whereEqualTo("visibility", "public")
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(VideoPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeMyVideos(userId: String): Flow<List<VideoPost>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "videos"
        emitAll(
            db.collection("videos")
                .whereEqualTo("userId", uid)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(VideoPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeMyReports(userId: String): Flow<List<SafetyReport>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "reports"
        emitAll(
            db.collection("reports")
                .whereEqualTo("reporterId", uid)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SafetyReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeFriendRequests(userId: String): Flow<List<FriendRequest>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "friend_requests"
        emitAll(
            db.collection("friend_requests")
                .whereArrayContains("participantUids", uid)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FriendRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeChats(userId: String): Flow<List<ChatThread>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "chats"
        emitAll(
            db.collection("chats")
                .whereArrayContains("participantUids", uid)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeMessages(chatId: String, userId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        require(chatId.isNotBlank()) { "Chat ID cannot be blank." }
        val path = "chats/$chatId/messages"
        emitAll(
            db.collection("chats").document(chatId).collection("messages")
                .whereArrayContains("participantUids", uid)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .handleStreamErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun updateProfile(
        userId: String,
        displayName: String,
        username: String,
        bio: String,
        avatarKey: String,
        privateAccount: Boolean,
        profileTheme: String? = null,
        profileFrame: String? = null,
        birthdayMonthDay: String? = null
    ): Result<Unit> {
        val path = "public_profiles/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanDisplay = displayName.trim().take(50)
            val cleanUser = username.trim().take(24)
            val cleanBio = bio.trim().take(200)
            require(cleanDisplay.isNotEmpty()) { "Display name is required." }
            require(ContentModerator.isValidUsername(cleanUser)) {
                "Username must be 3-24 characters using letters, numbers, or underscores."
            }
            val visibility = if (privateAccount) "private" else "public"

            val profileUpdate = mutableMapOf<String, Any>(
                "displayName" to cleanDisplay,
                "username" to cleanUser,
                "bio" to cleanBio,
                "avatarKey" to avatarKey.take(80),
                "privateAccount" to privateAccount,
                "visibility" to visibility,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            profileTheme?.let { profileUpdate["profileTheme"] = it.take(40) }
            profileFrame?.let { profileUpdate["profileFrame"] = it.take(40) }
            birthdayMonthDay?.let { profileUpdate["birthdayMonthDay"] = it.trim().take(5) }

            db.collection("public_profiles").document(uid).update(profileUpdate).await()

            val settingsUpdate = mutableMapOf<String, Any>(
                "displayName" to cleanDisplay,
                "privateAccount" to privateAccount,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            profileTheme?.let { settingsUpdate["profileTheme"] = it.take(40) }
            profileFrame?.let { settingsUpdate["profileFrame"] = it.take(40) }
            birthdayMonthDay?.let { settingsUpdate["birthdayMonthDay"] = it.trim().take(5) }
            db.collection("users").document(uid).update(settingsUpdate).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateVoiceStatus(
        userId: String,
        statusText: String,
        durationSec: Long
    ): Result<Unit> {
        val path = "public_profiles/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val clean = statusText.trim().take(120)
            db.collection("public_profiles").document(uid).update(
                mapOf(
                    "voiceStatusText" to clean,
                    "voiceStatusDurationSec" to durationSec.coerceIn(0L, 60L),
                    "voiceStatusExpiresAtMs" to if (clean.isBlank()) 0L else System.currentTimeMillis() + 86_400_000L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementAiUsage(userId: String, todayIso: String, nextCount: Long): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "aiUsageDate" to todayIso.take(20),
                    "aiUsageToday" to nextCount.coerceIn(0L, 500L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordDailyChallengeStreak(userId: String, todayIso: String, streak: Long): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "lastChallengeDate" to todayIso.take(20),
                    "dailyStreakCount" to streak.coerceIn(0L, 3650L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAccountData(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("public_profiles").document(uid).delete().await()
            db.collection("users").document(uid).delete().await()
            runCatching { db.collection("leaderboard").document(uid).delete().await() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSettings(
        userId: String,
        privateAccount: Boolean,
        friendRequestPolicy: String,
        restrictUnknownDms: Boolean,
        contentModerationEnabled: Boolean,
        darkThemeEnabled: Boolean,
        showOnlineStatus: Boolean = true
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(friendRequestPolicy in listOf("everyone", "friends_of_friends", "off"))
            db.collection("users").document(uid).update(
                mapOf(
                    "privateAccount" to privateAccount,
                    "friendRequestPolicy" to friendRequestPolicy,
                    "restrictUnknownDms" to restrictUnknownDms,
                    "contentModerationEnabled" to contentModerationEnabled,
                    "darkThemeEnabled" to darkThemeEnabled,
                    "showOnlineStatus" to showOnlineStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("public_profiles").document(uid).update(
                mapOf(
                    "privateAccount" to privateAccount,
                    "visibility" to if (privateAccount) "private" else "public",
                    "onlineVisible" to showOnlineStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateHighScore(userId: String, score: Long): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val clamped = score.coerceIn(0L, 10_000_000L)
            db.collection("users").document(uid).update(
                mapOf(
                    "highScore" to clamped,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun uploadVideo(
        userId: String,
        creatorUsername: String,
        creatorDisplayName: String,
        title: String,
        caption: String,
        category: String,
        visibility: String,
        ownershipConfirmed: Boolean,
        thumbnailKey: String,
        qualityPreset: String = "auto",
        durationSec: Long = 15L,
        compressedSizeKb: Long = 1280L
    ): Result<Unit> {
        var path = "videos"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(ownershipConfirmed) { "You must confirm ownership or permission to share this video." }
            val cleanTitle = title.trim().take(120)
            val cleanCaption = caption.trim().take(300)
            require(cleanTitle.isNotEmpty()) { "Video title is required." }
            require(category in listOf("comedy", "music", "gaming", "dance", "vibes"))
            require(visibility in listOf("public", "private"))

            val docRef = db.collection("videos").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "creatorUsername" to creatorUsername.take(30).ifBlank { "masti_creator" },
                "creatorDisplayName" to creatorDisplayName.take(50).ifBlank { "Masti Creator" },
                "title" to cleanTitle,
                "caption" to cleanCaption,
                "category" to category,
                "visibility" to visibility,
                "ownershipConfirmed" to true,
                "likesCount" to 1L,
                "viewsCount" to 1L,
                "sharesCount" to 0L,
                "commentsCount" to 0L,
                "thumbnailKey" to thumbnailKey.take(100),
                "qualityPreset" to if (qualityPreset in listOf("auto", "1080p", "720p", "480p")) qualityPreset else "auto",
                "durationSec" to durationSec.coerceIn(1L, 3600L),
                "compressedSizeKb" to compressedSizeKb.coerceIn(10L, 2_000_000L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()

            db.collection("public_profiles").document(uid).update(
                mapOf(
                    "postsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun likeVideo(videoId: String): Result<Unit> {
        val path = "videos/$videoId"
        return try {
            requireUserId()
            require(videoId.isNotBlank())
            db.collection("videos").document(videoId).update(
                mapOf(
                    "likesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun shareVideo(videoId: String): Result<Unit> {
        val path = "videos/$videoId"
        return try {
            requireUserId()
            if (videoId.startsWith("featured_coil_")) return Result.success(Unit)
            db.collection("videos").document(videoId).update(
                mapOf(
                    "sharesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteVideo(userId: String, videoId: String): Result<Unit> {
        val path = "videos/$videoId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(videoId.isNotBlank())
            db.collection("videos").document(videoId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun blockUser(
        userId: String,
        blockedUid: String,
        blockedUsername: String,
        reason: String
    ): Result<Unit> {
        val path = "users/$userId/blocked_users/$blockedUid"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(blockedUid.isNotBlank() && blockedUid != uid) { "Cannot block invalid user." }
            val payload = mapOf(
                "blockedUid" to blockedUid,
                "blockedUsername" to blockedUsername.trim().take(30).ifBlank { "user" },
                "reason" to reason.trim().take(200),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("blocked_users").document(blockedUid)
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun unblockUser(userId: String, blockedUid: String): Result<Unit> {
        val path = "users/$userId/blocked_users/$blockedUid"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid)
                .collection("blocked_users").document(blockedUid)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun submitReport(
        userId: String,
        targetType: String,
        targetId: String,
        reason: String,
        details: String
    ): Result<Unit> {
        var path = "reports"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(targetType in listOf("user", "video", "message"))
            require(targetId.isNotBlank() && reason.trim().length >= 3)
            val docRef = db.collection("reports").document()
            path = docRef.path
            val payload = mapOf(
                "reporterId" to uid,
                "targetType" to targetType,
                "targetId" to targetId.take(128),
                "reason" to reason.trim().take(200),
                "details" to details.trim().take(500),
                "status" to "submitted",
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendFriendRequest(
        fromUid: String,
        fromUsername: String,
        fromDisplayName: String,
        toUid: String,
        toUsername: String
    ): Result<Unit> {
        var path = "friend_requests"
        return try {
            val uid = requireUserId()
            check(uid == fromUid)
            require(toUid.isNotBlank() && toUid != uid)
            val docRef = db.collection("friend_requests").document()
            path = docRef.path
            val payload = mapOf(
                "fromUid" to uid,
                "fromUsername" to fromUsername.take(30).ifBlank { "creator" },
                "fromDisplayName" to fromDisplayName.take(50).ifBlank { "Masti Creator" },
                "toUid" to toUid,
                "toUsername" to toUsername.take(30).ifBlank { "friend" },
                "status" to "pending",
                "participantUids" to listOf(uid, toUid),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun respondToFriendRequest(requestId: String, accept: Boolean): Result<Unit> {
        val path = "friend_requests/$requestId"
        return try {
            requireUserId()
            require(requestId.isNotBlank())
            db.collection("friend_requests").document(requestId).update(
                mapOf(
                    "status" to if (accept) "accepted" else "declined",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startChatThread(
        myUid: String,
        myDisplayName: String,
        otherUid: String,
        otherDisplayName: String,
        unknownSender: Boolean
    ): Result<String> {
        val chatId = listOf(myUid, otherUid).sorted().joinToString("_")
        val path = "chats/$chatId"
        return try {
            val uid = requireUserId()
            check(uid == myUid)
            val docRef = db.collection("chats").document(chatId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "participantUids" to listOf(myUid, otherUid),
                    "participantNames" to listOf(myDisplayName.take(50), otherDisplayName.take(50)),
                    "lastMessage" to "Started a Masti chat",
                    "unknownSender" to unknownSender,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(chatId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun startGroupChat(
        myUid: String,
        myDisplayName: String,
        memberUids: List<String>,
        memberNames: List<String>,
        groupTitle: String
    ): Result<String> {
        var path = "chats"
        return try {
            val uid = requireUserId()
            check(uid == myUid)
            val allUids = (listOf(myUid) + memberUids).distinct().take(20)
            require(allUids.size >= 2) { "Select at least one friend to create a group." }
            val allNames = (listOf(myDisplayName.take(50)) + memberNames.map { it.take(50) }).take(allUids.size)
            val docRef = db.collection("chats").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "participantUids" to allUids,
                    "participantNames" to allNames,
                    "lastMessage" to "Created group ${groupTitle.trim().take(60)}",
                    "unknownSender" to false,
                    "groupChat" to true,
                    "groupTitle" to groupTitle.trim().take(60).ifBlank { "Masti Squad" },
                    "pinnedByUids" to emptyList<String>(),
                    "typingUids" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePinChat(chatId: String, currentPinnedBy: List<String>, userId: String): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val next = if (uid in currentPinnedBy) currentPinnedBy - uid else (currentPinnedBy + uid).take(20)
            db.collection("chats").document(chatId).update(
                mapOf(
                    "pinnedByUids" to next,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        chatId: String,
        senderId: String,
        senderName: String,
        text: String,
        participantUids: List<String>,
        messageType: String = "text",
        mediaLabel: String = "",
        voiceDurationSec: Long = 0L,
        replyToMessageId: String = "",
        replyToPreview: String = ""
    ): Result<Unit> {
        var path = "chats/$chatId/messages"
        return try {
            val uid = requireUserId()
            check(uid == senderId)
            val cleanText = text.trim().take(500)
            require(cleanText.isNotEmpty()) { "Message cannot be empty." }
            require(participantUids.size in 2..20 && uid in participantUids)
            val msgRef = db.collection("chats").document(chatId).collection("messages").document()
            path = msgRef.path
            msgRef.set(
                mapOf(
                    "senderId" to uid,
                    "senderName" to senderName.take(50).ifBlank { "Me" },
                    "text" to cleanText,
                    "participantUids" to participantUids,
                    "messageType" to if (messageType in listOf("text", "image", "video", "voice", "forward")) messageType else "text",
                    "mediaLabel" to mediaLabel.take(160),
                    "voiceDurationSec" to voiceDurationSec.coerceIn(0L, 120L),
                    "replyToMessageId" to replyToMessageId.take(128),
                    "replyToPreview" to replyToPreview.take(120),
                    "reactionEmoji" to "",
                    "readByUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("chats").document(chatId).update(
                mapOf(
                    "lastMessage" to cleanText,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun reactToMessage(chatId: String, messageId: String, emoji: String): Result<Unit> {
        val path = "chats/$chatId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("chats").document(chatId)
                .collection("messages").document(messageId)
                .update("reactionEmoji", emoji.take(32))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markMessageRead(chatId: String, message: ChatMessage, userId: String): Result<Unit> {
        val path = "chats/$chatId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            if (uid in message.readByUids || message.readByUids.size >= 20) return Result.success(Unit)
            db.collection("chats").document(chatId)
                .collection("messages").document(message.id)
                .update("readByUids", (message.readByUids + uid).distinct().take(20))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
