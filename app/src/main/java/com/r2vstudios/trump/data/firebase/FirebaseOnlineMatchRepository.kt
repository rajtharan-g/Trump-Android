package com.r2vstudios.trump.data.firebase

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import com.r2vstudios.trump.domain.engine.RuleEngine
import com.r2vstudios.trump.domain.model.BotDifficulty
import com.r2vstudios.trump.domain.model.Card
import com.r2vstudios.trump.domain.model.GameMode
import com.r2vstudios.trump.domain.model.MatchConfig
import com.r2vstudios.trump.domain.model.MatchState
import com.r2vstudios.trump.domain.model.OnlineRoom
import com.r2vstudios.trump.domain.model.OnlineSeat
import com.r2vstudios.trump.domain.model.Player
import com.r2vstudios.trump.domain.model.RoomStatus
import com.r2vstudios.trump.domain.model.TableEmote
import com.r2vstudios.trump.domain.model.UserProfile
import com.r2vstudios.trump.domain.repository.OnlineMatchRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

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

    private fun matchmakingQueueNode(totalRounds: Int) =
        dbRef().child("rooms").child(MATCHMAKING_NODE).child("openRoomCode_$totalRounds")

    override suspend fun findOrJoinQuickMatch(user: UserProfile, totalRounds: Int): Result<OnlineRoom> {
        if (!isOnlineBackendAvailable) {
            return Result.failure(missingFirebaseError())
        }
        val normalizedRounds = if (totalRounds == 5) 5 else 3
        return runCatching {
            val queueNode = matchmakingQueueNode(normalizedRounds)
            val openCode = queueNode.get().await().getValue(String::class.java)
            if (!openCode.isNullOrBlank()) {
                val existing = fetchRoom(openCode)
                val isFresh = existing != null &&
                    (System.currentTimeMillis() - existing.createdAtMs) < PUBLIC_ROOM_MAX_AGE_MS
                if (existing != null &&
                    isFresh &&
                    existing.status == RoomStatus.WAITING &&
                    existing.totalRounds == normalizedRounds &&
                    existing.seats.size < 4
                ) {
                    if (existing.seats.any { it.playerId == user.uid }) {
                        return@runCatching existing
                    }
                    val nextSeat = (0..3).first { idx -> existing.seats.none { it.seatIndex == idx } }
                    val updated = existing.copy(
                        seats = existing.seats + OnlineSeat(
                            seatIndex = nextSeat,
                            playerId = user.uid,
                            displayName = user.displayName,
                            avatarIcon = user.avatarIcon,
                            countryCode = user.countryCode,
                            isBot = false,
                            isReady = true,
                            isHost = false
                        )
                    )
                    roomNode(existing.roomCode).child("roomJson").setValue(json.encodeToString(updated)).await()
                    if (updated.seats.size >= 4) {
                        queueNode.removeValue().await()
                    }
                    return@runCatching updated
                }
            }

            // No open public room available — create a fresh public room for others to join
            val newCode = generateRoomCode()
            val newRoom = OnlineRoom(
                roomCode = newCode,
                hostId = user.uid,
                totalRounds = normalizedRounds,
                isPublicMatchmaking = true,
                status = RoomStatus.WAITING,
                seats = listOf(
                    OnlineSeat(
                        seatIndex = 0,
                        playerId = user.uid,
                        displayName = user.displayName,
                        avatarIcon = user.avatarIcon,
                        countryCode = user.countryCode,
                        isBot = false,
                        isReady = true,
                        isHost = true
                    )
                ),
                createdAtMs = System.currentTimeMillis()
            )
            roomNode(newCode).child("roomJson").setValue(json.encodeToString(newRoom)).await()
            queueNode.setValue(newCode).await()
            newRoom
        }
    }

    override suspend fun createRoom(host: UserProfile, totalRounds: Int): Result<OnlineRoom> {
        if (!isOnlineBackendAvailable) {
            return Result.failure(missingFirebaseError())
        }
        return runCatching {
            val code = generateRoomCode()
            val room = OnlineRoom(
                roomCode = code,
                hostId = host.uid,
                totalRounds = totalRounds.coerceIn(1, 10),
                isPublicMatchmaking = false,
                status = RoomStatus.WAITING,
                seats = listOf(
                    OnlineSeat(
                        seatIndex = 0,
                        playerId = host.uid,
                        displayName = host.displayName,
                        avatarIcon = host.avatarIcon,
                        countryCode = host.countryCode,
                        isBot = false,
                        isReady = true,
                        isHost = true
                    )
                ),
                createdAtMs = System.currentTimeMillis()
            )
            roomNode(code).child("roomJson").setValue(json.encodeToString(room)).await()
            room
        }
    }

    override suspend fun joinRoom(roomCode: String, user: UserProfile): Result<OnlineRoom> {
        if (!isOnlineBackendAvailable) {
            return Result.failure(missingFirebaseError())
        }
        return runCatching {
            val cleanCode = roomCode.trim().uppercase()
            require(cleanCode.length >= 4) { "Enter a valid room code." }

            val room = fetchRoom(cleanCode) ?: error("Room $cleanCode not found.")
            if (room.seats.any { it.playerId == user.uid }) {
                return@runCatching room
            }
            require(room.status == RoomStatus.WAITING) { "Match already started in room $cleanCode." }
            require(room.seats.size < 4) { "Room $cleanCode is full (4/4 players)." }

            val nextSeatIndex = (0..3).first { idx -> room.seats.none { it.seatIndex == idx } }
            val updatedRoom = room.copy(
                seats = room.seats + OnlineSeat(
                    seatIndex = nextSeatIndex,
                    playerId = user.uid,
                    displayName = user.displayName,
                    avatarIcon = user.avatarIcon,
                    countryCode = user.countryCode,
                    isBot = false,
                    isReady = false,
                    isHost = false
                )
            )
            roomNode(cleanCode).child("roomJson").setValue(json.encodeToString(updatedRoom)).await()
            updatedRoom
        }
    }

    override suspend fun toggleReady(roomCode: String, playerId: String, ready: Boolean): Result<Unit> {
        if (!isOnlineBackendAvailable) return Result.failure(missingFirebaseError())
        return runCatching {
            val room = fetchRoom(roomCode) ?: error("Room not found.")
            val updated = room.copy(
                seats = room.seats.map { seat ->
                    if (seat.playerId == playerId) seat.copy(isReady = ready) else seat
                }
            )
            roomNode(roomCode).child("roomJson").setValue(json.encodeToString(updated)).await()
        }
    }

    override suspend fun fillEmptySeatsWithBotsAndStart(roomCode: String): Result<MatchState> {
        if (!isOnlineBackendAvailable) return Result.failure(missingFirebaseError())
        return runCatching {
            val room = fetchRoom(roomCode) ?: error("Room not found.")
            if (room.isPublicMatchmaking) {
                val queueNode = matchmakingQueueNode(room.totalRounds)
                val queued = queueNode.get().await().getValue(String::class.java)
                if (queued == room.roomCode) {
                    queueNode.removeValue().await()
                }
            }

            val botNames = listOf("Aria (Bot)", "Vikram (Bot)", "Nova (Bot)", "Kai (Bot)")
            var botCounter = 0

            val fullSeats = (0..3).map { idx ->
                room.seats.firstOrNull { it.seatIndex == idx }
                    ?: OnlineSeat(
                        seatIndex = idx,
                        playerId = "bot_seat_$idx",
                        displayName = botNames[botCounter++],
                        isBot = true,
                        isReady = true,
                        isHost = false
                    )
            }

            val players = fullSeats.map { seat ->
                Player(
                    id = seat.playerId,
                    name = seat.displayName,
                    seatIndex = seat.seatIndex,
                    isBot = seat.isBot,
                    botDifficulty = BotDifficulty.MEDIUM,
                    isLocalHuman = !seat.isBot,
                    avatarIcon = seat.avatarIcon,
                    countryCode = seat.countryCode
                )
            }

            val config = MatchConfig(
                mode = GameMode.ONLINE_MULTIPLAYER,
                totalRounds = room.totalRounds,
                botDifficulty = BotDifficulty.MEDIUM,
                onlineRoomCode = room.roomCode,
                localPlayerId = room.hostId
            )

            val initialMatch = RuleEngine.createNewMatch(
                config = config,
                players = players
            )

            val startedRoom = room.copy(
                status = RoomStatus.IN_GAME,
                seats = fullSeats
            )

            val ref = roomNode(room.roomCode)
            ref.child("roomJson").setValue(json.encodeToString(startedRoom)).await()
            ref.child("matchJson").setValue(json.encodeToString(initialMatch)).await()
            initialMatch
        }
    }

    override suspend fun leaveRoom(roomCode: String, playerId: String) {
        if (!isOnlineBackendAvailable) return
        runCatching {
            val room = fetchRoom(roomCode) ?: return
            val remaining = room.seats.filterNot { it.playerId == playerId || it.isBot }
            if (remaining.isEmpty()) {
                if (room.isPublicMatchmaking) {
                    val queueNode = matchmakingQueueNode(room.totalRounds)
                    val queued = queueNode.get().await().getValue(String::class.java)
                    if (queued == room.roomCode) {
                        queueNode.removeValue().await()
                    }
                }
                roomNode(roomCode).removeValue().await()
            } else {
                val nextHostId = if (room.hostId == playerId) remaining.first().playerId else room.hostId
                val updatedSeats = room.seats
                    .filterNot { it.playerId == playerId }
                    .map { it.copy(isHost = it.playerId == nextHostId) }
                val updated = room.copy(
                    hostId = nextHostId,
                    seats = updatedSeats
                )
                roomNode(roomCode).child("roomJson").setValue(json.encodeToString(updated)).await()

                if (room.status == RoomStatus.IN_GAME) {
                    updateMatchState(roomCode) { current ->
                        if (current.phase == com.r2vstudios.trump.domain.model.GamePhase.MATCH_OVER) {
                            current
                        } else {
                            current.copy(
                                players = current.players.map { p ->
                                    if (p.id == playerId && !p.isBot) {
                                        p.copy(
                                            isBot = true,
                                            isLocalHuman = false,
                                            isAutoBot = false,
                                            name = if (p.name.endsWith(" (Bot)")) p.name else "${p.name} (Bot)"
                                        )
                                    } else {
                                        p
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun observeRoom(roomCode: String): Flow<OnlineRoom?> {
        if (!isOnlineBackendAvailable) return flowOf(null)
        return callbackFlow {
            val ref = roomNode(roomCode).child("roomJson")
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val raw = snapshot.getValue(String::class.java)
                    val parsed = raw?.let { runCatching { json.decodeFromString<OnlineRoom>(it) }.getOrNull() }
                    trySend(parsed)
                }

                override fun onCancelled(error: DatabaseError) {
                    close(error.toException())
                }
            }
            ref.addValueEventListener(listener)
            awaitClose { ref.removeEventListener(listener) }
        }
    }

    override fun observeMatchState(roomCode: String): Flow<MatchState?> {
        if (!isOnlineBackendAvailable) return flowOf(null)
        return callbackFlow {
            val ref = roomNode(roomCode).child("matchJson")
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val raw = snapshot.getValue(String::class.java)
                    val parsed = raw?.let { runCatching { json.decodeFromString<MatchState>(it) }.getOrNull() }
                    trySend(parsed)
                }

                override fun onCancelled(error: DatabaseError) {
                    close(error.toException())
                }
            }
            ref.addValueEventListener(listener)
            awaitClose { ref.removeEventListener(listener) }
        }
    }

    override fun observeOnlinePlayersCount(uid: String?): Flow<Int> {
        if (!isOnlineBackendAvailable || FirebaseAuth.getInstance().currentUser == null) {
            return flowOf(0)
        }
        return callbackFlow {
            val presenceRoot = dbRef().child("rooms").child(PRESENCE_NODE)
            val myPresenceRef = uid?.takeIf { it.isNotBlank() && !it.startsWith("local_") }?.let {
                presenceRoot.child(it)
            }
            myPresenceRef?.let { ref ->
                ref.onDisconnect().removeValue()
                ref.setValue(ServerValue.TIMESTAMP)
            }

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val count = snapshot.childrenCount.toInt()
                        .coerceAtLeast(if (myPresenceRef != null) 1 else 0)
                    trySend(count)
                }

                override fun onCancelled(error: DatabaseError) {
                    trySend(0)
                }
            }
            presenceRoot.addValueEventListener(listener)
            awaitClose {
                presenceRoot.removeEventListener(listener)
                myPresenceRef?.removeValue()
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
            if (isAway) {
                awayRef.setValue(true).await()
            } else {
                awayRef.onDisconnect().setValue(true)
                awayRef.setValue(false).await()
            }
        }
    }

    override suspend fun reclaimOnlineSeat(roomCode: String, playerId: String): Result<Unit> {
        setPlayerAwayStatus(roomCode, playerId, isAway = false)
        return updateMatchState(roomCode) { current ->
            val target = current.playerById(playerId) ?: return@updateMatchState current
            if (target.isKickedForInactivity) {
                error("Removed from table after missing $MAX_CONSECUTIVE_AUTO_TURNS consecutive turns.")
            }
            if (!target.isAutoBot && target.consecutiveAutoTurns == 0) {
                return@updateMatchState current
            }
            current.copy(
                players = current.players.map { p ->
                    if (p.id == playerId) {
                        p.copy(isAutoBot = false, consecutiveAutoTurns = 0)
                    } else {
                        p
                    }
                }
            )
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
            if (nextMissCount >= MAX_CONSECUTIVE_AUTO_TURNS) {
                target.copy(
                    isBot = true,
                    isLocalHuman = false,
                    isAutoBot = false,
                    consecutiveAutoTurns = nextMissCount,
                    isKickedForInactivity = true,
                    name = if (target.name.endsWith(" (Bot)")) target.name else "${target.name} (Bot)"
                )
            } else {
                target.copy(
                    isAutoBot = true,
                    consecutiveAutoTurns = nextMissCount
                )
            }
        } else {
            if (!target.isAutoBot && target.consecutiveAutoTurns == 0) return state
            target.copy(
                isAutoBot = false,
                consecutiveAutoTurns = 0
            )
        }

        return state.copy(
            players = state.players.map { if (it.id == playerId) updatedPlayer else it }
        )
    }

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
            roomNode(roomCode).child("emoteJson").setValue(json.encodeToString(emote)).await()
            Unit
        }
    }

    override fun observeTableEmote(roomCode: String): Flow<TableEmote?> {
        if (!isOnlineBackendAvailable) return flowOf(null)
        return callbackFlow {
            val ref = roomNode(roomCode).child("emoteJson")
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val raw = snapshot.getValue(String::class.java)
                    val parsed = raw?.let { runCatching { json.decodeFromString<TableEmote>(it) }.getOrNull() }
                    trySend(parsed)
                }

                override fun onCancelled(error: DatabaseError) {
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
            val ref = roomNode(roomCode).child("matchJson")
            val raw = ref.get().await().getValue(String::class.java)
                ?: error("Online match state missing.")
            val current = json.decodeFromString<MatchState>(raw)
            val next = transform(current)
            ref.setValue(json.encodeToString(next)).await()
        }
    }

    private suspend fun fetchRoom(roomCode: String): OnlineRoom? {
        val raw = roomNode(roomCode).child("roomJson").get().await().getValue(String::class.java)
            ?: return null
        return runCatching { json.decodeFromString<OnlineRoom>(raw) }.getOrNull()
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
        const val PRESENCE_NODE = "_presence"
        const val PUBLIC_ROOM_MAX_AGE_MS = 5 * 60_000L
        const val MAX_CONSECUTIVE_AUTO_TURNS = 3
    }
}
