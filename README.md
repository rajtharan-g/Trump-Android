# Trump — Native Kotlin Android Card Game

A 52-card trick-prediction Android game built with **Kotlin**, **Jetpack Compose (Material 3)**, and **Firebase**.

## Game Rules Implemented
- **Deck:** Standard 52-card deck, no jokers (`A > K > Q > J > 10 > 9 > 8 > 7 > 6 > 5 > 4 > 3 > 2`).
- **Seats & Match Length:** 4 players, 13 cards dealt per round, configurable **3 or 5 rounds** per match.
- **Starting Player & Bidding:** Round 1 starts with the **Ace of Spades (`♠A`)** holder and rotates clockwise each round. Players call one-by-one (with a **15-second timer** that auto-selects the AI prediction if time runs out), and earlier calls remain visible around the table.
- **Spades (`♠`) Trump Suit:** Players must follow the led suit if they hold any card in it; if void, they may play any card. **Spades (`♠`)** is always the Trump suit (beats all other suits). Highest Spade (if played) or highest card of the led suit wins the round and leads next.
- **Scoring:**
  - **Bid ≥ 1:** Exact match = `+2 × Bid`; Miss = `-1 × |Bid - Won|` (1× missed variation).
  - **Bid 0:** Exact `0` = `+2 points`; Miss = `-2 × tricks won` (`2×` missed variation).

## Features
- **Online Quick Match (Firebase Realtime Database):** Automatically joins open public tables with other online players (10-second matchmaking window, or start immediately), filling any unfilled seats with online bots.
- **Play with Friends (Private Rooms):** Create a 6-character room code or join by code, toggle Ready, and fill open seats with bots.
- **Accounts, Stats & Leaderboard:** Google Sign-In, Email/Password, and Anonymous Guest auth via Firebase Auth, plus Cloud Firestore global leaderboard rankings (with local stats & match history fallback).

## Android environments

| Environment | Variant | Application ID | Firebase config |
| --- | --- | --- | --- |
| Dev | `devDebug` | `com.r2vstudios.trump.dev` | `app/src/dev/google-services.json` |
| Production | `prodDebug`, `prodRelease` | `com.r2vstudios.trump` | `app/src/prod/google-services.json` |

In Android Studio, select `devDebug` in **Build Variants** to run Trump Dev on an API 28+ device or emulator. To build an APK, run `./gradlew :app:assembleDevDebug`. For Google Play, run `./gradlew :app:bundleProdRelease` with the release upload key configured. The legacy `app/google-services.json` location is also accepted for production.

### Setting up Dev Firebase

1. Create a separate project in the [Firebase Console](https://console.firebase.google.com/) and register `com.r2vstudios.trump.dev`.
2. Enable Anonymous, Email/Password, and Google sign-in, create Realtime Database and Cloud Firestore, and add the SHA-1 of the key that signs Dev. If the local `trump-dev-debug.jks` is present at the repo root, `devDebug` uses its `trumpdevdebug` entry. Run `keytool -list -v -keystore trump-dev-debug.jks -alias trumpdevdebug` to see its fingerprints. Otherwise, `devDebug` uses the standard Android debug key. Download the config after setting these up so it includes the OAuth client and `firebase_url`. Save it to `app/src/dev/google-services.json`.
3. From the repository root, deploy rules and indexes with `firebase deploy --only database,firestore --project <dev-project-id>`. Seed the dev Firestore `storeItems` collection using [the catalog schema](docs/store-catalog.md).
4. The app uses `https://<dev-project-id>.web.app/join` for Dev invites. Deploy Hosting explicitly to the Dev project. Serve a Digital Asset Links entry at `/.well-known/assetlinks.json` for `com.r2vstudios.trump.dev` and the SHA-256 certificate fingerprint of the distributed APK so Android can verify the links. Play Games sign-in remains production-only until a Dev Play Games configuration is available.

### Firebase data layout
- Realtime Database stores room metadata and player seats as fields under `rooms/{roomCode}`, and match state as fields under `rooms/{roomCode}/game`. Quick Match writes both the legacy `openRoomCode_3` / `openRoomCode_5` pointers and the newer timestamped open-room entries.
- Firestore stores profile data under `users/{uid}/profile/main`, notification tokens under `users/{uid}/devices/{token}`, versioned private progression under `users/{uid}/progress/state`, and the latest 50 private match summaries under `users/{uid}/matchHistory/{matchId}`.
- The Trump Store catalog lives in Firestore `storeItems/{itemId}`. The app caches only successfully fetched items; it does not ship a catalog or prices. Purchases re-read the item from the server before charging coins. Equipped card back and table theme sync through `users/{uid}/profile/main` and remain cached in device preferences.
- Badge definitions live in Firestore `badges/{badgeId}`; see [the badge catalog schema](docs/badge-catalog.md). Player unlock times remain in `users/{uid}/progress/state`.
- `leaderboard/{uid}` is a small queryable projection containing only fields needed to rank and display players.
- The pre-launch wire format and cross-version compatibility/migration policy are documented in [docs/firebase-schema-migrations.md](docs/firebase-schema-migrations.md).

### Leaderboard query and scaling
- The remote leaderboard orders by `totalPoints` descending and reads up to the Remote Config query limit (default 100, maximum 200). The screen paginates those downloaded entries locally, so rankings cover only that result set. Offline fallback uses saved Firestore rankings. Bot benchmarks and unsynced local player scores are excluded from global rankings.
- Firestore automatically maintains the descending single-field index used by this query. `firestore.indexes.json` stays empty until a real compound query is added; avoid creating unused indexes.
- Analytics records query latency, result count, cache source, and whether the configured query limit was reached. If that limit becomes common, move the screen to cursor-based Firestore pagination. Add composite indexes only for the specific equality filters and sort fields used by those paged queries.
- Remote Config controls the history display limit (10–50, default 50), leaderboard query limit (20–200, default 100), leaderboard cache duration (15–600 seconds, default 60), and Quick Match wait range (default 1.2–3 seconds). It also controls background reminders (enabled by default), unfinished-match delay (1–48 hours, default 6), streak delay (1–72 hours, default 22), reminder cooldown (12–168 hours, default 48), and the first-round spotlight (enabled by default). Local defaults apply before a fetch or when offline. Cloud match-history retention remains fixed at 50.
- Set the Remote Config booleans `google_sign_in_enabled` and `play_games_sign_in_enabled` to control which providers appear for sign-in and linking. Both default to `true`. The app applies changes after a successful config fetch and activation. Connected methods remain visible in Account, and account deletion can still reauthenticate with a connected method.

## App localization

English is the default in [`app/src/main/res/values/strings.xml`](app/src/main/res/values/strings.xml). To add a language, create a matching Android resource directory such as `app/src/main/res/values-ta/` with a `strings.xml` using the same resource names. Android selects resources using the device locale and falls back to English for missing entries.

Use `stringResource` in Compose and `Context.getString` elsewhere. Keep format arguments positional so translators can reorder them, and use Android plurals for counted text. Test with the device set to the new language, including dynamic messages and TalkBack labels. Firebase-supplied content such as catalog descriptions and remote announcements needs its own translated content.

## Google Play Store & Play Games Notes
- Add both your **upload key SHA-1** and **Play App Signing SHA-1** (found in Google Play Console → *App integrity → Play App Signing*) to Firebase **Project settings → Your apps**.
- If you later want Google Play Games Services profiles/achievements, link your Play Console Play Games project's Web Client ID under **Firebase Authentication → Play Games** once your Play Console listing is created.
