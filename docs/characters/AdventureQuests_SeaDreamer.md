# AdventureQuests_SeaDreamer

## Identity

- **Id:** `AdventureQuests_SeaDreamer` (AdventureQuests pack), Ondel, epithet "Young dreamer" / "Jeune rêveur".
- **Uniqueness:** `Alive`: one per world, drawn again if he dies. The quests aim at the character, so they go on with the next Ondel.
- **Carrier:** any `Kweebec_Sapling*` (group `Kweebec_Civilian`), overworld Kweebec villages only. He looks like an ordinary villager: the elder model does not spawn in villages.
- **Distribution:** `AdventureQuests_SeaDreamer`, `Priority` 5: after the village cook (10), before the one-off stories (0). Once he is held, the distribution has nobody to give and the other villagers draw their own stories.
- **Name:** fixed.

## Personality and voice

A young Kweebec who hears what nobody else does, gentle, a little absurd, never sad about it.

- "Shh... listen. No, not the forest. Behind the forest. Can't you hear it?"
- "I made one out of bark, once. It sailed beautifully, all the way to the bottom of the trough."

## Wants

To know what the sea is like. He is too young to go on an adventure, so he needs someone to see it for him.

## Backstory and relations

He holds a conch to his ear every evening. Once the player tells him the voyage, he gives the conch away: he has the story now, and retells it to the other saplings with taller waves.

## Quests and rewards

Chapter `AdventureQuests_SeaDream`, "Setting sail" / "Prendre le large", in the Adventure group:

1. `AdventureQuests_SeaDream` (`Dialogue`): hear his dream and accept.
2. `AdventureQuests_SeaBoat` (`Craft`): craft a wooden boat, 20 logs and 1 iron ingot at the workbench.
3. `AdventureQuests_SeaVoyage` (`Composite`: `AdventureQuests_SeaVoyageSail`, `AdventureQuests_SeaVoyageReport`): sail 500 blocks, at the helm or as a passenger, then tell him.

Reward: his conch, 2 pumpkin pies and 3 iron ingots for the next crossing. A player who abandons a step takes it back from him.

## Assets

- `OpenDialogues/{Characters,CharacterDistributions,Routers}/AdventureQuests/SeaDream/AdventureQuests_SeaDreamer.json`
- `OpenDialogues/Dialogues/AdventureQuests/SeaDream/AdventureQuests_SeaDreamer*.json`
- `OpenQuests/Quests/AdventureQuests/SeaDream/AdventureQuests_Sea*.json`
- `OpenQuests/Chapters/AdventureQuests/AdventureQuests_SeaDream.json`
- `Languages/*/adventurequests/seadream.lang`

## Decision log

- 2026-12-11: chapter "Prendre le large" decided: the dream, the first boat, the open water (user).
- 2026-12-23: written with the openquests-author skill as its field test, kept aside to be played in game before any release. `Sail` rather than `Row`, so a passenger holding the quest progresses too. A lake counts: no quest type knows the sea.
- 2026-12-24: Ondel is young, not old: too young to leave the village, and the player goes on the adventure for him (user). His lines never gender the player (user).
