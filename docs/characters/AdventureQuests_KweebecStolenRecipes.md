# AdventureQuests_KweebecStolenRecipes

## Identity

- **Id:** `AdventureQuests_KweebecStolenRecipes` (AdventureQuests pack), epithet "Robbed cook" / "Cuisinier volé".
- **Uniqueness:** none: any number of NPCs may carry it, one story each.
- **Carrier:** `Kweebec_Sapling_Orange`, overworld Kweebec villages only.
- **Distribution:** `AdventureQuests_KweebecStolenRecipes`, its own distribution: role filter, weight 1 against an empty weight 13, so a story branch never conflicts with another.
- **Name:** drawn from `AdventureQuests_KweebecNames`.

## Personality and voice

A cook who guards its family recipes jealously and only trusts the player because the Trorks left it no choice.

- "Trorks! Three nights ago they broke into my kitchen and ran off with my grandmother's recipe scrolls."
- "I've tried cooking from memory. The soup disagreed."

## Wants

Trorks raided a Kweebec cook's kitchen and stole the family's old recipe scrolls before vanishing into the wild.

## Backstory and relations

One of the random village stories: the NPC lives this one incident, then stays a plain villager for the player who helped.

## Quests and rewards

`AdventureQuests_VillageStolenRecipes` (`Composite`: `AdventureQuests_VillageStolenRecipesLoot`, `LootNpc` 3 `Deco_Scroll` from `Trork` chance 0.25, no guarantee; then `AdventureQuests_VillageStolenRecipesGive`, `Deliver` them to this character), offered by the intro's accept answer.
Reward: one recipe of the player's choice among apple pie, meat pie, pumpkin pie and Caesar salad, copied out from the recovered scrolls.

## Assets

- `OpenDialogues/Characters/AdventureQuests/KweebecVillage/AdventureQuests_KweebecStolenRecipes.json`
- `OpenDialogues/Routers/AdventureQuests/KweebecVillage/AdventureQuests_KweebecStolenRecipes.json`: intro until the quest runs or succeeded, waiting while it runs, thanks after.
- `OpenDialogues/Dialogues/AdventureQuests/KweebecVillage/AdventureQuests_VillageStolenRecipes{Intro,Waiting,Thanks}.json`
- `OpenQuests/Quests/AdventureQuests/KweebecVillage/AdventureQuests_VillageStolenRecipes{,Loot,Give}.json`
- `OpenDialogues/CharacterDistributions/AdventureQuests/KweebecVillage/AdventureQuests_KweebecStolenRecipes.json`
- Lang keys `village-stolen-recipes` in `Languages/*/adventurequests/kweebecvillage.lang`.

## Decision log

- 2026-11-20: catalogue idea 23 with a cook sapling instead of the Elder (absent from villages); the stolen pages drop as decoration (Deco_Scroll) and the reward is the real learnable recipe, by choice; the goblins fled days ago, so no goblin needs to be nearby (user).
- 2026-12-01: Trorks replace the goblins, so the story differs from the looted cart; chance 0.25 with no guarantee makes it harder (user).
