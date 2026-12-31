# Firebase schema and compatibility policy

Realtime Database rooms and games use field-based v1 records. The Android reader checks both schema versions before decoding the corresponding records.

## Realtime Database layout

```text
rooms/{roomCode}/
  roomSchemaVersion: 1
  hostUid: "playerA"
  totalRounds: 3
  isPublicMatchmaking: true
  quickMode: "TEAM"  # Public team rooms only
  status: "IN_GAME"
  createdAtMs: 123456789
  expiresAtMs: 728256789
  members/{uid}/
    seatIndex: 0
    displayName: "Player"
    avatarIcon: "♠"
    countryCode: "IN"
    isBot: false
    isReady: true
    isHost: true
  game/
    schemaVersion: 1
    matchId: "..."
    config/teamMode: true
    config/{field}: ...
    players/{index}/{field}: ...
    hands/{playerId}/{index}/{field}: ...
    ...other MatchState fields
```

The example shows a public team room. A waiting room has no `game` child. At match start the room enters `IN_GAME` and the game records the selected mode in `config/teamMode`. A missing `teamMode` defaults to `false`.

The room field `quickMode` is present only for public Team matchmaking. Individual public rooms and private rooms omit it. The reader defaults to `INDIVIDUAL` when it is absent. Private hosts select the mode at start, so a private team match has `game/config/teamMode: true` and no room-level `quickMode`.

Quick Match uses these keys under `rooms/_matchmaking`.

| Mode | 3 rounds | 5 rounds |
| --- | --- | --- |
| Individual | `3` | `5` |
| Team | `TEAM_3` | `TEAM_5` |

For each key, `openRooms_<key>/{roomCode}` stores the room's `createdAtMs` timestamp and `openRoomCode_<key>` stores a single room code for compatibility. The queue policy in [scripts/queue_rules.py](../scripts/queue_rules.py) checks the mode, round count, and room eligibility. Run `./firebase-rules dev preview` and `node scripts/test-queue-rules.cjs` to check the local rules.

Firestore player progress remains v1 at `users/{uid}/progress/state`, and profile data remains v1 at `users/{uid}/profile/main`. The leaderboard at `leaderboard/{uid}` is a query projection.

Signed-in account match history uses v1 field documents at `users/{uid}/matchHistory/{matchId}`. Each document contains the result summary and owner UID, with no card hands or full match state. Guests keep history locally until they link an account. Older local entries without an owner UID stay on the device and are never uploaded automatically.

## Friends

A linked player claims a username by writing `friendUsernames/{username}` and `friendAccounts/{uid}` together. The app does this at sign-in using the public player name. The app has no rename, although the rules still allow one. Both documents support individual lookups only. The username is lowercase and the rules check both directions with `getAfter`.

Each owner can read only their own `friendAccounts/{uid}/people/{otherUid}` records. Requests, acceptances, blocks and removals change both sides in a single transaction. The rules check the actor, previous state and resulting pair. A blocked player sees no entry in the app. The sender can update only `inviteCode` and `invitedAt` on a confirmed friend's record. The recipient checks the invitation and the current private room host before joining, then clears the invitation.

The client saves recent players under `friendAccounts/{uid}/recent/{otherUid}` when an online match ends. Only players with usernames appear there. The app reads the newest 30 records and merges them with current relationships. This keeps the private match history schema intact.

## Future app updates

A small additive update keeps `roomSchemaVersion` and `game/schemaVersion` at 1. New fields must be optional, have defaults when absent, and preserve the meaning of existing fields. A new client must tolerate records written by older builds. When older clients can write the same record, new clients must also tolerate an optional field being absent after an older write.

A breaking format change needs a new schema version and a reader for the old version while records migrate or expire. The app already has a Remote Config minimum-supported-version gate; raise it before new writers use a breaking format, and set its value to the actual published `versionCode`.

On the free Firebase plan, expired rooms and stale presence are cleaned up opportunistically when a client performs relevant actions. Current room expiry windows are 30 minutes while waiting, 7 days while playing, and 24 hours after finishing.
