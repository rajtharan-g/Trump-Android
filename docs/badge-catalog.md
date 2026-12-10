# Badge catalog

Firestore `badges/{badgeId}` owns the badge definitions. The Android app has no built-in badge list or goals. It keeps only a previously fetched catalog on the device, refreshes it at most once every 15 minutes, and shows a retry action when no catalog is available. Anyone, including guests without Firebase sign-in, can read badge definitions. Only the Firebase console or an admin tool can write them.

Each badge is one document with these fields:

| Field | Type | Example |
| --- | --- | --- |
| `schemaVersion` | integer | `1` |
| `enabled` | boolean | `true` |
| `label` | string | `3-win streak` |
| `requirement` | string | `Win 3 matches in a row` |
| `actionLabel` | string | `Play a match` |
| `progressUnit` | string | `wins` |
| `earnedMessage` | string | `Three straight wins!` |
| `metric` | string | `bestWinStreak` |
| `goal` | integer | `3` |
| `artworkKey` | string | `WIN_STREAK` |
| `symbol` | string | `🔥` |
| `sortOrder` | integer | `2` |
| `rarity` | string | `COMMON`, `RARE`, or `EPIC` |
| `rarityDescription` | string | `A classic club milestone for your first match.` |
| `rewardType` | string | `XP` or `COINS` |
| `rewardAmount` | integer | `10` |
| `detailDescription` | string | `Outplay the table across three consecutive matches without dropping a single game.` |
| `earnedDetailDescription` | string | `You secured three match wins in a row. This badge marks a run of steady play.` |
| `tableTip` | string | `Steady, realistic bids protect your lead better than chasing risky high-trick calls.` |

Document IDs are stable keys such as `first_match`, `exact_bid`, and `win_streak`. The app supports the progress metrics `gamesPlayed`, `gamesWon`, `exactBidsHit`, `bestWinStreak`, and `roundsPlayed`; and the artwork keys `FIRST_MATCH`, `EXACT_BID`, and `WIN_STREAK`. Unsupported or malformed documents are skipped. Text, rarity and its explanation, goal, order, visibility, and new badges using supported metrics and artwork can be changed in Firestore without an app update. New progress metrics or artwork need app code. `detailDescription` is shown while locked; `earnedDetailDescription` is shown after unlock, with `earnedMessage` as a compatibility fallback. The reward pill describes an existing match reward, not an additional badge payout: First match shows the 10 coin completion award, Exact bid shows the 1 coin per exact bid award, and 3-win streak shows the 10 XP win award.

The player-specific unlock times remain in `users/{uid}/progress/state` under `badgeUnlockEpochMs`, keyed by badge ID. That progress is also saved locally. Earned status is calculated from the player's current stats and the catalog goal. Badge reward messages and unlock timestamps are recorded when a match ends if the catalog has been fetched. If the first match ends before a successful catalog fetch, the badge becomes earned when the catalog loads, but its original unlock date is unavailable.

The three existing badge documents were added to the Dev project `trump-dev`. Deploy the local Firestore rule change before testing the Dev app: `firebase deploy --only firestore:rules --project trump-dev`. When preparing production, seed the same documents in `trump-576bd` and deploy the rules there separately.
