# Trump Android

Use the [README](README.md) for setup, game rules, and local commands. Check the working tree before editing and preserve existing staged and unstaged work.

## Code map

The Kotlin base path is `app/src/main/java/com/r2vstudios/trump`. Unit tests mirror it under `app/src/test/java`.

- `domain/model` owns match and room state. `domain/engine` handles game transitions, bot decisions, and online seating.
- `data/local` handles on-device storage and stats. `data/firebase` handles online rooms, account sync, catalogs, and Remote Config. `ui/AppContainer.kt` wires repositories and preferences.
- `ui/navigation/TrumpNavGraph.kt` connects screens and view models. Reuse components under `ui/components`. Put new user-facing strings and accessibility labels in `app/src/main/res/values/strings.xml`.
- Use [trump-gameplay](.agents/skills/trump-gameplay/SKILL.md) for match logic, bots, and table behavior. Use [trump-firebase](.agents/skills/trump-firebase/SKILL.md) for backend changes and matchmaking.

## Verification

- Default to `devDebug`. Run `./gradlew :app:testDevDebugUnitTest` for Kotlin changes and `./gradlew :app:assembleDevDebug` for Android integration or resources. Use `--tests '*TeamModeTest'` to focus a unit test run.
- For Compose changes, check the affected flow with large text and TalkBack when a device is available. For online changes, check two clients on Dev, including reconnection and host departure.
- Keep Firebase configs, local signing keys, and credentials out of commits. The Firebase CLI defaults to production. Specify the target project explicitly for live commands. Deployments, catalog writes, and releases require a user request for that action.
- Update the README when setup or behavior changes. For stored data, check the [Firebase compatibility policy](docs/firebase-schema-migrations.md) and the Room schemas in `app/schemas` as applicable.
