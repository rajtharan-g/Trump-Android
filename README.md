# Trump — Native Kotlin Android Card Game

Trump is a four-player trick-prediction game built with Kotlin, Jetpack Compose (Material 3), and Firebase. Choose a 3- or 5-round match. Each round deals 13 cards per player from a standard 52-card deck.

## Play modes

- **Play with bots** supports Individual and 2v2 Team play. Individual matches offer Easy, Medium, and Hard. Team and online matches use Hard bots. Guided practice is Individual.
- **Quick Match** pairs players by mode and round count. The table starts when full or fills empty seats with bots after a randomized wait (8–12 seconds by default). A lone host can start sooner when the presence check finds no other online players. Public teams are assigned automatically.
- **Play with Friends** uses a six-character room code or invite link. Players mark themselves ready. The host selects Individual or Team, can choose a human partner in Team mode, and starts the match with bots in empty seats.
- **If the host disconnects during a match**, another connected player takes over hosting after a few seconds. The old host can return to their seat without hosting again.

## Rules and scoring

The ace of spades holder bids first in round one. The starting seat rotates clockwise each round. Each player bids 0–13 tricks. The last bidder cannot make the table total exactly 13. Online bids have a 15-second timer and online plays a 10-second timer; a bot acts on timeout. Matches against the computer have no turn timer.

The round starter leads the first trick. Follow the led suit if possible. Otherwise, play any card. Spades always trump other suits. The highest spade wins, or the highest card of the led suit if nobody plays a spade. Aces rank highest and twos lowest. The trick winner leads next.

In Individual mode, each player scores their own bid and tricks. In Team mode, opposite seats combine their bids and tricks. Both partners receive the same score change. For example, bids of 3 and 2 give the team a target of 5. Winning 5 tricks earns each partner 10 points. Equal team scores at the end of a match give both teams a draw.

A tap on a card plays it. With **One-tap play** turned off in Settings, the first tap lifts the card and the second plays it. Leaving a computer match offers **Save and exit**, which keeps the match on Home. If the app closes during an online match, Home offers **Rejoin** while the match is running and the seat is still held. After a match, **Play again** repeats a computer match. For friends, the host’s **Play again** opens a new table and invites the friends who were playing.

| Bid or combined team target | Exact result | Miss |
| --- | --- | --- |
| Positive | +2 × target | −1 per trick above or below target |
| Zero | +2 Individual or +4 Team | −2 per trick won |

## Accounts and settings

Firebase Auth supports anonymous guests, Google, and Play Games sign-in. The app keeps local stats and match history and syncs linked accounts. Settings include optional spoken commentary using Android text-to-speech, off by default.

## Friends

Open the **Friends** tab to see your list. **WITH FRIENDS** on Home creates or joins a table with a room code or shared link. The bottom tabs are Ranks, Friends, Play, Progress and Store. Inbox opens from the bell on Home, which shows the unread count. Lessons show on Home until all four are done, and stay available from **Progress**. Players who are not signed in see a Google sign-in there. To add friends, link Google or Play Games. The app creates a username from your player name, adding digits if it is taken. It never uses your email. Usernames can’t be changed in the app. Search by exact username, with or without `@`. Search ignores case.

**Recently played** shows up to 30 players with usernames from completed online matches, including teammates. Use **Requests** to accept or decline. The player menu lets you remove or block someone. A block prevents friend requests and invitations.

Tap **Invite** beside an online friend, or **Invite to play** in an offline friend’s menu, to open a private three-round room and send the invitation. Hosts can also invite more friends from the lobby. The recipient can tap **Join** or **Decline** in Friends within 10 minutes. Friends appear with their player name, their username and their country flag. The name and country come from their leaderboard entry, so a friend who has never saved a score shows only a username. The flag appears only if they turned on **Show country in online games**. Friends with the app open have a green dot and come first in the list. The Friends tab shows a count of pending requests and invites. The **Friend invites** toggle controls in-app banners. Players can still find invitations in Friends when banners are muted. Inbox also keeps each invite on that device, and marks it **Joined**, **Declined** or **Missed** once it ends. A live invite counts only on the Friends tab badge, and a missed one counts on the Inbox bell.

### Free-plan setup

Friends uses Firestore transactions and listeners, plus the existing Realtime Database lobby. Deploy the [Firestore rules](firestore.rules) to the target project with `firebase deploy --only firestore:rules --project trump-dev`. The Android app needs no Cloud Functions deployment. Invites sync when the recipient opens the app. Sending a phone push while the app is closed would require a trusted sender.

Test with two linked accounts on the same Firebase project. Check that each gets a username, accept a request, invite from Friends, and join the host’s lobby. Check the pending count, muted banners, full and expired rooms, and blocking. The older Cloud Functions prototype under `functions/` is separate from this flow.

## Android environments

| Environment | Variant | Application ID | Firebase config |
| --- | --- | --- | --- |
| Dev | `devDebug` | `com.r2vstudios.trump.dev` | `app/src/dev/google-services.json` |
| Production | `prodDebug`, `prodRelease` | `com.r2vstudios.trump` | `app/src/prod/google-services.json` |

Install Android SDK 36 and use a Gradle JDK compatible with the project (JDK 17 or 21). Kotlin and Java target JVM 17. Use the included Gradle wrapper.

In Android Studio, select `devDebug` in **Build Variants** to run Trump Dev on an API 28+ device or emulator. The legacy `app/google-services.json` location is also accepted for production. Gradle rejects a Dev config pointing to the production project and requires `trump-576bd` for production.

### Local checks

Run these commands from the repository root after adding the Dev Firebase config.

```sh
./gradlew :app:testDevDebugUnitTest :app:assembleDevDebug
```

The APK is at `app/build/outputs/apk/dev/debug/app-dev-debug.apk`. For matchmaking rules, run the following offline checks with Python 3 and Node.js.

```sh
./firebase-rules dev preview
node scripts/test-queue-rules.cjs
```

The preview checks the JSON and generated queue policy. The Node script exercises queue permissions locally.

For Google Play, configure release signing using [the keystore template](keystore.properties.template) or the `TRUMP_KEYSTORE_*` and `TRUMP_KEY_*` environment variables in [the app build](app/build.gradle.kts). Update [version.properties](version.properties) and run `./gradlew :app:bundleProdRelease`. See the [launch checklist](docs/PLAY_STORE_LAUNCH.md).

### Setting up Dev Firebase

The Firebase CLI defaults to production. Pass `--project <dev-project-id>` explicitly for Dev commands. The `firebase-rules` helper targets `trump-dev` for `dev` and `trump-576bd` for `prod`.


1. Create a separate project in the [Firebase Console](https://console.firebase.google.com/) and register `com.r2vstudios.trump.dev`.
2. Enable Anonymous and Google sign-in, create Realtime Database and Cloud Firestore, and add the SHA-1 of the key that signs Dev. If the local `trump-dev-debug.jks` is present at the repo root, `devDebug` uses its `trumpdevdebug` entry. Run `keytool -list -v -keystore trump-dev-debug.jks -alias trumpdevdebug` to see its fingerprints. Otherwise, `devDebug` uses the standard Android debug key. Download the config after setting these up so it includes the OAuth client and `firebase_url`. Save it to `app/src/dev/google-services.json`.
3. From the repository root, deploy rules and indexes with `firebase deploy --only database,firestore --project <dev-project-id>`. Seed the Dev Firestore [store](docs/store-catalog.md), [badge](docs/badge-catalog.md), and [avatar](docs/avatar-catalog.md) catalogs.
4. The app uses `https://<dev-project-id>.web.app/join` for Dev invites. Deploy Hosting explicitly to the Dev project. Serve a Digital Asset Links entry at `/.well-known/assetlinks.json` for `com.r2vstudios.trump.dev` and the SHA-256 certificate fingerprint of the distributed APK so Android can verify the links. The shared manifest uses the Play Games project ID from the main resources. Set `play_games_sign_in_enabled` to `false` in Dev Remote Config if Dev lacks a linked Play Games configuration.

### Firebase data layout
- Realtime Database stores room metadata and player seats as fields under `rooms/{roomCode}`, and match state as fields under `rooms/{roomCode}/game`. Quick Match uses four queues under `rooms/_matchmaking`. Each has a timestamped `openRooms_<key>` index and an `openRoomCode_<key>` pointer. Keys are `3`, `5`, `TEAM_3`, and `TEAM_5`.
- Firestore stores profile data under `users/{uid}/profile/main`, notification tokens under `users/{uid}/devices/{token}`, versioned private progression under `users/{uid}/progress/state`, and the latest 50 private match summaries under `users/{uid}/matchHistory/{matchId}`.
- The Trump Store catalog lives in Firestore `storeItems/{itemId}`. The app caches only successfully fetched items; it does not ship a catalog or prices. Purchases re-read the item from the server before charging coins. Equipped card back and table theme sync through `users/{uid}/profile/main` and remain cached in device preferences.
- Badge definitions live in Firestore `badges/{badgeId}`; see [the badge catalog schema](docs/badge-catalog.md). Player unlock times remain in `users/{uid}/progress/state`.
- `leaderboard/{uid}` is a small queryable projection containing only fields needed to rank and display players.
- The wire format and cross-version compatibility/migration policy are documented in [docs/firebase-schema-migrations.md](docs/firebase-schema-migrations.md).

### Leaderboard query and scaling
- The remote leaderboard orders by `totalPoints` descending and reads up to the Remote Config query limit (default 100, maximum 200). The screen paginates those downloaded entries locally, so rankings cover only that result set. Offline fallback uses saved Firestore rankings. Bot benchmarks and unsynced local player scores are excluded from global rankings.
- Firestore automatically maintains the descending single-field index used by this query. `firestore.indexes.json` stays empty until a real compound query is added; avoid creating unused indexes.
- Analytics records query latency, result count, cache source, and whether the configured query limit was reached. If that limit becomes common, move the screen to cursor-based Firestore pagination. Add composite indexes only for the specific equality filters and sort fields used by those paged queries.
- Remote Config controls the history display limit (10–50, default 50), leaderboard query limit (20–200, default 100), leaderboard cache duration (15–600 seconds, default 60), and Quick Match wait range (default 8–12 seconds). It also controls background reminders (enabled by default), unfinished-match delay (1–48 hours, default 6), streak delay (1–72 hours, default 22), reminder cooldown (12–168 hours, default 48), and the first-round spotlight (enabled by default). Local defaults apply before a fetch or when offline. Cloud match-history retention remains fixed at 50.
- Set the Remote Config booleans `google_sign_in_enabled` and `play_games_sign_in_enabled` to control which providers appear for sign-in and linking. Both default to `true`. The app applies changes after a successful config fetch and activation. Connected methods remain visible in Account, and account deletion can still reauthenticate with a connected method.

## App localization

English is the default in [`app/src/main/res/values/strings.xml`](app/src/main/res/values/strings.xml). To add a language, create a matching Android resource directory such as `app/src/main/res/values-ta/` with a `strings.xml` using the same resource names. Android selects resources using the device locale and falls back to English for missing entries.

Use `stringResource` in Compose and `Context.getString` elsewhere. Keep format arguments positional so translators can reorder them, and use Android plurals for counted text. Test with the device set to the new language, including dynamic messages and TalkBack labels. Firebase-supplied content such as catalog descriptions and remote announcements needs its own translated content.

## Google Play Store & Play Games Notes
- Add both your **upload key SHA-1** and **Play App Signing SHA-1** (found in Google Play Console → *App integrity → Play App Signing*) to Firebase **Project settings → Your apps**.
- For Play Games sign-in, link the Play Games project’s web client ID under **Firebase Authentication → Play Games** and verify the Android game services project ID in [strings.xml](app/src/main/res/values/strings.xml).
