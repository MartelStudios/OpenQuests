# AdventureQuests_FeranSandSkeletons

## Identity

- **Id:** `AdventureQuests_FeranSandSkeletons` (AdventureQuests pack), epithet "Camp guard" / "Garde du camp".
- **Uniqueness:** none: any number of NPCs may carry it, one story each.
- **Carrier:** `Feran_Longtooth`, overworld Feran camps only (worlds `instance-.*` excluded).
- **Distribution:** its own file, role filter, weight 1 against an empty weight 13.
- **Name:** drawn from `AdventureQuests_FeranNames`.

## Personality and voice

- "The dead walk out of the sand at our gates. My spear cannot leave the camp."
- "I hear their bones rattle beyond the huts."

## Wants

Sand skeletons prowl around a Feran camp, and its guard cannot leave the gates.

## Quests and rewards

`AdventureQuests_CampSandSkeletons` (`Composite`: `CampSandSkeletonsHunt`, then `CampSandSkeletonsReport`, a report back to this character; the action is `KillNpc`: 4 of `Skeleton_Sand_*`, constraint `NearCharacter` on this character, radius 100).
Reward, on the return: 2 `Potion_Health_Greater` and 2 `Potion_Antidote`.

## Assets

- `OpenDialogues/Characters/AdventureQuests/FeranCamp/AdventureQuests_FeranSandSkeletons.json`
- `OpenDialogues/Routers/AdventureQuests/FeranCamp/AdventureQuests_FeranSandSkeletons.json`: intro when the quest is not started and group `Skeleton` is within 100 blocks; a short absent line otherwise; waiting while it runs; thanks opened by the waiting dialogue's hand-in answer, then `AdventureQuests_CampThanksAgain` on later visits.
- `OpenDialogues/Dialogues/AdventureQuests/FeranCamp/AdventureQuests_CampSandSkeletons{Intro,Absent,Waiting,Thanks}.json`: waiting offers to give up (`SetQuestState` `Abandoned`) when none is left within 100 blocks.
- `OpenQuests/Quests/AdventureQuests/FeranCamp/AdventureQuests_CampSandSkeletons{,Hunt,Report}.json`
- `OpenDialogues/CharacterDistributions/AdventureQuests/FeranCamp/AdventureQuests_FeranSandSkeletons.json`
- Lang keys `camp-sand-skeletons` in `Languages/*/adventurequests/ferancamp.lang`.

## Decision log

- 2026-11-18: one of the Feran camp stories, offered by the role that fits the task (user).

- 2026-11-29: `CompassRange` 30, so the "quest to give" mark and the character's own icon show on the compass within 30 blocks (user).
- 2026-12-14: the reward waits for the player to come back to this character; the hand-in answer opens the thanks (user). Any NPC carrying this character takes the report, so the quest survives the death of its giver (agent's call).
- 2026-12-15: rewards raised so the quest pays more than it takes and gives a lot worth using; items named by the dialogues kept (user asked for the review, amounts are the agent's call).
- 2026-12-15: reward set to lots a player can use at once, after the appeal notes of the reward guide (agent's call).
