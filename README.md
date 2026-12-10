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

## Running in Android Studio
1. Open `/Users/rajtharangopal/Documents/Github/Trump` in **Android Studio** (JDK 17 or 21).
2. Let Android Studio sync Gradle (downloads dependencies from `gradle/libs.versions.toml`).
3. Make sure `app/google-services.json` includes `firebase_url` (from Realtime Database) and run the `app` configuration on an emulator or Android device (API 26+).

## Enabling Firebase (Online Multiplayer, Cloud Accounts & Global Leaderboard)
`app/build.gradle.kts` checks for `app/google-services.json` automatically:
1. Create a Firebase project in the [Firebase Console](https://console.firebase.google.com/) and register Android package `com.r2vstudios.trump`.
2. Enable:
   - **Authentication** → Email/Password, Anonymous, and **Google** sign-in
   - **Realtime Database** (v1 room fields under `rooms/{roomCode}` and match fields under `rooms/{roomCode}/game`)
   - **Cloud Firestore** (private player progress under `users/{uid}/progress/state` and public ranking projections under `leaderboard/{uid}`)
3. In **Project settings → Your apps**, add your **SHA-1** certificate fingerprint(s) (debug SHA-1 from Android Studio `signingReport`, and later your **Play App Signing** SHA-1 from Google Play Console) so Google Sign-In works in both debug and Play Store builds.
4. Download `google-services.json` and place it at `app/google-services.json` (see `app/google-services.json.template` for reference).
5. Re-sync Gradle and run the app.

Deploy the database rules from the repository root with `firebase deploy --only database,firestore --project trump-576bd`.

### Firebase data layout
- Realtime Database stores room metadata and player seats as fields under `rooms/{roomCode}`, and match state as fields under `rooms/{roomCode}/game`. Quick Match writes both the legacy `openRoomCode_3` / `openRoomCode_5` pointers and the newer timestamped open-room entries.
- Firestore stores profile data under `users/{uid}/profile/main`, notification tokens under `users/{uid}/devices/{token}`, versioned private progression under `users/{uid}/progress/state`, and the latest 50 private match summaries under `users/{uid}/matchHistory/{matchId}`.
- `leaderboard/{uid}` is a small queryable projection containing only fields needed to rank and display players.
- The pre-launch wire format and cross-version compatibility/migration policy are documented in [docs/firebase-schema-migrations.md](docs/firebase-schema-migrations.md).

### Leaderboard query and scaling
- The remote leaderboard orders by `totalPoints` descending and reads up to the Remote Config query limit (default 100, maximum 200). The screen paginates those downloaded entries locally, so rankings cover only that result set.
- Firestore automatically maintains the descending single-field index used by this query. `firestore.indexes.json` stays empty until a real compound query is added; avoid creating unused indexes.
- Analytics records query latency, result count, cache source, and whether the configured query limit was reached. If that limit becomes common, move the screen to cursor-based Firestore pagination. Add composite indexes only for the specific equality filters and sort fields used by those paged queries.
- Remote Config controls the history display limit (10–50, default 50), leaderboard query limit (20–200, default 100), leaderboard cache duration (15–600 seconds, default 60), and Quick Match wait range (default 1.2–3 seconds). It also controls background reminders (enabled by default), unfinished-match delay (1–48 hours, default 6), streak delay (1–72 hours, default 22), reminder cooldown (12–168 hours, default 48), and the first-round spotlight (enabled by default). Local defaults apply before a fetch or when offline. Cloud match-history retention remains fixed at 50.

## Google Play Store & Play Games Notes
- Add both your **upload key SHA-1** and **Play App Signing SHA-1** (found in Google Play Console → *App integrity → Play App Signing*) to Firebase **Project settings → Your apps**.
- If you later want Google Play Games Services profiles/achievements, link your Play Console Play Games project's Web Client ID under **Firebase Authentication → Play Games** once your Play Console listing is created.
