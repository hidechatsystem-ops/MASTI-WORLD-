package com.example.data.firebase

import com.example.data.model.AppFeatureConfig
import com.example.data.model.FollowRelation
import com.example.data.model.GameRoom
import com.example.data.model.InstagramReel
import com.example.data.model.LeaderboardEntry
import com.example.data.model.SafetyReport
import com.example.data.model.SavedVideo
import com.example.data.model.StoryItem
import com.example.data.model.VideoComment
import com.example.data.model.WatchRoom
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

class MastiExpansionRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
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

    // --- STORIES & SOCIAL ---

    fun observeActiveStories(userId: String): Flow<List<StoryItem>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val nowMs = System.currentTimeMillis()
        emitAll(
            db.collection("stories")
                .whereEqualTo("visibility", "public")
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.expiresAtMs == 0L || it.expiresAtMs > nowMs }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, "stories", uid)
        )
    }

    fun observeCloseFriendStories(userId: String): Flow<List<StoryItem>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val nowMs = System.currentTimeMillis()
        emitAll(
            db.collection("stories")
                .whereArrayContains("audienceUids", uid)
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.expiresAtMs == 0L || it.expiresAtMs > nowMs }
                }
                .handleStreamErrors(OperationType.LIST, "stories", uid)
        )
    }

    suspend fun createStory(
        userId: String,
        username: String,
        displayName: String,
        avatarKey: String,
        caption: String,
        mediaKey: String,
        storyType: String,
        closeFriendsOnly: Boolean,
        closeFriendUids: List<String>
    ): Result<Unit> {
        var path = "stories"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val audience = (listOf(uid) + if (closeFriendsOnly) closeFriendUids else emptyList())
                .distinct().take(50)
            val docRef = db.collection("stories").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "creatorUsername" to username.take(30).ifBlank { "masti_creator" },
                "creatorDisplayName" to displayName.take(50).ifBlank { "Masti Creator" },
                "avatarKey" to avatarKey.take(80).ifBlank { "emblem" },
                "caption" to caption.trim().take(200),
                "mediaKey" to mediaKey.take(100),
                "storyType" to storyType.take(20),
                "closeFriendsOnly" to closeFriendsOnly,
                "audienceUids" to audience,
                "visibility" to if (closeFriendsOnly) "close_friends" else "public",
                "reactionsCount" to 0L,
                "expiresAtMs" to (System.currentTimeMillis() + 86_400_000L),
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

    suspend fun reactToStory(storyId: String): Result<Unit> {
        val path = "stories/$storyId"
        return try {
            requireUserId()
            db.collection("stories").document(storyId).update(
                mapOf(
                    "reactionsCount" to FieldValue.increment(1L),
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

    fun observeMyFollows(userId: String): Flow<List<FollowRelation>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("follows")
                .whereEqualTo("followerUid", uid)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FollowRelation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleStreamErrors(OperationType.LIST, "follows", uid)
        )
    }

    suspend fun toggleFollow(
        userId: String,
        targetUid: String,
        targetUsername: String,
        targetDisplayName: String,
        currentlyFollowing: Boolean
    ): Result<Boolean> {
        val followId = "${userId}_${targetUid}"
        val path = "follows/$followId"
        return try {
            val uid = requireUserId()
            check(uid == userId && targetUid != uid)
            val ref = db.collection("follows").document(followId)
            if (currentlyFollowing) {
                ref.delete().await()
                Result.success(false)
            } else {
                ref.set(
                    mapOf(
                        "followerUid" to uid,
                        "targetUid" to targetUid,
                        "targetUsername" to targetUsername.take(30).ifBlank { "creator" },
                        "targetDisplayName" to targetDisplayName.take(50).ifBlank { "Creator" },
                        "closeFriend" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleCloseFriend(userId: String, targetUid: String, closeFriend: Boolean): Result<Unit> {
        val followId = "${userId}_${targetUid}"
        val path = "follows/$followId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("follows").document(followId).update(
                mapOf(
                    "closeFriend" to closeFriend,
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

    // --- SAVED VIDEOS & COMMENTS ---

    fun observeSavedVideos(userId: String): Flow<List<SavedVideo>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/saved_videos"
        emitAll(
            db.collection("users").document(uid).collection("saved_videos")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SavedVideo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun toggleSaveVideo(
        userId: String,
        videoId: String,
        title: String,
        creatorUsername: String,
        thumbnailKey: String,
        category: String,
        currentlySaved: Boolean
    ): Result<Boolean> {
        val path = "users/$userId/saved_videos/$videoId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val ref = db.collection("users").document(uid).collection("saved_videos").document(videoId)
            if (currentlySaved) {
                ref.delete().await()
                Result.success(false)
            } else {
                ref.set(
                    mapOf(
                        "videoId" to videoId,
                        "title" to title.take(120).ifBlank { "Masti Clip" },
                        "creatorUsername" to creatorUsername.take(30).ifBlank { "creator" },
                        "thumbnailKey" to thumbnailKey.take(100),
                        "category" to category.take(30),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeVideoComments(videoId: String, userId: String): Flow<List<VideoComment>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "videos/$videoId/comments"
        emitAll(
            db.collection("videos").document(videoId).collection("comments")
                .whereEqualTo("videoVisibility", "public")
                .limit(40)
                .snapshots()
                .map { snap ->
                    snap.toObjects(VideoComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .handleStreamErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun addVideoComment(
        videoId: String,
        videoOwnerId: String,
        videoVisibility: String,
        userId: String,
        authorUsername: String,
        authorDisplayName: String,
        text: String,
        reactionEmoji: String = "💜"
    ): Result<Unit> {
        var path = "videos/$videoId/comments"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanText = text.trim().take(300)
            require(cleanText.isNotEmpty()) { "Comment cannot be empty." }
            val ref = db.collection("videos").document(videoId).collection("comments").document()
            path = ref.path
            ref.set(
                mapOf(
                    "videoId" to videoId,
                    "videoOwnerId" to videoOwnerId,
                    "videoVisibility" to videoVisibility,
                    "userId" to uid,
                    "authorUsername" to authorUsername.take(30).ifBlank { "creator" },
                    "authorDisplayName" to authorDisplayName.take(50).ifBlank { "Creator" },
                    "text" to cleanText,
                    "reactionEmoji" to reactionEmoji.take(16),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (!videoId.startsWith("featured_coil_")) {
                runCatching {
                    db.collection("videos").document(videoId).update(
                        mapOf(
                            "commentsCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- MULTIPLAYER GAME ROOMS & LEADERBOARD ---

    fun observeWaitingGameRooms(userId: String): Flow<List<GameRoom>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("game_rooms")
                .whereEqualTo("status", "waiting")
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, "game_rooms", uid)
        )
    }

    fun observeMyGameRooms(userId: String): Flow<List<GameRoom>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("game_rooms")
                .whereArrayContains("participantUids", uid)
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, "game_rooms", uid)
        )
    }

    suspend fun createGameRoom(
        userId: String,
        hostName: String,
        gameType: String = "tic_tac_toe"
    ): Result<String> {
        var path = "game_rooms"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val code = (1000..9999).random().let { "MW$it" }
            val ref = db.collection("game_rooms").document()
            path = ref.path
            ref.set(
                mapOf(
                    "roomCode" to code,
                    "gameType" to gameType,
                    "hostUid" to uid,
                    "hostName" to hostName.take(50).ifBlank { "Host" },
                    "guestUid" to "",
                    "guestName" to "",
                    "participantUids" to listOf(uid),
                    "board" to List(9) { "" },
                    "turnUid" to uid,
                    "status" to "waiting",
                    "winnerUid" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinGameRoom(roomId: String, userId: String, guestName: String): Result<Unit> {
        val path = "game_rooms/$roomId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val ref = db.collection("game_rooms").document(roomId)
            val snap = ref.get().await()
            val room = snap.toObject(GameRoom::class.java)
                ?: throw IllegalStateException("Room not found.")
            require(room.status == "waiting" && room.hostUid != uid) { "Room is no longer open." }
            ref.update(
                mapOf(
                    "guestUid" to uid,
                    "guestName" to guestName.take(50).ifBlank { "Guest" },
                    "participantUids" to listOf(room.hostUid, uid),
                    "status" to "active",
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

    suspend fun makeTicTacToeMove(room: GameRoom, userId: String, cellIndex: Int): Result<Unit> {
        val path = "game_rooms/${room.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId && room.status == "active" && room.turnUid == uid)
            require(cellIndex in 0..8 && room.board.getOrNull(cellIndex).isNullOrEmpty())
            val mark = if (uid == room.hostUid) "X" else "O"
            val updatedBoard = room.board.toMutableList().apply { set(cellIndex, mark) }
            val winnerMark = checkTicTacToeWinner(updatedBoard)
            val isDraw = winnerMark == null && updatedBoard.none { it.isEmpty() }
            val newStatus = if (winnerMark != null || isDraw) "finished" else "active"
            val winnerUid = when {
                winnerMark == "X" -> room.hostUid
                winnerMark == "O" -> room.guestUid
                isDraw -> "draw"
                else -> ""
            }
            val nextTurn = if (uid == room.hostUid) room.guestUid else room.hostUid
            db.collection("game_rooms").document(room.id).update(
                mapOf(
                    "board" to updatedBoard,
                    "turnUid" to nextTurn,
                    "status" to newStatus,
                    "winnerUid" to winnerUid,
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

    private fun checkTicTacToeWinner(board: List<String>): String? {
        val lines = listOf(
            listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
            listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
            listOf(0, 4, 8), listOf(2, 4, 6)
        )
        for ((a, b, c) in lines) {
            if (board[a].isNotEmpty() && board[a] == board[b] && board[a] == board[c]) {
                return board[a]
            }
        }
        return null
    }

    fun observeLeaderboard(userId: String): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("leaderboard")
                .whereGreaterThanOrEqualTo("totalPoints", 0L)
                .limit(25)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.totalPoints }
                }
                .handleStreamErrors(OperationType.LIST, "leaderboard", uid)
        )
    }

    suspend fun upsertLeaderboardStats(
        userId: String,
        username: String,
        displayName: String,
        avatarKey: String,
        blitzDelta: Long = 0L,
        quizDelta: Long = 0L,
        tttWinsDelta: Long = 0L,
        rpsWinsDelta: Long = 0L,
        emojiDelta: Long = 0L,
        wordDelta: Long = 0L,
        streakDelta: Long = 0L
    ): Result<Unit> {
        val path = "leaderboard/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val ref = db.collection("leaderboard").document(uid)
            val snap = ref.get().await()
            val cur = snap.toObject(LeaderboardEntry::class.java)
            val blitz = maxOf(cur?.blitzScore ?: 0L, blitzDelta)
            val quiz = (cur?.quizScore ?: 0L) + quizDelta
            val ttt = (cur?.ticTacToeWins ?: 0L) + tttWinsDelta
            val rps = (cur?.rpsWins ?: 0L) + rpsWinsDelta
            val emoji = (cur?.emojiScore ?: 0L) + emojiDelta
            val word = (cur?.wordScore ?: 0L) + wordDelta
            val streak = (cur?.dailyStreak ?: 0L) + streakDelta
            val total = blitz + quiz * 20L + ttt * 50L + rps * 25L + emoji * 15L + word * 15L + streak * 30L
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "username" to username.take(30).ifBlank { "creator" },
                        "displayName" to displayName.take(50).ifBlank { "Creator" },
                        "avatarKey" to avatarKey.take(80),
                        "blitzScore" to blitz,
                        "quizScore" to quiz,
                        "ticTacToeWins" to ttt,
                        "rpsWins" to rps,
                        "emojiScore" to emoji,
                        "wordScore" to word,
                        "dailyStreak" to streak,
                        "totalPoints" to total,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "username" to username.take(30).ifBlank { "creator" },
                        "displayName" to displayName.take(50).ifBlank { "Creator" },
                        "avatarKey" to avatarKey.take(80),
                        "blitzScore" to blitz,
                        "quizScore" to quiz,
                        "ticTacToeWins" to ttt,
                        "rpsWins" to rps,
                        "emojiScore" to emoji,
                        "wordScore" to word,
                        "dailyStreak" to streak,
                        "totalPoints" to total,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- WATCH TOGETHER ---

    fun observeActiveWatchRooms(userId: String): Flow<List<WatchRoom>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("watch_rooms")
                .whereEqualTo("status", "active")
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, "watch_rooms", uid)
        )
    }

    suspend fun createWatchRoom(
        userId: String,
        hostName: String,
        title: String,
        videoId: String,
        videoTitle: String,
        videoCategory: String,
        thumbnailKey: String
    ): Result<String> {
        var path = "watch_rooms"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val code = "W${(1000..9999).random()}"
            val ref = db.collection("watch_rooms").document()
            path = ref.path
            ref.set(
                mapOf(
                    "roomCode" to code,
                    "title" to title.trim().take(100).ifBlank { "Watch Party" },
                    "hostUid" to uid,
                    "hostName" to hostName.take(50).ifBlank { "Host" },
                    "videoId" to videoId.take(128),
                    "videoTitle" to videoTitle.take(120),
                    "videoCategory" to videoCategory.take(30),
                    "thumbnailKey" to thumbnailKey.take(100),
                    "playing" to true,
                    "positionMs" to 0L,
                    "status" to "active",
                    "participantUids" to listOf(uid),
                    "participantNames" to listOf(hostName.take(50).ifBlank { "Host" }),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinWatchRoom(room: WatchRoom, userId: String, displayName: String): Result<Unit> {
        val path = "watch_rooms/${room.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            if (uid in room.participantUids) return Result.success(Unit)
            val newUids = (room.participantUids + uid).distinct().take(20)
            val newNames = (room.participantNames + displayName.take(50).ifBlank { "Guest" }).take(20)
            db.collection("watch_rooms").document(room.id).update(
                mapOf(
                    "participantUids" to newUids,
                    "participantNames" to newNames,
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

    suspend fun leaveWatchRoom(room: WatchRoom, userId: String): Result<Unit> {
        val path = "watch_rooms/${room.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            if (uid == room.hostUid) {
                db.collection("watch_rooms").document(room.id).update(
                    mapOf(
                        "status" to "ended",
                        "playing" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val idx = room.participantUids.indexOf(uid)
                val newUids = room.participantUids.filterNot { it == uid }
                val newNames = if (idx in room.participantNames.indices) {
                    room.participantNames.toMutableList().apply { removeAt(idx) }
                } else room.participantNames
                db.collection("watch_rooms").document(room.id).update(
                    mapOf(
                        "participantUids" to newUids,
                        "participantNames" to newNames,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncWatchPlayback(roomId: String, playing: Boolean, positionMs: Long): Result<Unit> {
        val path = "watch_rooms/$roomId"
        return try {
            requireUserId()
            db.collection("watch_rooms").document(roomId).update(
                mapOf(
                    "playing" to playing,
                    "positionMs" to positionMs.coerceIn(0L, 36_000_000L),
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

    // --- ADMIN ROLE CHECK & MODERATION (Server-gated via /admins/{uid}) ---

    fun observeIsAdmin(userId: String): Flow<Boolean> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "admins/$uid"
        emitAll(
            db.collection("admins").document(uid)
                .snapshots()
                .map { snap -> snap.exists() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(false)
                }
        )
    }

    fun observeAdminReports(userId: String, isAdmin: Boolean): Flow<List<SafetyReport>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        if (!isAdmin) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("reports")
                .whereIn("status", listOf("submitted", "reviewed", "dismissed"))
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SafetyReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, "reports", uid)
        )
    }

    fun observeAppFeatureConfig(userId: String): Flow<List<AppFeatureConfig>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("app_config")
                .whereIn("enabled", listOf(true, false))
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppFeatureConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleStreamErrors(OperationType.LIST, "app_config", uid)
        )
    }

    suspend fun adminUpdateReportStatus(reportId: String, newStatus: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireUserId()
            require(newStatus in listOf("reviewed", "dismissed"))
            db.collection("reports").document(reportId).update("status", newStatus).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminToggleFeatureConfig(key: String, label: String, enabled: Boolean): Result<Unit> {
        val path = "app_config/$key"
        return try {
            requireUserId()
            db.collection("app_config").document(key).set(
                mapOf(
                    "key" to key,
                    "enabled" to enabled,
                    "label" to label,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observePublishedInstagramReels(userId: String): Flow<List<InstagramReel>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "instagramReels"
        emitAll(
            db.collection("instagramReels")
                .whereEqualTo("status", "published")
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(InstagramReel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeAllInstagramReels(userId: String): Flow<List<InstagramReel>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "instagramReels"
        emitAll(
            db.collection("instagramReels")
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(InstagramReel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun adminAddInstagramReel(url: String, category: String, title: String, caption: String): Result<Unit> {
        val path = "instagramReels"
        return try {
            val uid = requireUserId()
            val cleanUrl = url.trim()
            require(cleanUrl.contains("instagram.com")) { "Invalid Instagram Reel or Post URL." }
            val docRef = db.collection("instagramReels").document()
            docRef.set(
                mapOf(
                    "url" to cleanUrl.take(300),
                    "status" to "published",
                    "category" to category.trim().take(40).ifBlank { "Entertainment" },
                    "title" to title.trim().take(120),
                    "caption" to caption.trim().take(300),
                    "addedBy" to uid,
                    "likesCount" to 0L,
                    "viewsCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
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

    suspend fun adminUpdateInstagramReelStatus(reelId: String, status: String): Result<Unit> {
        val path = "instagramReels/$reelId"
        return try {
            requireUserId()
            require(status in listOf("published", "unpublished"))
            db.collection("instagramReels").document(reelId).update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteInstagramReel(reelId: String): Result<Unit> {
        val path = "instagramReels/$reelId"
        return try {
            requireUserId()
            db.collection("instagramReels").document(reelId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun likeInstagramReel(reelId: String): Result<Unit> {
        val path = "instagramReels/$reelId"
        return try {
            requireUserId()
            db.collection("instagramReels").document(reelId).update(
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
}
