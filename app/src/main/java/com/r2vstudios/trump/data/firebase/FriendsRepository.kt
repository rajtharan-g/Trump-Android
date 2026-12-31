package com.r2vstudios.trump.data.firebase

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.r2vstudios.trump.R
import com.r2vstudios.trump.domain.model.MatchState
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.tasks.await

internal enum class FriendState { RECENT, INCOMING, OUTGOING, FRIEND, BLOCKED, HIDDEN }
internal enum class FriendAction { REQUEST, ACCEPT, DECLINE, REMOVE, BLOCK, UNBLOCK }

internal data class FriendPlayer(
    val uid: String,
    val name: String,
    val state: FriendState = FriendState.RECENT,
    val playedAtMs: Long = 0,
    val inviteCode: String? = null,
    val inviteUntilMs: Long = 0
) {
    fun hasInvite(now: Long) = state == FriendState.FRIEND && inviteCode != null && inviteUntilMs > now
}

internal data class FriendList(val username: String?, val players: List<FriendPlayer>)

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

    private fun DocumentSnapshot.toPlayer(): FriendPlayer? {
        val state = FriendState.entries.firstOrNull { it.name.lowercase() == getString("state") } ?: return null
        val invited = getTimestamp("invitedAt")?.toDate()?.time
        return FriendPlayer(
            uid = id,
            name = getString("name") ?: return null,
            state = state,
            inviteCode = getString("inviteCode"),
            inviteUntilMs = invited?.plus(10 * 60_000L) ?: 0L
        )
    }

    private fun normalized(input: String): String {
        check(FirebaseAuth.getInstance().currentUser?.uid == uid)
        val name = input.trim().removePrefix("@").lowercase()
        if (!name.matches(Regex("[a-z0-9_]{3,20}"))) throw FriendException(R.string.friends_invalid_username)
        return name
    }

    suspend fun claim(username: String) {
        val name = normalized(username)
        val handle = usernames.document(name)
        db.runTransaction { tx ->
            val existing = tx.get(account).getString("username")
            if (existing == name) return@runTransaction
            if (existing != null) throw FriendException(R.string.friends_changed)
            if (tx.get(handle).exists()) throw FriendException(R.string.friends_taken)
            tx.set(account, mapOf("username" to name))
            tx.set(handle, mapOf("uid" to uid))
        }.await()
    }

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
