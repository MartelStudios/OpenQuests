# AdventureQuests_FeranSaltTrader

## Identity

- **Id:** `AdventureQuests_FeranSaltTrader` (AdventureQuests pack), epithet "Salt trader" / "Marchand de sel".
- **Carrier:** `Feran_Civilian`, overworld Feran camps only. Its own distribution, weight 1 against an empty weight 3, since `AdventureQuests_CampFreshRoad` needs one to be found.
- **Name:** drawn from `AdventureQuests_FeranNames`.

## Wants

Sell Feran salt to the Kweebec of the forest, and receive what they send back.

## Quests and rewards

- Gives `AdventureQuests_CampSaltRoad` (`Deliver`: the 10 `Ingredient_Salt` it hands over at accept, to `AdventureQuests_KweebecFeranFriend`). Reward: 6 `Ingredient_Bar_Thorium` (a pickaxe), the metal of the desert.
- Receives `AdventureQuests_CampFreshRoad` from `AdventureQuests_KweebecFeranFriend`.

## Decision log

- 2026-11-18: F8 and F9 share one branch because each quest delivers to the other story's character (user approved both ideas).

- 2026-11-29: `CompassRange` 30, so the "quest to give" mark and the character's own icon show on the compass within 30 blocks (user).
- 2026-12-15: rewards raised so the quest pays more than it takes and gives a lot worth using; items named by the dialogues kept (user asked for the review, amounts are the agent's call).
- 2026-12-15: reward set to lots a player can use at once, after the appeal notes of the reward guide (agent's call).
