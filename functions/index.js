"use strict";

const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getDatabase } = require("firebase-admin/database");
const { getFirestore } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");
const { onCall } = require("firebase-functions/v2/https");
const { onValueUpdated } = require("firebase-functions/v2/database");
const { auth } = require("firebase-functions/v1");
const { createFriends } = require("./friends");

initializeApp();
const region = "asia-southeast1";
const friends = createFriends({
    db: getFirestore(), auth: getAuth(), database: getDatabase, messaging: getMessaging()
});

exports.friends = onCall({ region, maxInstances: 10 }, friends.call);

// Only the final phase transition needs a lookup. Never copy hands or scores into social records.
exports.recentPlayers = onValueUpdated({
    region, ref: "/rooms/{roomCode}/game/phase", retry: true
}, async event => {
    if (event.data.after.val() !== "MATCH_OVER") return;
    const players = await event.data.after.ref.parent.child("players").get();
    await friends.recordPlayers(players.val(), Date.parse(event.time));
});

exports.deleteFriends = auth.user().onDelete(user => friends.removeAccount(user.uid));
