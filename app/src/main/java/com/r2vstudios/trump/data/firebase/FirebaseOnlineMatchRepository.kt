package com.r2vstudios.trump.data.firebase

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.ServerValue
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener
import com.r2vstudios.trump.domain.engine.RuleEngine
import com.r2vstudios.trump.domain.engine.deal
import com.r2vstudios.trump.domain.engine.prepareStart
import com.r2vstudios.trump.domain.engine.withReplacementHost
import com.r2vstudios.trump.domain.engine.withoutMember
import com.r2vstudios.trump.domain.engine.replaceDepartedPlayer
import com.r2vstudios.trump.domain.model.Card
import com.r2vstudios.trump.domain.model.MatchConfig
import com.r2vstudios.trump.domain.model.MatchState
import com.r2vstudios.trump.domain.model.QuickMode
import com.r2vstudios.trump.domain.model.QuickQueue
import com.r2vstudios.trump.domain.model.OnlineRoom
import com.r2vstudios.trump.domain.model.OnlineSeat
import com.r2vstudios.trump.domain.model.Player
import com.r2vstudios.trump.domain.model.RoomStatus
import com.r2vstudios.trump.domain.model.TableEmote
import com.r2vstudios.trump.domain.model.UserProfile
import com.r2vstudios.trump.domain.repository.OnlineMatchRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.longOrNull
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal const val PRESENCE_NODE = "_presence"
internal const val STALE_PRESENCE_TTL_MS = 10 * 60_000L

class FirebaseOnlineMatchRepository(
    private val context: Context
) : OnlineMatchRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override val hasRealtimeDatabaseConfigured: Boolean
        get() {
            val resId = context.resources.getIdentifier(
                "firebase_database_url",
                "string",
                context.packageName
            )
            return resId != 0 && context.getString(resId).isNotBlank()
        }

    override val isOnlineBackendAvailable: Boolean
        get() = FirebaseAvailability.isConfigured(context) && hasRealtimeDatabaseConfigured

    private fun dbRef() = FirebaseDatabase.getInstance().reference

    private fun roomNode(roomCode: String) =
        dbRef().child("rooms").child(roomCode.uppercase())

    private fun matchmakingQueueNode(queue: QuickQueue) =
        dbRef().child("rooms").child(MATCHMAKING_NODE).child("openRooms_${queue.key}")

    private fun legacyMatchmakingQueueNode(queue: QuickQueue) =
        dbRef().child("rooms").child(MATCHMAKING_NODE).child("openRoomCode_${queue.key}")

    private fun matchmakingQueueEntryNode(queue: QuickQueue, roomCode: String) =
        matchmakingQueueNode(queue).child(roomCode.uppercase())

    override suspend fun findOrJoinQuickMatch(user: UserProfile, totalRounds: Int, mode: QuickMode): Result<OnlineRoom> {
        if (!isOnlineBackendAvailable) {
            return Result.failure(missingFirebaseError())
        }
        val queue = QuickQueue(if (totalRounds == 5) 5 else 3, mode)
        return runCatching {
            val queueNode = matchmakingQueueNode(queue)
            val candidates = queueNode.orderByValue().limitToFirst(MAX_QUEUE_CANDIDATES).get().await()
            val candidateCodes = linkedMapOf<String, Long>()
            val legacyCode = legacyMatchmakingQueueNode(queue).get().await()
                .getValue(String::class.java)?.takeIf { it.matches(ROOM_CODE_REGEX) }
            if (legacyCode != null) {
                candidateCodes[legacyCode] = fetchRoom(legacyCode)?.createdAtMs ?: 0L
            }
            for (entry in candidates.children) {
                val code = entry.key?.takeIf { it.matches(ROOM_CODE_REGEX) } ?: continue
                candidateCodes.putIfAbsent(code, entry.getValue(Long::class.java) ?: 0L)
            }
            if (legacyCode == null) {
                candidateCodes.keys.firstOrNull()?.let { reserveLegacyQueueIfEmpty(queue, it) }
            }
            val entries = if (mode.teams) candidateCodes.entries.shuffled() else candidateCodes.entries
            for ((code, queuedAtMs) in entries) {
                val existing = fetchRoom(code)
                val isFresh = existing != null &&
                    System.currentTimeMillis() - existing.createdAtMs in 0L..PUBLIC_ROOM_MAX_AGE_MS
                if (existing != null && isFresh && queue.accepts(existing) &&
                    existing.seats.any { it.playerId == user.uid }
                ) {
                    if (existing.seats.size >= MAX_SEATS) {
                        removeQueueEntryIfSame(queue, code, queuedAtMs)
                        removeLegacyQueueIfSame(queue, code)
                    }
                    return@runCatching existing
                }
                if (existing == null || !isFresh || !queue.accepts(existing) ||
                    existing.seats.size >= MAX_SEATS
                ) {
                    removeQueueEntryIfSame(queue, code, queuedAtMs)
                    removeLegacyQueueIfSame(queue, code)
                    continue
                }

                val joined = tryJoinPublicRoom(code, queue, user)
                if (joined != null) {
                    if (joined.seats.size >= MAX_SEATS) {
                        removeQueueEntryIfSame(queue, code, queuedAtMs)
                        removeLegacyQueueIfSame(queue, code)
                    }
                    return@runCatching joined
                }

                // The room may have filled or started after the candidate snapshot.
                val latest = fetchRoom(code)
                if (latest == null || !queue.accepts(latest) ||
                    latest.status != RoomStatus.WAITING || latest.seats.size >= MAX_SEATS ||
                    System.currentTimeMillis() - latest.createdAtMs !in 0L..PUBLIC_ROOM_MAX_AGE_MS
                ) {
                    removeQueueEntryIfSame(queue, code, queuedAtMs)
                    removeLegacyQueueIfSame(queue, code)
                }
            }

            val newRoom = createWaitingRoom(user, queue.rounds, isPublic = true, mode = mode)
            // Resolve simultaneous room creation before advertising a second room.
            val reservedCode = reserveLegacyQueueIfEmpty(queue, newRoom.roomCode)
            if (reservedCode != null && reservedCode != newRoom.roomCode &&
                reservedCode.matches(ROOM_CODE_REGEX) && fetchRoom(reservedCode) != null
            ) {
                val joined = tryJoinPublicRoom(reservedCode, queue, user)
                if (joined != null) {
                    runCatching { roomNode(newRoom.roomCode).removeValue().await() }
                        .onFailure {
                            if (it is CancellationException) throw it
                            AppErrorHandler.reportUnexpected(context, "discard_unpublished_room", it)
                        }
                    if (joined.seats.size >= MAX_SEATS) clearQueueIfRoom(queue, reservedCode)
                    return@runCatching joined
                }
            }
            // The pointer can attract players before this second write reaches the server.
            try {
                matchmakingQueueEntryNode(queue, newRoom.roomCode).setValue(newRoom.createdAtMs).await()
                newRoom
            } catch (error: com.google.firebase.database.DatabaseException) {
                val latest = fetchRoom(newRoom.roomCode)
                if (latest == null || latest.hostId != user.uid || latest.status != RoomStatus.IN_GAME ||
                    latest.queue != queue) throw error
                latest
            }
        }
    }

    private suspend fun tryJoinPublicRoom(
        roomCode: String,
        queue: QuickQueue,
        user: UserProfile
    ): OnlineRoom? = runCatching {
        transactRoom(roomCode) { room ->
            check(queue.accepts(room))
            check(System.currentTimeMillis() - room.createdAtMs in 0L..PUBLIC_ROOM_MAX_AGE_MS)
            check(room.status == RoomStatus.WAITING)
            room.withJoinedSeat(user, ready = true)
        }
    }.onFailure {
        if (it is CancellationException) throw it
    }.getOrNull()

    override suspend fun createRoom(host: UserProfile, totalRounds: Int): Result<OnlineRoom> {
        if (!isOnlineBackendAvailable) {
            return Result.failure(missingFirebaseError())
        }
        return runCatching {
            createWaitingRoom(host, totalRounds.coerceIn(1, 10), isPublic = false)
        }
    }

    override suspend fun joinRoom(roomCode: String, user: UserProfile, inviteHost: String): Result<OnlineRoom> {
        if (!isOnlineBackendAvailable) {
            return Result.failure(missingFirebaseError())
        }
        return runCatching {
            val cleanCode = roomCode.trim().uppercase()
            require(cleanCode.matches(ROOM_CODE_REGEX)) { "Enter a valid room code." }

            if (inviteHost.isNotEmpty()) {
                FriendsRepository(user.uid).verifyInvite(inviteHost, cleanCode)
            }
            val room = fetchRoom(cleanCode) ?: error("Room $cleanCode not found.")
            fun checkHost(table: OnlineRoom) {
                if (inviteHost.isNotEmpty()) {
                    check(!table.isPublicMatchmaking && table.hostId == inviteHost) { "The room host changed." }
                }
            }
            checkHost(room)
            val effectiveExpiryMs = room.expiresAtMs.takeIf { it > 0L }
                ?: (room.createdAtMs + WAITING_ROOM_TTL_MS)
            require(effectiveExpiryMs > System.currentTimeMillis()) { "Room $cleanCode has expired." }
            if (room.seats.any { it.playerId == user.uid }) {
                return@runCatching room
            }
            require(room.status == RoomStatus.WAITING) { "Match already started in room $cleanCode." }
            require(room.seats.size < 4) { "Room $cleanCode is full (4/4 players)." }

            transactRoom(cleanCode) { current ->
                checkHost(current)
                check(current.status == RoomStatus.WAITING) { "Match already started in room $cleanCode." }
                val currentExpiry = current.expiresAtMs.takeIf { it > 0L }
                    ?: (current.createdAtMs + WAITING_ROOM_TTL_MS)
                check(currentExpiry > System.currentTimeMillis()) { "Room $cleanCode has expired." }
                current.withJoinedSeat(user, ready = false)
            }
        }
    }

    override suspend fun toggleReady(roomCode: String, playerId: String, ready: Boolean): Result<Unit> {
        if (!isOnlineBackendAvailable) return Result.failure(missingFirebaseError())
        return runCatching {
            check(FirebaseAuth.getInstance().currentUser?.uid == playerId) { "Account changed." }
            transactRoom(roomCode) { room ->
                check(room.status == RoomStatus.WAITING) { "This table has already started." }
                check(room.seats.any { it.playerId == playerId }) { "You are not seated at this table." }
                room.copy(seats = room.seats.map { seat ->
                    if (seat.playerId == playerId) seat.copy(isReady = ready) else seat
                })
            }
        }
    }

    override suspend fun fillEmptySeatsWithBotsAndStart(roomCode: String, teamMode: Boolean, partnerId: String?): Result<MatchState> {
        if (!isOnlineBackendAvailable) return Result.failure(missingFirebaseError())
        return runCatching {
            val uid = FirebaseAuth.getInstance().currentUser?.uid
                ?: error("Sign in to start this match.")
            lateinit var initialMatch: MatchState
            val startedRoom = transactRoom(roomCode, createGame = { room ->
                room.deal(teamMode).also { initialMatch = it }
            }) { current ->
                check(current.expiresAtMs <= 0 || current.expiresAtMs > System.currentTimeMillis()) {
                    "This room has expired."
                }
                current.prepareStart(uid, teamMode, partnerId)
            }
            if (startedRoom.isPublicMatchmaking) {
                runCatching { clearQueueIfRoom(startedRoom.queue, startedRoom.roomCode) }
            }
            initialMatch
        }
    }

    override suspend fun leaveRoom(roomCode: String, playerId: String) {
        if (!isOnlineBackendAvailable) return
        runCatching {
            check(FirebaseAuth.getInstance().currentUser?.uid == playerId) { "Account changed." }
            val updated = transactRoom(roomCode, departingPlayerId = playerId) { current ->
                current.withoutMember(playerId)
            }
            if (updated.seats.isEmpty()) {
                if (updated.isPublicMatchmaking) {
                    clearQueueIfRoom(updated.queue, updated.roomCode)
                }
                roomNode(roomCode).removeValue().await()
                return
            }

        }.onFailure { AppErrorHandler.reportUnexpected(context, "leave_room", it) }
    }

    override suspend fun closeRoom(roomCode: String, playerId: String) {
        if (!isOnlineBackendAvailable) return
        runCatching {
            val closed = transactRoom(roomCode) { current ->
                require(current.hostId == playerId) { "Only the room host can close this table." }
                current.copy(status = RoomStatus.FINISHED, seats = emptyList())
            }
            if (closed.seats.isEmpty()) {
                if (closed.isPublicMatchmaking) {
                    clearQueueIfRoom(closed.queue, closed.roomCode)
                }
                roomNode(roomCode).removeValue().await()
            }
        }
    }

    override fun observeRoom(roomCode: String): Flow<OnlineRoom?> =
        observeRoomValue(roomCode) { it.toOnlineRoom() }

    override fun observeHostId(roomCode: String): Flow<String?> =
        observeRoomValue(roomCode, "hostUid") { it.value as? String }

    override fun observeMatchState(roomCode: String): Flow<MatchState?> =
        observeRoomValue(roomCode, "game") { snapshot ->
            if (!snapshot.exists()) return@observeRoomValue null
            val match = snapshot.toMatchState() ?: error("Unsupported match. Please update the app.")
            val uid = FirebaseAuth.getInstance().currentUser?.uid
            check(uid != null && match.hasOnlineSeat(roomCode, uid)) { "You are not seated at this table." }
            match
        }

    private fun <T> observeRoomValue(
        roomCode: String,
        child: String? = null,
        decode: (DataSnapshot) -> T?
    ): Flow<T?> {
        if (!isOnlineBackendAvailable || !roomCode.uppercase().matches(ROOM_CODE_REGEX)) return flowOf(null)
        return callbackFlow {
            val room = roomNode(roomCode)
            val ref = if (child == null) room else room.child(child)
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    runCatching { decode(snapshot) }
                        .onSuccess { trySend(it) }
                        .onFailure { close(it) }
                }

                override fun onCancelled(error: DatabaseError) {
                    close(error.toException())
                }
            }
            ref.addValueEventListener(listener)
            awaitClose { ref.removeEventListener(listener) }
        }
    }

    override suspend fun hasOtherOnlinePlayers(uid: String): Boolean? {
        if (!isOnlineBackendAvailable || FirebaseAuth.getInstance().currentUser == null) return null
        return runCatching {
            val freshAfter = System.currentTimeMillis() - STALE_PRESENCE_TTL_MS
            dbRef().child("rooms").child(PRESENCE_NODE)
                .orderByValue()
                .startAt(freshAfter.toDouble())
                .limitToLast(2)
                .get().await().children.any { it.key != uid }
        }.onFailure {
            if (it is CancellationException) throw it
            AppErrorHandler.reportUnexpected(context, "check_matchmaking_presence", it)
        }.getOrNull()
    }

    private fun String?.hasPresence() = !isNullOrBlank() && !startsWith("local_")

    override suspend fun keepPresence(uid: String?) {
        if (!isOnlineBackendAvailable || !uid.hasPresence() || FirebaseAuth.getInstance().currentUser?.uid != uid) return
        val ref = dbRef().child("rooms").child(PRESENCE_NODE).child(uid.orEmpty())
        try {
            while (true) {
                // A dropped connection uses up the disconnect handler, so arm it again on each beat.
                runCatching { ref.onDisconnect().removeValue().await() }
                    .onFailure {
                        if (it is CancellationException) throw it
                        AppErrorHandler.reportUnexpected(context, "arm_presence", it)
                    }
                runCatching { ref.setValue(ServerValue.TIMESTAMP).await() }
                    .onFailure {
                        if (it is CancellationException) throw it
                        AppErrorHandler.reportUnexpected(context, "refresh_presence", it)
                    }
                delay(PRESENCE_HEARTBEAT_MS)
            }
        } finally {
            if (FirebaseAuth.getInstance().currentUser?.uid == uid) ref.removeValue()
        }
    }

    override fun observeOnlinePlayersCount(uid: String?): Flow<Int> {
        if (!isOnlineBackendAvailable || FirebaseAuth.getInstance().currentUser == null) {
            return flowOf(0)
        }
        return callbackFlow {
            val presenceRoot = dbRef().child("rooms").child(PRESENCE_NODE)
            val isPresent = uid.hasPresence()

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val freshAfter = System.currentTimeMillis() - STALE_PRESENCE_TTL_MS
                    val count = snapshot.children.count {
                        (it.getValue(Long::class.java) ?: 0L) >= freshAfter
                    }
                        .coerceAtLeast(if (isPresent) 1 else 0)
                    trySend(count)
                }

                override fun onCancelled(error: DatabaseError) {
                    AppErrorHandler.reportUnexpected(context, "observe_presence", error.toException())
                    trySend(0)
                }
            }
            val countQuery = presenceRoot.orderByValue().limitToLast(MAX_PRESENCE_COUNT)
            countQuery.addValueEventListener(listener)
            launch {
                runCatching { cleanupStalePresence(presenceRoot) }
                    .onFailure { AppErrorHandler.reportUnexpected(context, "cleanup_presence", it) }
            }
            awaitClose {
                countQuery.removeEventListener(listener)
            }
        }
    }

    override fun observeAwayPlayerIds(roomCode: String): Flow<Set<String>> {
        if (!isOnlineBackendAvailable) return flowOf(emptySet())
        return callbackFlow {
            val ref = roomNode(roomCode).child("away")
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val away = snapshot.children.mapNotNull { child ->
                        val isAway = child.getValue(Boolean::class.java) == true
                        val key = child.key
                        if (isAway && !key.isNullOrBlank()) key else null
                    }.toSet()
                    trySend(away)
                }

                override fun onCancelled(error: DatabaseError) {
                    AppErrorHandler.reportUnexpected(context, "observe_away_players", error.toException())
                    trySend(emptySet())
                }
            }
            ref.addValueEventListener(listener)
            awaitClose { ref.removeEventListener(listener) }
        }
    }

    override suspend fun setPlayerAwayStatus(roomCode: String, playerId: String, isAway: Boolean) {
        if (!isOnlineBackendAvailable || playerId.isBlank()) return
        runCatching {
            val awayRef = roomNode(roomCode).child("away").child(playerId)
            // Reset any stale disconnect write, arm the next one, then publish the
            // current state. Re-arming on every update keeps reconnects reliable.
            if (isAway) {
                awayRef.onDisconnect().setValue(true).await()
                awayRef.setValue(true).await()
            } else {
                runCatching { awayRef.onDisconnect().cancel().await() }
                awayRef.setValue(false).await()
                awayRef.onDisconnect().setValue(true).await()
            }
        }.onFailure { AppErrorHandler.reportUnexpected(context, "set_away_status", it) }
    }

    override suspend fun claimHostIfAway(
        roomCode: String,
        playerId: String,
        expectedHostId: String
    ): Result<Unit> {
        if (!isOnlineBackendAvailable) return Result.failure(missingFirebaseError())
        return runCatching {
            check(FirebaseAuth.getInstance().currentUser?.uid == playerId) { "Account changed." }
            var awayPlayerIds = emptySet<String>()
            transactRoom(roomCode, inspectRoot = { root ->
                awayPlayerIds = root["away"].asStringMap().filterValues { it == true }.keys
            }) { current ->
                current.withReplacementHost(playerId, expectedHostId, awayPlayerIds)
            }
            Unit
        }.onFailure { if (it is CancellationException) throw it }
    }

    override suspend fun reclaimOnlineSeat(roomCode: String, playerId: String): Result<Unit> {
        setPlayerAwayStatus(roomCode, playerId, isAway = false)
        return updateMatchState(roomCode) { current ->
            val target = current.playerById(playerId) ?: return@updateMatchState current
            if (target.isKickedForInactivity) {
                error("Removed from table after being away for too long.")
            }
            val timedOut = current.phase == com.r2vstudios.trump.domain.model.GamePhase.MATCH_OVER ||
                (target.autoBotSinceMs > 0L &&
                    System.currentTimeMillis() - target.autoBotSinceMs >= INACTIVITY_REMOVAL_TIMEOUT_MS)
            if (target.isAutoBot && timedOut) {
                return@updateMatchState current.copy(
                    players = current.players.map { player ->
                        if (player.id == playerId) player.asInactiveBot() else player
                    }
                )
            }
            if (!target.isAutoBot && target.consecutiveAutoTurns == 0) {
                return@updateMatchState current
            }
            current.copy(
                players = current.players.map { p ->
                    if (p.id == playerId) {
                        p.copy(isAutoBot = false, consecutiveAutoTurns = 0, autoBotSinceMs = 0L)
                    } else {
                        p
                    }
                }
            )
        }
    }

    override suspend fun expireInactiveSeats(roomCode: String): Result<Unit> {
        val now = System.currentTimeMillis()
        return updateMatchState(roomCode) { current ->
            val matchHasEnded = current.phase == com.r2vstudios.trump.domain.model.GamePhase.MATCH_OVER
            val players = current.players.map { player ->
                if (!player.isAutoBot || player.isKickedForInactivity) {
                    player
                } else {
                    val startedAt = player.autoBotSinceMs.takeIf { it > 0L } ?: now
                    val withStartTime = if (player.autoBotSinceMs > 0L) player else player.copy(autoBotSinceMs = startedAt)
                    if (matchHasEnded || now - startedAt >= INACTIVITY_REMOVAL_TIMEOUT_MS) {
                        withStartTime.asInactiveBot()
                    } else {
                        withStartTime
                    }
                }
            }
            if (players == current.players) current else current.copy(players = players)
        }
    }

    override suspend fun submitOnlineBid(
        roomCode: String,
        playerId: String,
        bid: Int,
        isAutoBotTurn: Boolean
    ): Result<Unit> {
        return updateMatchState(roomCode) { current ->
            val stepped = RuleEngine.submitBid(current, playerId, bid)
            applyAutoTurnTracking(stepped, playerId, isAutoBotTurn)
        }
    }

    override suspend fun playOnlineCard(
        roomCode: String,
        playerId: String,
        card: Card,
        isAutoBotTurn: Boolean
    ): Result<Unit> {
        return updateMatchState(roomCode) { current ->
            val stepped = RuleEngine.playCard(current, playerId, card)
            applyAutoTurnTracking(stepped, playerId, isAutoBotTurn)
        }
    }

    private fun applyAutoTurnTracking(
        state: MatchState,
        playerId: String,
        isAutoBotTurn: Boolean
    ): MatchState {
        val target = state.playerById(playerId) ?: return state
        if (target.isBot || target.isKickedForInactivity) return state

        val updatedPlayer = if (isAutoBotTurn) {
            val nextMissCount = target.consecutiveAutoTurns + 1
            target.copy(
                isAutoBot = true,
                consecutiveAutoTurns = nextMissCount,
                autoBotSinceMs = target.autoBotSinceMs.takeIf { it > 0L } ?: System.currentTimeMillis()
            )
        } else {
            if (!target.isAutoBot && target.consecutiveAutoTurns == 0) return state
            target.copy(
                isAutoBot = false,
                consecutiveAutoTurns = 0,
                autoBotSinceMs = 0L
            )
        }

        return state.copy(
            players = state.players.map { if (it.id == playerId) updatedPlayer else it }
        )
    }

    private fun Player.asInactiveBot(): Player = copy(
        isBot = true,
        isLocalHuman = false,
        isAutoBot = false,
        isKickedForInactivity = true
    )

    override suspend fun advanceOnlineTrick(roomCode: String): Result<Unit> {
        return updateMatchState(roomCode) { current ->
            RuleEngine.advanceAfterTrick(current)
        }
    }

    override suspend fun startNextOnlineRound(roomCode: String): Result<Unit> {
        return updateMatchState(roomCode) { current ->
            RuleEngine.startNextRound(current)
        }
    }

    override suspend fun sendTableEmote(roomCode: String, emote: TableEmote): Result<Unit> {
        if (!isOnlineBackendAvailable) return Result.failure(missingFirebaseError())
        return runCatching {
            roomNode(roomCode).child("latestEmote").setValue(mapOf(
                "id" to emote.id,
                "playerId" to emote.playerId,
                "emoji" to emote.emoji,
                "label" to emote.label,
                "sentAtMs" to emote.sentAtMs
            )).await()
            Unit
        }
    }

    override fun observeTableEmote(roomCode: String): Flow<TableEmote?> {
        if (!isOnlineBackendAvailable) return flowOf(null)
        return callbackFlow {
            val ref = roomNode(roomCode).child("latestEmote")
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val parsed = if (!snapshot.exists()) null else TableEmote(
                        id = snapshot.child("id").getValue(String::class.java).orEmpty(),
                        playerId = snapshot.child("playerId").getValue(String::class.java).orEmpty(),
                        emoji = snapshot.child("emoji").getValue(String::class.java).orEmpty(),
                        label = snapshot.child("label").getValue(String::class.java).orEmpty(),
                        sentAtMs = snapshot.child("sentAtMs").getValue(Long::class.java) ?: 0L
                    )
                    trySend(parsed)
                }

                override fun onCancelled(error: DatabaseError) {
                    AppErrorHandler.reportUnexpected(context, "observe_table_emote", error.toException())
                    trySend(null)
                }
            }
            ref.addValueEventListener(listener)
            awaitClose { ref.removeEventListener(listener) }
        }
    }

    private suspend fun updateMatchState(
        roomCode: String,
        transform: (MatchState) -> MatchState
    ): Result<Unit> {
        if (!isOnlineBackendAvailable) return Result.failure(missingFirebaseError())
        return runCatching {
            val roomRef = roomNode(roomCode)
            var transformError: Throwable? = null
            var next: MatchState? = null
            suspendCancellableCoroutine<Unit> { continuation ->
                roomRef.child("game").runTransaction(object : Transaction.Handler {
                    override fun doTransaction(currentData: MutableData): Transaction.Result {
                        return try {
                            val existing = currentData.value.asStringMap()
                            val current = existing.toMatchState()
                                ?: error("Online match state missing or unsupported.")
                            val uid = FirebaseAuth.getInstance().currentUser?.uid
                            check(uid != null && current.hasOnlineSeat(roomCode, uid)) { "You are not seated at this table." }
                            val changed = transform(current)
                            currentData.value = existing + changed.toDatabaseGame()
                            next = changed
                            transformError = null
                            Transaction.success(currentData)
                        } catch (error: Throwable) {
                            transformError = error
                            Transaction.abort()
                        }
                    }

                    override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) {
                        if (!continuation.isActive) return
                        when {
                            error != null -> continuation.resumeWithException(error.toException())
                            transformError != null -> continuation.resumeWithException(transformError!!)
                            !committed -> continuation.resumeWithException(IllegalStateException("The match changed. Please try again."))
                            else -> continuation.resume(Unit)
                        }
                    }
                }, false)
            }
            val committed = next ?: error("Online match state missing after update.")
            val expiresAtMs = System.currentTimeMillis() + if (
                committed.phase == com.r2vstudios.trump.domain.model.GamePhase.MATCH_OVER
            ) FINISHED_ROOM_TTL_MS else IN_GAME_ROOM_TTL_MS
            runCatching { roomRef.child("expiresAtMs").setValue(expiresAtMs).await() }
        }
    }

    private suspend fun fetchRoom(roomCode: String): OnlineRoom? =
        roomNode(roomCode).get().await().toOnlineRoom()

    private suspend fun cleanupStalePresence(presenceRoot: DatabaseReference) {
        val staleBeforeMs = System.currentTimeMillis() - STALE_PRESENCE_TTL_MS
        val staleEntries = presenceRoot.orderByValue()
            .endAt(staleBeforeMs.toDouble())
            .limitToFirst(MAX_CLEANUP_BATCH)
            .get()
            .await()

        for (entry in staleEntries.children) {
            val uid = entry.key?.takeIf { it.isNotBlank() } ?: continue
            suspendCancellableCoroutine<Unit> { continuation ->
                presenceRoot.child(uid).runTransaction(object : Transaction.Handler {
                    override fun doTransaction(currentData: MutableData): Transaction.Result {
                        val lastSeen = (currentData.value as? Number)?.toLong() ?: return Transaction.abort()
                        if (lastSeen > staleBeforeMs) return Transaction.abort()
                        currentData.value = null
                        return Transaction.success(currentData)
                    }

                    override fun onComplete(
                        error: DatabaseError?,
                        committed: Boolean,
                        currentData: DataSnapshot?
                    ) {
                        if (!continuation.isActive) return
                        when {
                            error != null -> continuation.resumeWithException(error.toException())
                            else -> continuation.resume(Unit)
                        }
                    }
                }, false)
            }
        }
    }

    private suspend fun transactRoom(
        roomCode: String,
        createGame: ((OnlineRoom) -> MatchState)? = null,
        departingPlayerId: String? = null,
        inspectRoot: (Map<String, Any?>) -> Unit = {},
        transform: (OnlineRoom) -> OnlineRoom
    ): OnlineRoom = suspendCancellableCoroutine { continuation ->
        var updateError: Throwable? = null
        roomNode(roomCode).runTransaction(object : Transaction.Handler {
            override fun doTransaction(currentData: MutableData): Transaction.Result {
                // A cold local cache can initially be empty for an existing server room.
                // Returning an unchanged value lets Firebase retry with the current room.
                if (currentData.value == null) {
                    updateError = null
                    return Transaction.success(currentData)
                }
                val root = currentData.value.asStringMap().toMutableMap()
                return try {
                    val current = root.toOnlineRoom(roomCode) ?: error("Room $roomCode not found.")
                    inspectRoot(root)
                    val updated = transform(current)
                    // The deal and seating must commit together, including on transaction retries.
                    if (createGame != null) {
                        check(root["game"] == null) { "This match has already started." }
                        root["game"] = createGame(updated).toDatabaseGame()
                    } else if (departingPlayerId != null && updated.status == RoomStatus.IN_GAME &&
                        current.seats.any { it.playerId == departingPlayerId }
                    ) {
                        // Membership is required to write the game, so hand off before removing it.
                        val game = root["game"].asStringMap()
                        val state = game.toMatchState() ?: error("Unsupported match state.")
                        root["game"] = game + state.replaceDepartedPlayer(departingPlayerId).toDatabaseGame()
                    }
                    root["roomSchemaVersion"] = ROOM_SCHEMA_VERSION
                    root["hostUid"] = updated.hostId
                    root["totalRounds"] = updated.totalRounds
                    root["isPublicMatchmaking"] = updated.isPublicMatchmaking
                    root["status"] = updated.status.name
                    root["createdAtMs"] = updated.createdAtMs
                    val expiresAtMs = System.currentTimeMillis() + when (updated.status) {
                        RoomStatus.WAITING -> WAITING_ROOM_TTL_MS
                        RoomStatus.IN_GAME -> IN_GAME_ROOM_TTL_MS
                        RoomStatus.FINISHED -> FINISHED_ROOM_TTL_MS
                    }
                    root["expiresAtMs"] = expiresAtMs
                    val previousMembers = root["members"].asStringMap()
                    root["members"] = updated.seats.associate { seat ->
                        seat.playerId to (previousMembers[seat.playerId].asStringMap() + seat.toDatabaseMap())
                    }
                    currentData.value = root
                    updateError = null
                    Transaction.success(currentData)
                } catch (error: Throwable) {
                    updateError = error
                    Transaction.abort()
                }
            }

            override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) {
                if (!continuation.isActive) return
                when {
                    error != null -> continuation.resumeWithException(error.toException())
                    updateError != null -> continuation.resumeWithException(updateError!!)
                    !committed -> continuation.resumeWithException(IllegalStateException("The room changed. Please try again."))
                    else -> {
                        val updated = (currentData?.value).asStringMap().toOnlineRoom(roomCode)
                        if (updated == null) continuation.resumeWithException(IllegalStateException("Room $roomCode not found."))
                        else continuation.resume(updated)
                    }
                }
            }
        }, false)
    }

    private suspend fun createWaitingRoom(
        host: UserProfile,
        totalRounds: Int,
        isPublic: Boolean,
        mode: QuickMode = QuickMode.INDIVIDUAL
    ): OnlineRoom {
        repeat(10) {
            val createdAtMs = System.currentTimeMillis()
            val candidate = OnlineRoom(
                roomCode = generateRoomCode(),
                hostId = host.uid,
                totalRounds = totalRounds,
                isPublicMatchmaking = isPublic,
                quickMode = mode,
                status = RoomStatus.WAITING,
                seats = listOf(OnlineSeat(
                    seatIndex = 0,
                    playerId = host.uid,
                    displayName = host.displayName,
                    avatarIcon = host.avatarIcon,
                    countryCode = host.countryCode,
                    isBot = false,
                    isReady = true,
                    isHost = true
                )),
                createdAtMs = createdAtMs,
                expiresAtMs = createdAtMs + WAITING_ROOM_TTL_MS
            )
            if (createRoomRecord(candidate)) return candidate
        }
        error("Couldn't reserve a room code. Try again.")
    }

    private suspend fun createRoomRecord(room: OnlineRoom): Boolean = suspendCancellableCoroutine { continuation ->
        var codeTaken = false
        roomNode(room.roomCode).runTransaction(object : Transaction.Handler {
            override fun doTransaction(currentData: MutableData): Transaction.Result {
                if (currentData.value != null) {
                    codeTaken = true
                    return Transaction.abort()
                }
                currentData.value = room.toDatabaseRoot()
                return Transaction.success(currentData)
            }

            override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) {
                if (!continuation.isActive) return
                when {
                    error != null -> continuation.resumeWithException(error.toException())
                    codeTaken -> continuation.resume(false)
                    !committed -> continuation.resume(false)
                    else -> continuation.resume(true)
                }
            }
        }, false)
    }

    private fun OnlineRoom.toDatabaseRoot(): Map<String, Any> = mapOf(
        "roomSchemaVersion" to ROOM_SCHEMA_VERSION,
        "hostUid" to hostId,
        "totalRounds" to totalRounds,
        "isPublicMatchmaking" to isPublicMatchmaking,
        "status" to status.name,
        "createdAtMs" to createdAtMs,
        "expiresAtMs" to (expiresAtMs.takeIf { it > 0L } ?: (createdAtMs + WAITING_ROOM_TTL_MS)),
        "members" to seats.associate { it.playerId to it.toDatabaseMap() }
    ) + (if (quickMode.teams) mapOf("quickMode" to quickMode.name) else emptyMap())

    private suspend fun clearQueueIfRoom(queue: QuickQueue, roomCode: String) {
        val entryRef = matchmakingQueueEntryNode(queue, roomCode)
        val queuedAtMs = entryRef.get().await().getValue(Long::class.java)
        if (queuedAtMs != null) removeQueueEntryIfSame(queue, roomCode, queuedAtMs)
        removeLegacyQueueIfSame(queue, roomCode)
    }

    private suspend fun reserveLegacyQueueIfEmpty(queue: QuickQueue, roomCode: String) =
        suspendCancellableCoroutine<String?> { continuation ->
            legacyMatchmakingQueueNode(queue).runTransaction(object : Transaction.Handler {
                override fun doTransaction(currentData: MutableData): Transaction.Result {
                    if (currentData.value == null) currentData.value = roomCode
                    return Transaction.success(currentData)
                }

                override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) {
                    if (!continuation.isActive) return
                    if (error != null) continuation.resumeWithException(error.toException())
                    else continuation.resume(currentData?.getValue(String::class.java))
                }
            }, false)
        }

    private suspend fun removeLegacyQueueIfSame(queue: QuickQueue, roomCode: String) {
        val removed = suspendCancellableCoroutine<Boolean> { continuation ->
            var removedPointer = false
            legacyMatchmakingQueueNode(queue).runTransaction(object : Transaction.Handler {
                override fun doTransaction(currentData: MutableData): Transaction.Result {
                    removedPointer = false
                    val currentCode = currentData.getValue(String::class.java)
                    if (currentCode == roomCode) {
                        currentData.value = null
                        removedPointer = true
                    }
                    return Transaction.success(currentData)
                }

                override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) {
                    if (!continuation.isActive) return
                    // A concurrent update or clock skew may leave the listing protected.
                    when {
                        error?.code == DatabaseError.PERMISSION_DENIED -> continuation.resume(false)
                        error != null -> continuation.resumeWithException(error.toException())
                        else -> continuation.resume(committed && removedPointer)
                    }
                }
            }, false)
        }
        if (!removed) return

        val nextCandidates = matchmakingQueueNode(queue)
            .orderByValue()
            .limitToFirst(MAX_QUEUE_CANDIDATES)
            .get()
            .await()
        for (entry in nextCandidates.children) {
            val nextCode = entry.key?.takeIf { it.matches(ROOM_CODE_REGEX) } ?: continue
            val queuedAtMs = entry.getValue(Long::class.java) ?: 0L
            val room = fetchRoom(nextCode)
            val isFresh = room != null &&
                System.currentTimeMillis() - room.createdAtMs in 0L..PUBLIC_ROOM_MAX_AGE_MS
            if (room != null && isFresh && room.status == RoomStatus.WAITING &&
                queue.accepts(room) && room.seats.size < MAX_SEATS
            ) {
                reserveLegacyQueueIfEmpty(queue, nextCode)
                return
            }
            removeQueueEntryIfSame(queue, nextCode, queuedAtMs)
        }
    }

    private suspend fun removeQueueEntryIfSame(queue: QuickQueue, roomCode: String, queuedAtMs: Long) =
        suspendCancellableCoroutine<Unit> { continuation ->
            matchmakingQueueEntryNode(queue, roomCode).runTransaction(object : Transaction.Handler {
                override fun doTransaction(currentData: MutableData): Transaction.Result {
                    if (currentData.getValue(Long::class.java) == queuedAtMs) currentData.value = null
                    return Transaction.success(currentData)
                }

                override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) {
                    if (!continuation.isActive) return
                    if (error != null && error.code != DatabaseError.PERMISSION_DENIED) continuation.resumeWithException(error.toException())
                    else continuation.resume(Unit)
                }
            }, false)
        }

    private fun OnlineRoom.withJoinedSeat(user: UserProfile, ready: Boolean): OnlineRoom {
        if (seats.any { it.playerId == user.uid }) return this
        check(status == RoomStatus.WAITING) { "This room has already started." }
        check(ready || !quickMode.teams) { "Use Play Online for team matchmaking." }
        val seatIndex = (0 until MAX_SEATS).firstOrNull { index -> seats.none { it.seatIndex == index } }
            ?: error("No seats are available.")
        return copy(seats = seats + OnlineSeat(
            seatIndex = seatIndex,
            playerId = user.uid,
            displayName = user.displayName,
            avatarIcon = user.avatarIcon,
            countryCode = user.countryCode,
            isBot = false,
            isReady = ready,
            isHost = false
        ))
    }

    private fun OnlineSeat.toDatabaseMap(): Map<String, Any> = mapOf(
        "seatIndex" to seatIndex,
        "displayName" to displayName,
        "avatarIcon" to avatarIcon,
        "countryCode" to countryCode,
        "isBot" to isBot,
        "isReady" to isReady,
        "isHost" to isHost
    )

    private fun DataSnapshot.toOnlineRoom(): OnlineRoom? =
        key?.let { value.asStringMap().toOnlineRoom(it) }

    private fun Map<String, Any?>.toOnlineRoom(roomCode: String): OnlineRoom? {
        if (isEmpty()) return null
        val storedVersion = (this["roomSchemaVersion"] as? Number)?.toInt()
        if (storedVersion != ROOM_SCHEMA_VERSION) {
            return null
        }
        val status = runCatching {
            RoomStatus.valueOf(this["status"] as? String ?: return null)
        }.getOrNull() ?: return null
        val seats = this["members"].asStringMap().mapNotNull { (uid, memberValue) ->
            val member = memberValue.asStringMap()
            val seatIndex = (member["seatIndex"] as? Number)?.toInt() ?: return@mapNotNull null
            OnlineSeat(
                seatIndex = seatIndex,
                playerId = uid,
                displayName = member["displayName"] as? String ?: "",
                avatarIcon = member["avatarIcon"] as? String ?: "♠",
                countryCode = member["countryCode"] as? String ?: "",
                isBot = member["isBot"] as? Boolean ?: false,
                isReady = member["isReady"] as? Boolean ?: false,
                isHost = member["isHost"] as? Boolean ?: false
            )
        }.sortedBy { it.seatIndex }
        return OnlineRoom(
            roomCode = roomCode,
            hostId = this["hostUid"] as? String ?: "",
            totalRounds = (this["totalRounds"] as? Number)?.toInt() ?: 3,
            quickMode = (this["quickMode"] as? String)?.let { QuickMode.valueOf(it) } ?: QuickMode.INDIVIDUAL,
            isPublicMatchmaking = this["isPublicMatchmaking"] as? Boolean ?: false,
            status = status,
            seats = seats,
            createdAtMs = (this["createdAtMs"] as? Number)?.toLong() ?: 0L,
            expiresAtMs = (this["expiresAtMs"] as? Number)?.toLong() ?: 0L
        )
    }

    private fun Any?.asStringMap(): Map<String, Any?> =
        (this as? Map<*, *>)?.entries?.mapNotNull { (key, value) ->
            (key as? String)?.let { it to value }
        }?.toMap().orEmpty()

    private fun MatchState.toDatabaseGame(): Map<String, Any?> =
        (json.encodeToJsonElement(this) as JsonObject).mapValues { (_, value) -> value.toFirebaseValue() }
            .plus("schemaVersion" to GAME_STATE_SCHEMA_VERSION)

    private fun JsonElement.toFirebaseValue(): Any? = when (this) {
        JsonNull -> null
        is JsonObject -> mapNotNull { (key, value) -> value.toFirebaseValue()?.let { key to it } }.toMap()
        is JsonArray -> map { it.toFirebaseValue() }
        is JsonPrimitive -> if (isString) content else booleanOrNull ?: longOrNull ?: doubleOrNull ?: content
    }

    private fun Any?.toJsonElement(): JsonElement = when (this) {
        null -> JsonNull
        is Map<*, *> -> JsonObject(entries.mapNotNull { (key, value) ->
            (key as? String)?.let { it to value.toJsonElement() }
        }.toMap())
        is List<*> -> JsonArray(map { it.toJsonElement() })
        is Boolean -> JsonPrimitive(this)
        is Number -> JsonPrimitive(this)
        else -> JsonPrimitive(toString())
    }

    private fun DataSnapshot.toMatchState(): MatchState? = value.asStringMap().toMatchState()

    private fun Map<String, Any?>.toMatchState(): MatchState? {
        val fields = this
        if (fields.isEmpty() || (fields["schemaVersion"] as? Number)?.toInt() != GAME_STATE_SCHEMA_VERSION) return null
        return runCatching {
            json.decodeFromJsonElement<MatchState>((fields - "schemaVersion").toJsonElement())
        }.getOrNull()
    }

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString {
            repeat(6) {
                append(chars.random())
            }
        }
    }

    private fun missingFirebaseError(): IllegalStateException {
        return if (!FirebaseAvailability.isConfigured(context)) {
            IllegalStateException(
                "Firebase is not configured yet. Add app/google-services.json and enable Auth + Realtime Database in Firebase Console."
            )
        } else {
            IllegalStateException(
                "Realtime Database URL missing in app/google-services.json. Create Realtime Database in Firebase Console and re-download google-services.json."
            )
        }
    }

    private companion object {
        const val MATCHMAKING_NODE = "_matchmaking"
        const val ROOM_SCHEMA_VERSION = 1
        const val GAME_STATE_SCHEMA_VERSION = 1
        const val PUBLIC_ROOM_MAX_AGE_MS = 5 * 60_000L
        const val WAITING_ROOM_TTL_MS = 30 * 60_000L
        const val IN_GAME_ROOM_TTL_MS = 7 * 24 * 60 * 60_000L
        const val FINISHED_ROOM_TTL_MS = 24 * 60 * 60_000L
        const val PRESENCE_HEARTBEAT_MS = 60_000L
        const val MAX_PRESENCE_COUNT = 1_000
        const val MAX_CLEANUP_BATCH = 25
        const val MAX_SEATS = 4
        const val INACTIVITY_REMOVAL_TIMEOUT_MS = 5 * 60_000L
        const val MAX_QUEUE_CANDIDATES = 32
        val ROOM_CODE_REGEX = Regex("^[A-Z0-9]{4,8}$")
    }
}
