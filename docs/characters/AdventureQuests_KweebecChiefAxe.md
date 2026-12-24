# AdventureQuests_KweebecChiefAxe

## Identity

- **Id:** `AdventureQuests_KweebecChiefAxe` (AdventureQuests pack), epithet "Legend teller" / "Conteur de légendes".
- **Uniqueness:** none: any number of NPCs may carry it, one story each.
- **Carrier:** `Kweebec_Sproutling`, overworld Kweebec villages only.
- **Distribution:** `AdventureQuests_KweebecChiefAxe`, its own distribution: role filter, weight 1 against an empty weight 13, so a story branch never conflicts with another.
- **Name:** drawn from `AdventureQuests_KweebecNames`.

## Personality and voice

A sproutling who tells and retells the legend of the Trork chieftain, half scared, half thrilled.

- "Have you heard of the Trork chieftain? They say his stone axe has never missed. The grown-ups tell it to scare us at bedtime."
- "I told everyone you'd bring it. Please bring it."

## Wants

A young Kweebec swears the Trork chieftain of the bedtime stories is real, and wants his stone axe to prove it to the whole village.

## Backstory and relations

One of the random village stories: the NPC lives this one incident, then stays a plain villager for the player who helped.

## Quests and rewards

`AdventureQuests_VillageChiefAxe` (`Composite`: `AdventureQuests_VillageChiefAxeLoot`, `LootNpc` 1 `Weapon_Axe_Stone_Trork` from `Trork_Chieftain` chance 1; then `AdventureQuests_VillageChiefAxeGive`, `Deliver` them to this character), offered by the intro's accept answer.
Reward: 8 heavy leathers and 4 cindercloth scraps, the whole treasure the sproutling hoarded under its bed.

## Assets

- `OpenDialogues/Characters/AdventureQuests/KweebecVillage/AdventureQuests_KweebecChiefAxe.json`
- `OpenDialogues/Routers/AdventureQuests/KweebecVillage/AdventureQuests_KweebecChiefAxe.json`: intro until the quest runs or succeeded, waiting while it runs, thanks after.
- `OpenDialogues/Dialogues/AdventureQuests/KweebecVillage/AdventureQuests_VillageChiefAxe{Intro,Waiting,Thanks}.json`
- `OpenQuests/Quests/AdventureQuests/KweebecVillage/AdventureQuests_VillageChiefAxe{,Loot,Give}.json`
- `OpenDialogues/CharacterDistributions/AdventureQuests/KweebecVillage/AdventureQuests_KweebecChiefAxe.json`
- Lang keys `village-chief-axe` in `Languages/*/adventurequests/kweebecvillage.lang`.

## Decision log

- 2026-11-20: new loot story, a hunting trophy: only the Trork chieftain drops the axe, chance 1, so the proof is the hunt itself; no chieftain needs to be nearby (user).
- 2026-12-03: reward raised to 5 heavy leathers and 1 cindercloth scrap, toward an adamantite sword, to match the chieftain fight (user).
- 2026-12-15: rewards raised so the quest pays more than it takes and gives a lot worth using; items named by the dialogues kept (user asked for the review, amounts are the agent's call).
