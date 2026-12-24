# AdventureQuests_FeranScarakHunt

## Identity

- **Id:** `AdventureQuests_FeranScarakHunt` (AdventureQuests pack), epithet "Scarak hunter" / "Chasseur de Scarak".
- **Uniqueness:** none: any number of NPCs may carry it, one story each.
- **Carrier:** `Feran_Sharptooth`, overworld Feran camps only (worlds `instance-.*` excluded).
- **Distribution:** its own file, role filter, weight 1 against an empty weight 13.
- **Name:** drawn from `AdventureQuests_FeranNames`.

## Personality and voice

- "Smell that? Scarak. Their seekers scout our camp before the swarm comes."
- "The seekers circle high. Strike when they dive."

## Wants

Scarak seekers scout a Feran camp before the swarm attacks. A hunter wants them dead.

## Quests and rewards

`AdventureQuests_CampScarakHunt` (`Composite`: `CampScarakHuntHunt`, then `CampScarakHuntReport`, a report back to this character; the action is `KillNpc`: 3 of `Scarak_Seeker*`, constraint `NearCharacter` on this character, radius 100).
Reward, on the return: 1 `Weapon_Spear_Bone` and 5 `Ingredient_Chitin_Sturdy` (a tannery upgrade).

## Assets

- `OpenDialogues/Characters/AdventureQuests/FeranCamp/AdventureQuests_FeranScarakHunt.json`
- `OpenDialogues/Routers/AdventureQuests/FeranCamp/AdventureQuests_FeranScarakHunt.json`: intro when the quest is not started and group `Scarak` is within 100 blocks; a short absent line otherwise; waiting while it runs; thanks opened by the waiting dialogue's hand-in answer, then `AdventureQuests_CampThanksAgain` on later visits.
- `OpenDialogues/Dialogues/AdventureQuests/FeranCamp/AdventureQuests_CampScarakHunt{Intro,Absent,Waiting,Thanks}.json`: waiting offers to give up (`SetQuestState` `Abandoned`) when none is left within 100 blocks.
- `OpenQuests/Quests/AdventureQuests/FeranCamp/AdventureQuests_CampScarakHunt{,Hunt,Report}.json`
- `OpenDialogues/CharacterDistributions/AdventureQuests/FeranCamp/AdventureQuests_FeranScarakHunt.json`
- Lang keys `camp-scarak-hunt` in `Languages/*/adventurequests/ferancamp.lang`.

## Decision log

- 2026-11-18: one of the Feran camp stories, offered by the role that fits the task (user).

- 2026-11-29: `CompassRange` 30, so the "quest to give" mark and the character's own icon show on the compass within 30 blocks (user).
- 2026-12-14: the reward waits for the player to come back to this character; the hand-in answer opens the thanks (user). Any NPC carrying this character takes the report, so the quest survives the death of its giver (agent's call).
- 2026-12-15: small lots raised to what one recipe or bench upgrade takes, after the reward guide (agent's call).
