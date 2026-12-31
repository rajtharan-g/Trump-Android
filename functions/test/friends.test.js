"use strict";

const { test } = require("node:test");
const assert = require("node:assert/strict");
const { createFriends, usernameOf, transition, checkRoom } = require("../friends");

test("usernames have one canonical spelling and cannot contain path separators", () => {
    assert.equal(usernameOf(" @Ace_01 "), "ace_01");
    for (const name of ["ab", "a/b", "a b", "a".repeat(21), null]) {
        assert.throws(() => usernameOf(name), { code: "invalid-argument" });
    }
});

test("requests require the recipient's acceptance and simultaneous requests converge", () => {
    assert.deepEqual(transition("request", "recent", "recent"), ["outgoing", "incoming"]);
    assert.deepEqual(transition("accept", "incoming", "outgoing"), ["friend", "friend"]);
    assert.deepEqual(transition("request", "incoming", "outgoing"), ["friend", "friend"]);
    assert.throws(() => transition("accept", "outgoing", "incoming"), { code: "failed-precondition" });
    assert.deepEqual(transition("remove", "friend", "friend"), ["recent", "recent"]);
});

test("blocking cancels friendships and unblocking preserves the other player's block", () => {
    assert.deepEqual(transition("block", "friend", "friend"), ["blocked", "hidden"]);
    assert.throws(() => transition("request", "hidden", "blocked"), { code: "failed-precondition" });
    assert.deepEqual(transition("unblock", "blocked", "blocked"), ["hidden", "blocked"]);
});

const room = {
    isPublicMatchmaking: false, status: "WAITING", hostUid: "alice", expiresAtMs: 2000,
    members: { alice: { isHost: true } }
};

test("only a private host can invite to a waiting room with a free seat", () => {
    checkRoom(room, "alice", "bob", 1000);
    for (const patch of [
        { hostUid: "bob" }, { status: "IN_GAME" }, { isPublicMatchmaking: true }, { expiresAtMs: 1000 },
        { members: { ...room.members, a: {}, b: {}, c: {} } }
    ]) {
        assert.throws(() => checkRoom({ ...room, ...patch }, "alice", "bob", 1000), { code: "failed-precondition" });
    }
    assert.throws(() => checkRoom({ ...room, members: { ...room.members, bob: {} } }, "alice", "bob", 1000),
        { code: "already-exists" });
});

test("the callable rejects guests before touching social records", async () => {
    const service = createFriends({ auth: { getUser: async () => ({ providerData: [] }) } });
    await assert.rejects(service.call({}), { code: "unauthenticated" });
    await assert.rejects(service.call({ auth: { uid: "guest" }, data: { action: "search" } }), { code: "unauthenticated" });
});

test("friend lifecycle, recent players and push targeting", { skip: !process.env.FIRESTORE_EMULATOR_HOST }, async t => {
    const { initializeApp, deleteApp } = require("firebase-admin/app");
    const { getFirestore } = require("firebase-admin/firestore");
    const app = initializeApp({ projectId: "demo-trump" });
    t.after(() => deleteApp(app));
    const db = getFirestore(app);
    const sent = [];
    const service = createFriends({
        db,
        auth: { getUser: async uid => ({
            uid, displayName: uid, providerData: uid === "guest" ? [] : [{ providerId: "google.com" }]
        }) },
        database: () => ({ ref: () => ({ get: async () => ({ val: () => room }) }) }),
        messaging: { sendEachForMulticast: async message => {
            sent.push(message);
            return { successCount: 1, responses: [{ success: true }] };
        } },
        now: () => 1000
    });
    const call = (uid, action, fields) => service.call({ auth: { uid }, data: { action, ...fields } });
    const person = (uid, peer) => db.doc("friendAccounts/" + uid + "/people/" + peer);
    await call("alice", "claim", { username: "Ace" });
    await assert.rejects(call("bob", "claim", { username: "ACE" }), { code: "already-exists" });
    assert.deepEqual(await call("bob", "search", { username: "@ACE" }), { uid: "alice", name: "@ace" });
    await service.recordPlayers([{ id: "bob" }, { id: "alice" }, { id: "guest" }, { id: "bot", isBot: true }], 500);
    assert.equal((await person("bob", "alice").get()).get("playedAtMs"), 500);
    assert.equal((await person("bob", "bot").get()).exists, false);
    assert.equal((await person("bob", "guest").get()).exists, false);
    await call("alice", "request", { uid: "bob" });
    assert.equal((await person("bob", "alice").get()).get("state"), "incoming");
    const invite = () => call("alice", "invite", { uid: "bob", roomCode: "ABC123" });
    await assert.rejects(invite(), { code: "permission-denied" });
    await call("bob", "accept", { uid: "alice" });
    await service.recordPlayers([{ id: "bob" }, { id: "alice" }], 600);
    assert.equal((await person("bob", "alice").get()).get("state"), "friend");
    await db.doc("users/bob/devices/live").set({ uid: "bob", fcmToken: "live" });
    await db.doc("users/bob/devices/muted").set({ uid: "bob", fcmToken: "muted", friendInvitesEnabled: false });
    assert.deepEqual(await invite(), { pushed: true });
    assert.deepEqual(sent[0].tokens, ["live"]);
    assert.equal(sent[0].data.roomCode, "ABC123");
    assert.equal(sent[0].data.recipientUid, "bob");
    assert.equal((await person("bob", "alice").get()).get("inviteCode"), "ABC123");
    await assert.rejects(invite(), { code: "resource-exhausted" });
    await call("bob", "block", { uid: "alice" });
    await assert.rejects(invite(), { code: "permission-denied" });
    assert.equal((await person("bob", "alice").get()).get("inviteCode"), undefined);
    await service.removeAccount("alice");
    assert.equal((await person("bob", "alice").get()).exists, false);
    assert.equal((await db.doc("friendUsernames/ace").get()).exists, false);
    await db.recursiveDelete(db.doc("users/bob"));
});
