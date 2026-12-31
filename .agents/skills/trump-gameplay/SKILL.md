---
name: trump-gameplay
description: Trace, change, or test Trump Android match rules, bidding, scoring, bot decisions, team seating, and game-table behavior.
---

# Trump gameplay

Start in `app/src/main/java/com/r2vstudios/trump`. Use the [rules](../../../README.md#rules-and-scoring) for expected behavior and the domain engine for the implementation.

1. Trace the action through `ui/screens/game/GameViewModel.kt` to `domain/engine/RuleEngine.kt`. Check the corresponding phase in `domain/model/GameModels.kt`. The last-bid restriction uses the whole table in both modes. Check `BotAi.chooseBid` and `ui/components/BidPickerDialog.kt` when changing bid legality.
2. For team changes, trace `MatchState.sideOf`, `sideBid`, `sideWon`, and `standings`. Opposite seats share a score. Live tricks belong to individual players, while each partner's round summary contains the combined result. Check `ui/screens/game/TeamProgress.kt` and `data/local/LocalStatsRepository.kt` for double counting.
3. For online seating, inspect `domain/engine/OnlineMatchStart.kt`. Private hosts can select a partner. Public Team matches shuffle humans before filling the remaining seats with bots. Check both paths with two humans and two bots.
4. For table changes, compare `GameTableScreen.kt`, `TeamTablePanel.kt`, and the rules screen. Check the player's perspective after seat rotation. For commentary, trace `ui/sound/CommentaryManager.kt` and the preference in `data/local/LocalStorage.kt`.

Run `./gradlew :app:testDevDebugUnitTest` from the root. Focus with `--tests '*PlayModeTest'` for complete matches, `'*TeamModeTest'` for shared scoring and AI, `'*OnlineMatchStartTest'` for seating, or `'*TeamProgressTest'` for the table. Check the zero-bid exception and the last bidder at a table total of 13 when changing scoring or bidding.
