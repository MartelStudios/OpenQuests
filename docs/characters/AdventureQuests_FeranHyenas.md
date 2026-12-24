# AdventureQuests_FeranHyenas

## Identity

- **Id:** `AdventureQuests_FeranHyenas` (AdventureQuests pack), epithet "Keeper of the stores" / "Gardien des réserves".
- **Uniqueness:** none: any number of NPCs may carry it, one story each.
- **Carrier:** `Feran_Civilian`, overworld Feran camps only (worlds `instance-.*` excluded).
- **Distribution:** its own file, role filter, weight 1 against an empty weight 13.
- **Name:** drawn from `AdventureQuests_FeranNames`.

## Personality and voice

- "Hyenas! They laugh all night and dig under the stores. Half our dried meat is gone."
- "Listen. That laugh, out there. Go!"

## Wants

Hyenas raid the food stores of a Feran camp every night.

## Quests and rewards

`AdventureQuests_CampHyenas` (`Composite`: `CampHyenasHunt`, then `CampHyenasReport`, a report back to this character; the action is `KillNpc`: 3 of `Hyena`, constraint `NearCharacter` on this character, radius 128).
Reward, on the return: 10 `Ingredient_Salt`, 4 `Ingredient_Hide_Medium` and 2 `Potion_Antidote`.

## Assets

- `OpenDialogues/Characters/AdventureQuests/FeranCamp/AdventureQuests_FeranHyenas.json`
- `OpenDialogues/Routers/AdventureQuests/FeranCamp/AdventureQuests_FeranHyenas.json`: intro when the quest is not started and role `Hyena` is within 128 blocks; a short absent line otherwise; waiting while it runs; thanks opened by the waiting dialogue's hand-in answer, then `AdventureQuests_CampThanksAgain` on later visits.
- `OpenDialogues/Dialogues/AdventureQuests/FeranCamp/AdventureQuests_CampHyenas{Intro,Absent,Waiting,Thanks}.json`: waiting offers to give up (`SetQuestState` `Abandoned`) when none is left within 128 blocks.
- `OpenQuests/Quests/AdventureQuests/FeranCamp/AdventureQuests_CampHyenas{,Hunt,Report}.json`
- `OpenDialogues/CharacterDistributions/AdventureQuests/FeranCamp/AdventureQuests_FeranHyenas.json`
- Lang keys `camp-hyenas` in `Languages/*/adventurequests/ferancamp.lang`.

## Decision log

- 2026-11-18: one of the Feran camp stories, offered by the role that fits the task (user).
- 2026-11-22: radius 150, since prey rarely comes within 64 or 100 blocks of a camp; a rare story is accepted (user).
- 2026-11-22: radius 128, the most a `NearNpc` condition accepts: at 150 the router and waiting dialogue failed validation and the story never loaded.
- 2026-11-29: `CompassRange` 30, so the "quest to give" mark and the character's own icon show on the compass within 30 blocks (user).
- 2026-12-14: the reward waits for the player to come back to this character; the hand-in answer opens the thanks (user). Any NPC carrying this character takes the report, so the quest survives the death of its giver (agent's call).
- 2026-12-15: rewards raised so the quest pays more than it takes and gives a lot worth using; items named by the dialogues kept (user asked for the review, amounts are the agent's call).
- 2026-12-15: reward set to lots a player can use at once, after the appeal notes of the reward guide (agent's call).
