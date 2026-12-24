# AdventureQuests_KweebecSkeletons

## Identity

- **Id:** `AdventureQuests_KweebecSkeletons` (AdventureQuests pack), epithet "Outnumbered guard" / "Garde débordé".
- **Uniqueness:** none: any number of NPCs may carry it, one story each.
- **Carrier:** `Kweebec_Razorleaf`, overworld Kweebec villages only.
- **Distribution:** `AdventureQuests_VillageRazorleaf`, role filter, weight 1; the empty entry went from 2 to 3 so half of the role's NPCs still carry a story.
- **Name:** drawn from `AdventureQuests_KweebecNames`.

## Personality and voice

A guard who knows the patrol is too thin for the woods around the village, and says so plainly.

- "Skeletons keep wandering out of the woods, day and night. The patrol can't watch every path."
- "I can still hear bones rattling between the trees."

## Wants

A Kweebec guard cannot hold back alone the skeletons wandering out of the woods.

## Backstory and relations

One of the random village stories: the NPC lives this one incident, then stays a plain villager for the player who helped.

## Quests and rewards

`AdventureQuests_VillageSkeletons` (`Composite`: `VillageSkeletonsHunt`, then `VillageSkeletonsReport`, a report back to this character; the action is `KillNpc` 3 roles matching `*Skeleton*`, the same roles as the `Skeleton` NPC group, counted only within 100 blocks of an NPC carrying this character), offered by the intro's accept answer.
Reward, on the return: 10 bone fragments (an alchemy bench) and 2 health potions.

## Assets

- `OpenDialogues/Characters/AdventureQuests/KweebecVillage/AdventureQuests_KweebecSkeletons.json`
- `OpenDialogues/Routers/AdventureQuests/KweebecVillage/AdventureQuests_KweebecSkeletons.json`: intro when the quest is not started and at least 2 skeletons are within 100 blocks (`NearNpc` group `Skeleton`); a short absent line when not started and too few skeletons; waiting while it runs; thanks opened by the waiting dialogue's hand-in answer, then `AdventureQuests_VillageThanksAgain` on later visits.
- `OpenDialogues/Dialogues/AdventureQuests/KweebecVillage/AdventureQuests_VillageSkeletons{Intro,Absent,Waiting,Thanks}.json`: waiting offers to give up (`SetQuestState` `Abandoned`) when no skeleton is within 100 blocks.
- `OpenQuests/Quests/AdventureQuests/KweebecVillage/AdventureQuests_VillageSkeletons{,Hunt,Report}.json`
- Lang keys `village-skeletons` in `Languages/*/adventurequests/kweebecvillage.lang`.

## Decision log

- 2026-11-17: variant of the spiders story with another monster (user). Skeletons wander day and night in the Forests, Autumn, Azure and Swamps environments (`Wander_Zone1_Tier2`, `Tier3`), in flocks of 2 or 3, hence the gate at 2 (agent's call).
- 2026-11-29: `CompassRange` 30, so the "quest to give" mark and the character's own icon show on the compass within 30 blocks (user).
- 2026-12-14: the reward waits for the player to come back to this character; the hand-in answer opens the thanks (user). Any NPC carrying this character takes the report, so the quest survives the death of its giver (agent's call).
- 2026-12-15: rewards raised so the quest pays more than it takes and gives a lot worth using; items named by the dialogues kept (user asked for the review, amounts are the agent's call).
