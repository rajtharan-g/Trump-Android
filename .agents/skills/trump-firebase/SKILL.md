---
name: trump-firebase
description: Check or update Trump Android Firebase room schemas, Quick Match queues, database rules, Firestore catalogs, account sync, and Remote Config.
---

# Trump Firebase

Use the [environment table](../../../README.md#android-environments) and [schema policy](../../../docs/firebase-schema-migrations.md). The Firebase CLI defaults to production. The `./firebase-rules dev` helper targets `trump-dev` even if the local Dev app uses another project. Check the target before a live operation.

## Matchmaking and RTDB

- Trace `QuickQueue` in `domain/model/OnlineModels.kt` through `data/firebase/FirebaseOnlineMatchRepository.kt` and `ui/screens/lobby/OnlineLobbyViewModel.kt` under the app's Kotlin package. Preserve both the timestamp index and single-room pointer for each mode and round count.
- Keep `quickMode` absent for Individual and private rooms. Public Team rooms store `TEAM`. The game uses `config/teamMode` for scoring in both public and private matches.
- For queue policy changes, edit `scripts/queue_rules.py`, regenerate with `python3 scripts/queue_rules.py --write`, and review the diff in `database.rules.json`. For other RTDB rules, edit the rules file directly.
- Run `./firebase-rules dev preview` and `node scripts/test-queue-rules.cjs` from the root. These offline checks cover JSON, policy drift, and selected queue expressions. Verify actual client behavior on Dev when testing room creation, joining, and cleanup.

## Firestore and Remote Config

- Compare `firestore.rules` with the affected repository in `data/firebase`. For progress or history, check account ownership, guest linking, and deletion in `FirebaseStatsRepository.kt` and `FirebaseAuthRepository.kt`.
- For catalog work, use the [store](../../../docs/store-catalog.md), [badge](../../../docs/badge-catalog.md), or [avatar](../../../docs/avatar-catalog.md) schema. Publishing content and deploying rules are separate operations.
- Compare `RemoteConfigManager.kt` defaults and bounds with `remoteconfig.template.json`. Check the offline fallback and the value after activation.

For Kotlin changes, run `./gradlew :app:testDevDebugUnitTest`. Keep checks local unless the user requests a live action. For an authorized RTDB deployment, review the target and diff with `./firebase-rules dev diff` or `./firebase-rules prod diff` before using the matching `deploy` command.
