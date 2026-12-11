# Avatar catalog

Publish `avatarCatalog/current` in Firestore with `schemaVersion` set to the integer `1` and `catalogJson` set to the contents of [avatar-catalog.json](avatar-catalog.json) as a string. The array order is the picker order. Guests can read the current catalog without signing in. Players cannot write catalog data. Publish it with `--publish-avatar-catalog` in the [store publisher](store-catalog.md#publish-the-catalog) or through the Firebase console.

Deploy the catalog read rule with `firebase deploy --only firestore:rules --project trump-576bd`. The app uses the last valid catalog offline and the bundled starter catalog on a fresh install. After publishing, sign in or reconnect to refresh the picker.

Keep each `icon` stable because ownership and equipped state reference it. Each definition can specify one of `starter`, `minimumLevel`, `minimumWinStreak`, or `googleReward`. Definitions with none of those fields are shop-only. Existing app artwork is used when the icon has a matching animation. Other emoji are displayed as static glyphs. Removing a definition hides the offer for new players and allows existing owners to continue equipping it.

To sell an eligible avatar, create an enabled `storeItems/avatar:{icon}` document with `kind` set to `AVATAR`, `key` set to the same icon, and the current price and other [store listing fields](store-catalog.md). The app validates the catalog and listing against Firestore before spending coins. Starter avatars are excluded from purchases. The Club Star listing provides a coin alternative to the Google-link reward. Per-player ownership remains in `users/{uid}/progress/state`.
