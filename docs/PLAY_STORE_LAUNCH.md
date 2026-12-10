# Trump Card Game — Google Play launch

## Store listing draft

**Title:** Trump Card Game

**Short description:** Bid your tricks. Hit your number. Play a four-player trick-taking card game.

**Developer support email:** tharanit99@gmail.com

**Full description:**

Call how many tricks you think you can win, then play your hand to hit that number. Trump is a four-player card game with quick matches, private tables, and offline bots.

- Learn by playing three short Trick School lessons.
- Try untimed guided practice with move hints.
- Play Quick matches or choose a longer Standard match.
- Invite friends to a private table or play offline against bots.
- Review each round with your bid, tricks won, and points earned.

Online matches can include bot-filled seats; bot players are labeled in the table. An account is optional for offline play. Online play uses a guest profile unless you choose to connect an account.

## Screenshot sequence

1. Bid picker with a hand visible and a clear bid hint.
2. Live table with the turn prompt, trump suit, and hand progress visible.
3. Round result showing the bid, tricks won, points, and exact-bid explanation.
4. Quick Match filling seats, with player and BOT seats clearly labeled.
5. Trick School choice and feedback after the player checks a move.

Use real app captures. Keep the same claims and locale across the listing text and screenshots.

## Release checks

- Confirm the application ID is `com.r2vstudios.trump`, increment `versionCode`, and verify the release build uses the upload key enrolled in Play App Signing.
- Create and sign a release Android App Bundle (`.aab`) with `./gradlew :app:bundleProdRelease`. Keep the upload key and passwords outside source control.
- Check Play Console's current target API requirement before submission. The project currently targets API 36.
- Complete the Data safety form against Firebase Authentication, Firestore, Realtime Database, Analytics, Crashlytics, Cloud Messaging, and the shipped SDK behavior.
- Add the privacy policy URL (`https://trump-576bd.web.app/privacy`) and account deletion URL (`https://trump-576bd.web.app/delete-account`). Confirm both load publicly.
- Declare ads, target audience, content rating, app access, and any sensitive permissions accurately. The app supports offline guest play, so reviewer access should not require a private account.
- If this is a personal Play developer account created after November 13, 2023, finish the required closed test with at least 12 opted-in testers for 14 continuous days, then request production access.
- On two Android devices, test invite join, background during bidding, reconnect, match completion, and rematch. Also check large text and TalkBack card names.
- Use Firebase Analytics events `match_started`, `bid_submitted`, `round_completed`, `match_completed`, and `rematch_started` to inspect gameplay progression. Measure store-listing impressions and conversion separately in Play Console.

## Current external follow-ups

- Complete the listing, policy declarations, and closed-test / production-access steps in Play Console.
- Review Firebase Data safety answers against the production Firebase project and its retention settings.
- Historical online room snapshots are not automatically purged by in-app account deletion. The deletion page provides an email request path for this additional cleanup.
- Run the two-device and accessibility release checks on actual Android devices before publishing.
