# Trump Store catalog

Firestore `storeItems/{itemId}` is the source of truth for store products and prices. The Android app contains no built-in item list. It saves only the most recent successful Firestore result on the device. The store refreshes that cache at most once every 15 minutes unless the player taps Refresh. On a fresh install without a successful fetch, the store shows an unavailable state. Purchases require a server read and fail if the displayed price is stale.

Each document uses these fields:

| Field | Type | Example |
| --- | --- | --- |
| `schemaVersion` | integer | `1` |
| `key` | string | `CRIMSON` |
| `kind` | string | `CARD_BACK` or `TABLE_THEME` |
| `name` | string | `Crimson Royal` |
| `description` | string | `Deep crimson with a gold spade and filigree.` |
| `price` | integer | `40` |
| `rarity` | string | `CLUB_CLASSIC`, `ROYAL_EDITION`, or `GRANDMASTER` |
| `sortOrder` | integer | `0` |
| `enabled` | boolean | `true` |

Document IDs are `card_back:{key}` or `table_theme:{key}`. Only supported artwork keys are shown by the current app. New names, descriptions, prices, order, and visibility can be changed in Firebase without an app release. A new visual design requires artwork in a new app build.

The 10 existing items were added to project `trump-576bd`. Players can read the catalog after signing in anonymously or with an account. Store documents have no client write permission; edit them in the Firebase console or an admin tool. Deploy the local Firestore rule change before testing the new app: `firebase deploy --only firestore:rules --project trump-576bd`.

Purchased ownership and coin transactions continue to sync in `users/{uid}/progress/state`. The equipped card back and table theme sync in `users/{uid}/profile/main`, with device preferences as an offline cache.
