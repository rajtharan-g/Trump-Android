package com.r2vstudios.trump.data.firebase

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.r2vstudios.trump.R
import com.r2vstudios.trump.domain.model.MatchState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.text.Normalizer
import kotlin.random.Random

internal const val INVITE_TTL_MS = 10 * 60_000L

internal enum class FriendState { RECENT, INCOMING, OUTGOING, FRIEND, BLOCKED, HIDDEN }
internal enum class FriendAction { REQUEST, ACCEPT, DECLINE, REMOVE, BLOCK, UNBLOCK }

/** What a friend already shows on the public leaderboard. [countryCode] is empty unless they share it. */
internal data class FriendProfile(val name: String?, val countryCode: String)

internal fun friendProfile(displayName: String?, countryCode: String?): FriendProfile {
    val name = displayName?.replace(Regex("\\s+"), " ")?.trim()?.take(40)
        ?.takeIf { it.isNotEmpty() && '@' !in it && !it.equals("Player", ignoreCase = true) }
    return FriendProfile(name, countryCode.orEmpty())
}

internal data class FriendPlayer(
    val uid: String,
    val name: String,
    val state: FriendState = FriendState.RECENT,
    val playedAtMs: Long = 0,
    val inviteCode: String? = null,
    val inviteUntilMs: Long = 0,
    val profile: FriendProfile? = null
) {
    /** A friend's player name, or the username when there is none. */
    val displayName: String get() = profile?.name ?: name

    fun hasInvite(now: Long) = state == FriendState.FRIEND && inviteCode != null && inviteUntilMs > now
}

internal data class FriendList(val username: String?, val players: List<FriendPlayer>)

/** Confirmed friends for display, with online friends first. */
internal fun List<FriendPlayer>.friendsOnlineFirst(online: Set<String>): List<FriendPlayer> =
    filter { it.state == FriendState.FRIEND }
        .sortedWith(compareBy({ it.uid !in online }, { it.displayName.removePrefix("@").lowercase() }))

/** Builds a username from the public player name, never the email. [digits] makes a taken name unique. */
internal fun defaultUsername(playerName: String, digits: Int? = null): String {
    val plain = Normalizer.normalize(playerName.substringBefore('@'), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").lowercase()
        .replace(Regex("[^a-z0-9]+"), "_").trim('_')
    val base = plain.takeIf { it.length >= 3 && '@' !in playerName } ?: "player"
    return if (digits == null) base.take(20).trim('_') else base.take(15).trim('_') + "_" + digits
}

internal class FriendException(val label: Int) : Exception()

internal fun Throwable.friendError(): Int = when {
    this is FriendException -> label
    this is FirebaseFirestoreException && code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
        R.string.friends_changed
    else -> R.string.friends_failed
}

internal class FriendsRepository(private val uid: String) {
    private val db = FirebaseFirestore.getInstance()
    private val accounts = db.collection("friendAccounts")
    private val usernames = db.collection("friendUsernames")
    private val account = accounts.document(uid)
    private val people = account.collection("people")
    private val recent = account.collection("recent")

    fun observePeople(): Flow<List<FriendPlayer>> = callbackFlow {
        val listener = people.addSnapshotListener { snapshot, error ->
            if (error != null) close(error)
            else trySend(snapshot?.documents.orEmpty().mapNotNull { it.toPlayer() })
        }
        awaitClose { listener.remove() }
    }

    fun observe(): Flow<FriendList> {
        val username = callbackFlow {
            val listener = account.addSnapshotListener { snapshot, error ->
                if (error != null) close(error) else trySend(snapshot?.getString("username"))
            }
            awaitClose { listener.remove() }
        }
        val recentlyPlayed = callbackFlow {
            val listener = recent.orderBy("playedAt", Query.Direction.DESCENDING).limit(30)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) close(error)
                    else trySend(snapshot?.documents.orEmpty().mapNotNull { doc ->
                        val name = doc.getString("name") ?: return@mapNotNull null
                        FriendPlayer(doc.id, name, playedAtMs = doc.getTimestamp("playedAt")?.toDate()?.time ?: 0)
                    })
                }
            awaitClose { listener.remove() }
        }
        return combine(username, observePeople(), recentlyPlayed) { handle, links, played ->
            val byId = links.associateBy { it.uid }.toMutableMap()
            for (player in played) {
                byId[player.uid] = byId[player.uid]?.copy(playedAtMs = player.playedAtMs) ?: player
            }
            FriendList(handle, byId.values.filter { it.state != FriendState.HIDDEN })
        }
    }

    /** Emits which of [uids] have the app open. Friends show as offline if presence can't be read. */
    fun observeOnline(uids: Set<String>): Flow<Set<String>> {
        if (uids.isEmpty()) return flowOf(emptySet())
        val root = FirebaseDatabase.getInstance().reference.child("rooms").child(PRESENCE_NODE)
        val each = uids.map { friend ->
            callbackFlow {
                val ref = root.child(friend)
                val listener = object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        val seen = snapshot.getValue(Long::class.java) ?: 0L
                        trySend(friend.takeIf { seen >= System.currentTimeMillis() - STALE_PRESENCE_TTL_MS })
                    }

                    override fun onCancelled(error: DatabaseError) {
                        trySend(null)
                    }
                }
                ref.addValueEventListener(listener)
                awaitClose { ref.removeEventListener(listener) }
            }.onStart { emit(null) }
        }
        return combine(each) { it.filterNotNull().toSet() }
    }

    /** Loads names and countries from the leaderboard. Friends who have never saved a score are left out. */
    suspend fun profiles(uids: Set<String>): Map<String, FriendProfile> =
        uids.chunked(30).flatMap { chunk ->
            db.collection("leaderboard").whereIn(FieldPath.documentId(), chunk).get().await().documents
        }.associate { it.id to friendProfile(it.getString("displayName"), it.getString("countryCode")) }

    /** The friend's player name for an invite, or their username if the name can't be loaded quickly. */
    suspend fun inviteSender(friend: FriendPlayer): String = try {
        withTimeoutOrNull(1_500) { profiles(setOf(friend.uid))[friend.uid]?.name } ?: friend.name
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        friend.name
    }

    private fun DocumentSnapshot.toPlayer(): FriendPlayer? {
        val state = FriendState.entries.firstOrNull { it.name.lowercase() == getString("state") } ?: return null
        val invited = getTimestamp("invitedAt")?.toDate()?.time
        return FriendPlayer(
            uid = id,
            name = getString("name") ?: return null,
            state = state,
            inviteCode = getString("inviteCode"),
            inviteUntilMs = invited?.plus(INVITE_TTL_MS) ?: 0L
        )
    }

    private fun normalized(input: String): String {
        check(FirebaseAuth.getInstance().currentUser?.uid == uid)
        val name = input.trim().removePrefix("@").lowercase()
        if (!name.matches(Regex("[a-z0-9_]{3,20}"))) throw FriendException(R.string.friends_invalid_username)
        return name
    }

    /** Gives a linked player a searchable username if they don't have one yet. */
    suspend fun ensureUsername(playerName: String) {
        if (account.get(Source.SERVER).await().getString("username") != null) return
        val generic = defaultUsername(playerName) == "player"
        repeat(5) { attempt ->
            val digits = if (attempt == 0 && !generic) null else Random.nextInt(1000, 10_000)
            try {
                claim(defaultUsername(playerName, digits))
                return
            } catch (error: Exception) {
                if (error.friendLabel() != R.string.friends_taken) throw error
            }
        }
    }

    /** Reserves [username]. A player who already has one keeps it. */
    suspend fun claim(username: String) {
        val name = normalized(username)
        val handle = usernames.document(name)
        db.runTransaction { tx ->
            if (tx.get(account).getString("username") != null) return@runTransaction
            if (tx.get(handle).exists()) throw FriendException(R.string.friends_taken)
            tx.set(account, mapOf("username" to name))
            tx.set(handle, mapOf("uid" to uid))
        }.await()
    }

    private fun Throwable.friendLabel(): Int? =
        generateSequence(this) { it.cause }.filterIsInstance<FriendException>().firstOrNull()?.label

    suspend fun search(username: String): FriendPlayer {
        val name = normalized(username)
        val target = usernames.document(name).get(Source.SERVER).await().getString("uid")
            ?: throw FriendException(R.string.friends_not_found)
        if (target == uid) throw FriendException(R.string.friends_self)
        val link = people.document(target).get(Source.SERVER).await().toPlayer()
        if (link?.state == FriendState.HIDDEN || link?.state == FriendState.BLOCKED) {
            throw FriendException(R.string.friends_not_found)
        }
        return link ?: FriendPlayer(target, "@$name")
    }

    suspend fun change(action: FriendAction, otherUid: String) {
        check(FirebaseAuth.getInstance().currentUser?.uid == uid && otherUid != uid)
        val own = people.document(otherUid)
        val theirs = accounts.document(otherUid).collection("people").document(uid)
        db.runTransaction { tx ->
            val old = tx.get(own).toPlayer()?.state ?: FriendState.RECENT
            val pair = when (action) {
                FriendAction.REQUEST -> when (old) {
                    FriendState.INCOMING -> FriendState.FRIEND to FriendState.FRIEND
                    FriendState.RECENT -> FriendState.OUTGOING to FriendState.INCOMING
                    else -> throw FriendException(R.string.friends_changed)
                }
                FriendAction.ACCEPT -> if (old == FriendState.INCOMING) FriendState.FRIEND to FriendState.FRIEND
                    else throw FriendException(R.string.friends_changed)
                FriendAction.BLOCK -> FriendState.BLOCKED to FriendState.HIDDEN
                FriendAction.UNBLOCK, FriendAction.DECLINE, FriendAction.REMOVE -> null
            }
            if (pair == null) {
                val allowed = when (action) {
                    FriendAction.DECLINE -> old == FriendState.INCOMING || old == FriendState.OUTGOING
                    FriendAction.UNBLOCK -> old == FriendState.BLOCKED
                    else -> old == FriendState.FRIEND
                }
                if (!allowed) throw FriendException(R.string.friends_changed)
                tx.delete(own)
                tx.delete(theirs)
            } else {
                val myName = tx.get(account).getString("username") ?: throw FriendException(R.string.friends_need_username)
                val theirName = tx.get(accounts.document(otherUid)).getString("username")
                    ?: throw FriendException(R.string.friends_not_found)
                tx.set(own, mapOf("name" to "@$theirName", "state" to pair.first.name.lowercase()))
                tx.set(theirs, mapOf("name" to "@$myName", "state" to pair.second.name.lowercase()))
            }
        }.await()
    }

    suspend fun invite(otherUid: String, code: String) {
        check(FirebaseAuth.getInstance().currentUser?.uid == uid && otherUid != uid)
        val target = accounts.document(otherUid).collection("people").document(uid)
        target.update("inviteCode", code, "invitedAt", FieldValue.serverTimestamp()).await()
    }

    suspend fun verifyInvite(sender: String, code: String) {
        val invitation = people.document(sender).get(Source.SERVER).await().toPlayer()
        check(invitation?.inviteCode == code && invitation.hasInvite(System.currentTimeMillis())) {
            "The room invitation expired."
        }
    }

    suspend fun dismissInvite(sender: String, code: String) {
        val ref = people.document(sender)
        db.runTransaction { tx ->
            val current = tx.get(ref)
            if (current.getString("inviteCode") == code) {
                tx.update(ref, "inviteCode", FieldValue.delete(), "invitedAt", FieldValue.delete())
            }
        }.await()
    }

    suspend fun recordRecent(state: MatchState) {
        val others = state.players.filter { it.id != uid && !it.isBot && !it.isKickedForInactivity }
        if (others.isEmpty()) return
        val batch = db.batch()
        var added = 0
        for (player in others) {
            val name = accounts.document(player.id).get(Source.SERVER).await().getString("username") ?: continue
            batch.set(recent.document(player.id), mapOf("name" to "@$name", "playedAt" to FieldValue.serverTimestamp()))
            added++
        }
        if (added == 0) return
        batch.commit().await()
        val old = recent.orderBy("playedAt", Query.Direction.DESCENDING).limit(33).get(Source.SERVER).await().documents.drop(30)
        if (old.isNotEmpty()) {
            val cleanup = db.batch()
            old.forEach { cleanup.delete(it.reference) }
            cleanup.commit().await()
        }
    }

    suspend fun deleteAccount() {
        val username = account.get(Source.SERVER).await().getString("username")
        val links = people.get(Source.SERVER).await().documents
        val history = recent.get(Source.SERVER).await().documents
        val refs = buildList {
            for (doc in links) {
                add(doc.reference)
                add(accounts.document(doc.id).collection("people").document(uid))
            }
            history.forEach { add(it.reference) }
            if (username != null) {
                add(usernames.document(username))
                add(account)
            }
        }
        // Firestore limits each write batch to 500 operations.
        for (chunk in refs.chunked(450)) {
            val batch = db.batch()
            chunk.forEach { batch.delete(it) }
            batch.commit().await()
        }
    }
}
