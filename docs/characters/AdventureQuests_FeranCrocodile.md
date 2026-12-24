# AdventureQuests_FeranCrocodile

## Identity

- **Id:** `AdventureQuests_FeranCrocodile` (AdventureQuests pack), epithet "Water carrier" / "Porteur d'eau".
- **Uniqueness:** none: any number of NPCs may carry it, one story each.
- **Carrier:** `Feran_Civilian`, overworld Feran camps only (worlds `instance-.*` excluded).
- **Distribution:** its own file, role filter, weight 1 against an empty weight 13.
- **Name:** drawn from `AdventureQuests_FeranNames`.

## Personality and voice

- "A crocodile has taken the oasis. Nobody dares fill a jar any more."
- "It waits under the water. Watch the reeds."

## Wants

A crocodile keeps the Feran away from the water of their oasis.

## Quests and rewards

`AdventureQuests_CampCrocodile` (`Composite`: `CampCrocodileHunt`, then `CampCrocodileReport`, a report back to this character; the action is `KillNpc`: 1 of `Crocodile`, constraint `NearCharacter` on this character, radius 128).
Reward, on the return: 4 `Ingredient_Hide_Heavy` and 5 `Ingredient_Bar_Gold` (an alchemy bench).

## Assets

- `OpenDialogues/Characters/AdventureQuests/FeranCamp/AdventureQuests_FeranCrocodile.json`
- `OpenDialogues/Routers/AdventureQuests/FeranCamp/AdventureQuests_FeranCrocodile.json`: intro when the quest is not started and role `Crocodile` is within 128 blocks; a short absent line otherwise; waiting while it runs; thanks opened by the waiting dialogue's hand-in answer, then `AdventureQuests_CampThanksAgain` on later visits.
- `OpenDialogues/Dialogues/AdventureQuests/FeranCamp/AdventureQuests_CampCrocodile{Intro,Absent,Waiting,Thanks}.json`: waiting offers to give up (`SetQuestState` `Abandoned`) when none is left within 128 blocks.
- `OpenQuests/Quests/AdventureQuests/FeranCamp/AdventureQuests_CampCrocodile{,Hunt,Report}.json`
- `OpenDialogues/CharacterDistributions/AdventureQuests/FeranCamp/AdventureQuests_FeranCrocodile.json`
- Lang keys `camp-crocodile` in `Languages/*/adventurequests/ferancamp.lang`.

## Decision log

- 2026-11-18: one of the Feran camp stories, offered by the role that fits the task (user).
- 2026-11-22: radius 150, since prey rarely comes within 64 or 100 blocks of a camp; a rare story is accepted (user).
- 2026-11-22: radius 128, the most a `NearNpc` condition accepts: at 150 the router and waiting dialogue failed validation and the story never loaded.
- 2026-11-29: `CompassRange` 30, so the "quest to give" mark and the character's own icon show on the compass within 30 blocks (user).
- 2026-12-14: the reward waits for the player to come back to this character; the hand-in answer opens the thanks (user). Any NPC carrying this character takes the report, so the quest survives the death of its giver (agent's call).
- 2026-12-15: rewards raised so the quest pays more than it takes and gives a lot worth using; items named by the dialogues kept (user asked for the review, amounts are the agent's call).
- 2026-12-15: reward set to lots a player can use at once, after the appeal notes of the reward guide (agent's call).
