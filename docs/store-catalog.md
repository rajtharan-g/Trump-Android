# Trump Store catalog

Firestore `storeItems/{itemId}` is the source of truth for store products and prices. The Android app uses Firebase listings for the full Trump Club Store. It saves only the most recent successful Firestore result on the device. The store refreshes that cache at most once every 15 minutes unless the player taps Refresh. On a fresh install without a successful fetch, the store shows an unavailable state. Purchases require a server read and fail if the displayed price is stale.

Each document uses these fields:

| Field | Type | Example |
| --- | --- | --- |
| `schemaVersion` | integer | `1` |
| `key` | string | `CRIMSON` |
| `kind` | string | `CARD_BACK`, `TABLE_THEME`, or `AVATAR` |
| `name` | string | `Crimson Royal` |
| `description` | string | `Deep crimson with a gold spade and filigree.` |
| `price` | integer | `40` |
| `rarity` | string | `CLUB_CLASSIC`, `ROYAL_EDITION`, or `GRANDMASTER` |
| `sortOrder` | integer | `0` |
| `enabled` | boolean | `true` |

Document IDs are `card_back:{key}`, `table_theme:{key}`, or `avatar:{key}`. Only supported artwork keys are shown by the current app. New names, descriptions, prices, order, and visibility can be changed in Firebase without an app release. A new visual design requires artwork in a new app build.

## Publish the catalog

The [seed catalog](store-catalog.json) contains every supported card back and table plus all seven non-starter avatar listings. The publisher only creates missing documents, so reruns preserve live prices and listing settings. The catalog ranks basic colors and finishes first, followed by Royal Edition and Grandmaster styles.

| Category | Paid prices | Examples |
| --- | --- | --- |
| Card backs | 135–570 coins | Ruby 135, Midnight Sapphire 330, Imperial Grandmaster 570 |
| Avatars | 405–1,080 coins | Frog 405, Fox 540, Eagle 675, Crown 1,080 |
| Table felts | 600–1,620 coins | Royal Felt 600, Midnight Velvet 1,140, Forest Reserve 1,620 |

New players get Classic and Emerald card backs, Lion, Spade, and Cool Face avatars, and the Satin Oak table for free. Every other style has a coin price. Avatar XP, streak, and account-link rewards remain alternative ways to earn those avatars. A completed match grants 10 coins, with up to 7 more for a win and exact bids, before quests or lessons. Prices use 12 coins per completed match as a planning estimate. That puts entry decks at roughly 12 matches, coin-purchased avatars at 34 matches, and paid tables at 50 matches. The top table is a long-term goal at roughly 135 matches before other rewards.

Use `trump-dev` with the Android development flavor or `trump-576bd` with the production flavor. Rules deployment and catalog publication are separate operations. This sequence runs both against the same project:

```sh
PROJECT=trump-dev
TOKEN="$(gcloud auth application-default print-access-token)" &&
  firebase deploy --only firestore:rules --project "$PROJECT" &&
  STORE_FIRESTORE_ACCESS_TOKEN="$TOKEN" python3 scripts/seed-store-catalog.py \
    --project "$PROJECT" --apply-pricing --publish-avatar-catalog
```

The publisher creates missing listings. With `--apply-pricing`, it changes only price, rarity, and order for existing listings. With `--publish-avatar-catalog`, it also updates `avatarCatalog/current` from the local avatar definitions. Historical purchases and their recorded coin debits are preserved.

Check the output for `Published avatarCatalog/current` and listing results. Then open the store in the matching app flavor and refresh. If a prior empty snapshot is cached, use **Refresh** to fetch immediately.

Guests can read the public catalog without signing in. Only an administrator can publish listings. Avatar listings also require a matching definition in the [avatar catalog](avatar-catalog.md).

Tap the coin balance or **Store** to open the full-screen Trump Club Store, then choose **Card Decks**, **Table Felts**, or **Avatars**. Account-backed purchases check the current offer and balance in a Firestore transaction, recording both the coin debit and the owned style in `users/{uid}/progress/state`. Guests spend their local coins using current server prices and can link their progress later. Equipped decks and tables are stored separately in `users/{uid}/profile/main`.
