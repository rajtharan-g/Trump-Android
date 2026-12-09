# Firebase schema and compatibility policy

The app is pre-launch. Realtime Database rooms and games use field-based v1 records. There is no released older app or legacy JSON format to support. Existing test room data should be cleared before deploying these app and rule changes.

## Realtime Database layout

```text
rooms/{roomCode}/
  roomSchemaVersion: 1
  hostUid: "playerA"
  totalRounds: 3
  isPublicMatchmaking: true
  status: "WAITING"
  createdAtMs: 123456789
  expiresAtMs: 123456999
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
    config/{field}: ...
    players/{index}/{field}: ...
    hands/{playerId}/{index}/{field}: ...
    ...other MatchState fields
```

The `game` child appears when the match starts. Quick Match uses timestamped `rooms/_matchmaking/openRooms_3/{roomCode}` and `openRooms_5/{roomCode}` entries. The current code also maintains single-room pointers for matchmaking; these do not change the room schema.

Firestore player progress remains v1 at `users/{uid}/progress/state`, and profile data remains v1 at `users/{uid}/profile/main`. The leaderboard at `leaderboard/{uid}` is a query projection.

Signed-in account match history uses v1 field documents at `users/{uid}/matchHistory/{matchId}`. Each document contains the result summary and owner UID, with no card hands or full match state. Guests keep history locally until they link an account. Older local entries without an owner UID stay on the device and are never uploaded automatically.

## Future app updates

A small additive update keeps `roomSchemaVersion` and `game/schemaVersion` at 1. New fields must be optional, have defaults when absent, and preserve the meaning of existing fields. A new client must tolerate records written by older builds. When older clients can write the same record, new clients must also tolerate an optional field being absent after an older write.

A breaking format change needs a new schema version and a reader for the old version while records migrate or expire. The app already has a Remote Config minimum-supported-version gate; raise it before new writers use a breaking format, and set its value to the actual published `versionCode`.

On the free Firebase plan, expired rooms and stale presence are cleaned up opportunistically when a client performs relevant actions. Current room expiry windows are 30 minutes while waiting, 7 days while playing, and 24 hours after finishing.
