"use strict";

const { HttpsError } = require("firebase-functions/v2/https");
const { warn } = require("firebase-functions/logger");

const usernamePattern = /^[a-z0-9_]{3,20}$/;
const inviteLifetimeMs = 10 * 60 * 1000;
const recentLimit = 30;

function usernameOf(value) {
    const name = typeof value === "string" ? value.trim().replace(/^@/, "").toLowerCase() : "";
    if (!usernamePattern.test(name)) {
        throw new HttpsError("invalid-argument", "Use 3–20 letters, numbers or underscores.");
    }
    return name;
}

function linked(user) {
    return user && !user.disabled && user.providerData.some(
        provider => ["google.com", "playgames.google.com"].includes(provider.providerId)
    );
}

function validUid(value) {
    return typeof value === "string" && value.length > 0 && value.length <= 128 &&
        !value.includes("/") && value !== "." && value !== ".." && !/^__.*__$/.test(value);
}

function displayName(user, profile) {
    return profile?.username ? "@" + profile.username : (user.displayName || "Player").slice(0, 32);
}

// Each side has a private copy. Only this transaction can change a relationship.
function transition(action, mine, theirs) {
    switch (action) {
        case "request":
            if (mine === "incoming" && theirs === "outgoing") return ["friend", "friend"];
            if (mine === "recent" && theirs === "recent") return ["outgoing", "incoming"];
            break;
        case "accept":
            if (mine === "incoming" && theirs === "outgoing") return ["friend", "friend"];
            break;
        case "decline":
            if (mine === "incoming" || mine === "outgoing") return ["recent", "recent"];
            break;
        case "remove":
            if (mine === "friend" && theirs === "friend") return ["recent", "recent"];
            break;
        case "block":
            return ["blocked", theirs === "blocked" ? "blocked" : "hidden"];
        case "unblock":
            if (mine === "blocked") return theirs === "blocked" ? ["hidden", "blocked"] : ["recent", "recent"];
            break;
    }
    throw new HttpsError("failed-precondition", "This friendship changed. Check your list and try again.");
}

function checkRoom(room, uid, target, now) {
    if (!room || room.isPublicMatchmaking !== false || room.status !== "WAITING" ||
        !Number.isFinite(room.expiresAtMs) || room.expiresAtMs <= now || room.game || room.hostUid !== uid ||
        !room.members?.[uid]?.isHost) {
        throw new HttpsError("failed-precondition", "This private room is no longer available.");
    }
    if (room.members[target]) throw new HttpsError("already-exists", "Your friend is already at the table.");
    if (Object.keys(room.members).length >= 4) throw new HttpsError("failed-precondition", "The table is full.");
}

function createFriends({ db, auth, database, messaging, now = Date.now }) {
    const account = uid => db.collection("friendAccounts").doc(uid);
    const person = (uid, other) => account(uid).collection("people").doc(other);
    const handle = name => db.collection("friendUsernames").doc(name);

    async function userFor(uid) {
        try {
            const user = await auth.getUser(uid);
            return linked(user) ? user : null;
        } catch (error) {
            if (error.code === "auth/user-not-found") return null;
            throw error;
        }
    }

    async function claim(uid, name) {
        return db.runTransaction(async tx => {
            const [profile, reserved] = await tx.getAll(account(uid), handle(name));
            if (profile.get("username") === name) return { username: name };
            if (profile.get("username")) throw new HttpsError("failed-precondition", "You already have a username.");
            if (reserved.exists) throw new HttpsError("already-exists", "That username is taken.");
            tx.create(handle(name), { uid });
            tx.set(account(uid), { username: name }, { merge: true });
            return { username: name };
        });
    }

    async function change(user, other, action) {
        const uid = user.uid;
        const own = person(uid, other.uid);
        const peer = person(other.uid, uid);
        await db.runTransaction(async tx => {
            const [mine, theirs, profile, otherProfile] = await tx.getAll(own, peer, account(uid), account(other.uid));
            const [myState, theirState] = transition(action, mine.get("state") || "recent", theirs.get("state") || "recent");
            for (const [ref, previous, state, name] of [
                [own, mine, myState, displayName(other, otherProfile.data())],
                [peer, theirs, theirState, displayName(user, profile.data())]
            ]) {
                if (state === "recent" && !previous.get("playedAtMs")) {
                    tx.delete(ref);
                } else {
                    tx.set(ref, { name, state, playedAtMs: previous.get("playedAtMs") || 0 });
                }
            }
        });
        return {};
    }

    async function invite(user, other, code) {
        if (typeof code !== "string" || !/^[A-Z0-9]{6}$/.test(code)) {
            throw new HttpsError("invalid-argument", "Invalid room code.");
        }
        const uid = user.uid;
        const room = (await database().ref("rooms/" + code).get()).val();
        const time = now();
        checkRoom(room, uid, other.uid, time);
        const until = Math.min(time + inviteLifetimeMs, room.expiresAtMs);
        const recipient = person(other.uid, uid);
        const sender = await db.runTransaction(async tx => {
            const [mine, theirs, profile] = await tx.getAll(person(uid, other.uid), recipient, account(uid));
            if (mine.get("state") !== "friend" || theirs.get("state") !== "friend") {
                throw new HttpsError("permission-denied", "Only friends can receive invitations.");
            }
            if (theirs.get("invitedAtMs") > time - 30000) {
                throw new HttpsError("resource-exhausted", "Wait 30 seconds before inviting this friend again.");
            }
            const name = displayName(user, profile.data());
            tx.update(recipient, { name, inviteCode: code, invitedAtMs: time, inviteUntilMs: until });
            return name;
        });

        // The invitation stays available in Friends even if the device is offline or muted.
        try {
            const devices = await db.collection("users").doc(other.uid).collection("devices").get();
            const active = devices.docs.filter(doc => doc.get("uid") === other.uid &&
                doc.get("fcmToken") === doc.id && doc.get("friendInvitesEnabled") !== false);
            if (!active.length) return { pushed: false };
            const result = await messaging.sendEachForMulticast({
                tokens: active.map(doc => doc.id),
                data: {
                    type: "friend_invite", recipientUid: other.uid, sender, roomCode: code,
                    expiresAtMs: String(until), inviteId: uid + ":" + time
                },
                android: { priority: "high", ttl: until - time }
            });
            const cleanup = await Promise.allSettled(result.responses.map((response, index) => {
                if (response.error?.code === "messaging/registration-token-not-registered") {
                    return active[index].ref.delete({ lastUpdateTime: active[index].updateTime });
                }
            }));
            if (cleanup.some(item => item.status === "rejected")) warn("Stale device cleanup failed");
            return { pushed: result.successCount > 0 };
        } catch (error) {
            warn("Friend push delivery failed", { code: error.code });
            return { pushed: false };
        }
    }

    async function call(request) {
        const uid = request.auth?.uid;
        const user = uid && await userFor(uid);
        if (!user) throw new HttpsError("unauthenticated", "Link your account to use Friends.");
        const data = request.data || {};
        const action = data.action;
        if (action === "claim") return claim(uid, usernameOf(data.username));
        if (action === "search") {
            const name = usernameOf(data.username);
            const target = (await handle(name).get()).get("uid");
            if (target && target !== uid && await userFor(target)) {
                const entry = await person(uid, target).get();
                if (!["blocked", "hidden"].includes(entry.get("state"))) return { uid: target, name: "@" + name };
            }
            throw new HttpsError("not-found", "No player found with that username.");
        }
        const target = data.uid;
        if (!validUid(target) || target === uid) {
            throw new HttpsError("invalid-argument", "Choose another player.");
        }
        const other = await userFor(target);
        if (!other) throw new HttpsError("not-found", "This player is unavailable.");
        if (action === "invite") return invite(user, other, data.roomCode);
        return change(user, other, action);
    }

    async function recordPlayers(players, time) {
        const seats = Object.values(players || {});
        if (seats.length > 4 || !Number.isFinite(time)) return;
        const humans = seats.filter(p => validUid(p?.id) && !p.isBot && !p.isKickedForInactivity);
        const ids = [...new Set(humans.map(p => p.id))];
        const users = (await Promise.all(ids.map(userFor))).filter(Boolean);
        if (users.length < 2) return;
        await db.runTransaction(async tx => {
            const profiles = await tx.getAll(...users.map(user => account(user.uid)));
            const pairs = users.flatMap(user => users.filter(other => other.uid !== user.uid)
                .map(other => ({ ref: person(user.uid, other.uid), other })));
            const entries = await tx.getAll(...pairs.map(pair => pair.ref));
            pairs.forEach(({ ref, other }, index) => {
                const old = entries[index];
                if (["blocked", "hidden"].includes(old.get("state")) || old.get("playedAtMs") >= time) return;
                const profile = profiles.find(doc => doc.id === other.uid);
                tx.set(ref, {
                    state: old.get("state") || "recent", name: displayName(other, profile.data()), playedAtMs: time
                }, { merge: true });
            });
        });
        // Keep the newest players while preserving invitations, requests and blocks.
        await Promise.all(users.map(async user => {
            const recent = await account(user.uid).collection("people").orderBy("playedAtMs", "desc")
                .offset(recentLimit).get();
            const stale = recent.docs.filter(doc => doc.get("state") === "recent");
            await Promise.all(stale.map(doc => db.runTransaction(async tx => {
                const current = await tx.get(doc.ref);
                if (current.get("state") === "recent" && current.get("playedAtMs") === doc.get("playedAtMs")) {
                    tx.delete(doc.ref);
                }
            })));
        }));
    }

    async function removeAccount(uid) {
        const profile = await account(uid).get();
        const people = await account(uid).collection("people").get();
        await Promise.all(people.docs.map(doc => person(doc.id, uid).delete()));
        if (profile.get("username")) await handle(profile.get("username")).delete();
        await db.recursiveDelete(account(uid));
    }

    return { call, recordPlayers, removeAccount };
}

module.exports = { createFriends, usernameOf, transition, checkRoom };
