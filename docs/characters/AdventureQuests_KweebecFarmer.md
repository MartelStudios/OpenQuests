# AdventureQuests_KweebecFarmer

## Identity

- **Id:** `AdventureQuests_KweebecFarmer` (AdventureQuests pack), epithet "Village farmer" / "Fermier du village".
- **Uniqueness:** none: any number of NPCs may carry it, each NPC living its own story with each player.
- **Carrier:** `Kweebec_Sproutling`, overworld only (no instance).
- **Distribution:** `AdventureQuests_KweebecFarmer`: role filter, `World` `instance-.*` with `Not`, `NearCharacter` with `Not` on itself within 64 blocks, so a village gets at most one farmer. `Priority` 10, above the Kweebec one-off characters, weight 1.
- **Name:** drawn from `AdventureQuests_KweebecNames`.

## Personality and voice

- "My aubergines are ripe, and my back is not what it was."
- "The crops won't pick themselves. Well, I hope not, that would be frightening."

## Wants

A garden that never lies bare: harvested when ripe, sown again right after.

## Backstory and relations

The first tiered character (`docs/character-tiers.md`): each farmer NPC remembers what the player did for it alone, through dialogue histories and quests scoped to the NPC.

## Quests and rewards

- Tier 1, drawn among the quests not yet succeeded with this NPC: `AdventureQuests_FarmerBring{Hoe,Bucket}` (`Deliver`, always offered) and one harvest per crop found ripe in Kweebec village prefabs, `AdventureQuests_FarmerHarvest{Aubergine,Pumpkin,Lettuce,Onion}` (1 crop), `{Cauliflower,Carrot,Cotton,Wheat}` (2), `Potato` (3) (`Composite`: `…Harvest`, `InteractivelyPickup` offered only with that many ripe crops within 30 blocks, then `…Give`, the crops delivered to him from `FarmerTier1Waiting`, which opens `FarmerTier1Thanks`; reward 1 eternal seed of the crop and a dish made of it: 1 `Food_Pie_Pumpkin` for the pumpkin, 3 `Food_Bread` for the wheat, 2 `Food_Salad_Berry` for the lettuce, 4 `Food_Kebab_Vegetable` for the aubergine, carrot and cauliflower, 2 `Food_Kebab_Meat` for the onion and potato; 8 `Ingredient_Fabric_Scrap_Linen` for the cotton; the tools pay an eternal carrot or wheat seed and 1 or 2 `Tool_Fertilizer`), else a bare-garden line.
- Tier 2, 20 minutes (real time) after accepting tier 1, drawn at random: `AdventureQuests_FarmerPlant{Potato,Onion,Cauliflower,Aubergine,Cotton,Lettuce,Pumpkin,Tomato}` (`PlaceBlock` 4 seeds, handed with the quest, then a report back to him, answer `Plant<Crop>` in `FarmerTier2Waiting`; reward 1 eternal seed of the crop and 2 `Tool_Fertilizer` (2 `Food_Pie_Pumpkin` for the pumpkin) or 50 `Ingredient_Life_Essence`), `AdventureQuests_VillageReplant` ("Before the frost", the same with carrots), `AdventureQuests_VillageWheat` (the same with wheat), each a `Composite` of the planting (`…Place`) then a report back to him (`…Report`, answer `Replant` or `Wheat` in `FarmerTier2Waiting`, which opens `FarmerTier2Thanks`) and `AdventureQuests_VillageSeeds` (`Deliver` 2 carrot, lettuce and pumpkin seeds; reward 4 `Furniture_Village_Planter` he has spare and 50 `Ingredient_Life_Essence`).
- Tier 3, tools, drawn the same way: `AdventureQuests_VillageSoggyHay` (craft and deliver 2 hay bales), `AdventureQuests_VillageScarecrow` (craft a scarecrow, place it within 30 blocks, then report back, answer `Scarecrow` in `FarmerTier3Waiting`), `AdventureQuests_VillageWateringCan` (craft and deliver a watering can), each rewarded with 6 `Ingredient_Bar_Copper` and 1 eternal seed of a crop absent from villages (corn, turnip, and rice for the watering can); `AdventureQuests_VillageBrokenHoe` (craft and deliver a copper hoe, the tier 1 hoe broken on a stone; reward 1 `Tool_Hoe_Iron` and 6 `Ingredient_Bar_Copper`); `AdventureQuests_FarmerSmashedPlanters` (`Deliver` 10 `Furniture_Village_Planter`, the 4 from "More seeds" bought back and 6 more; reward 50 `Ingredient_Bar_Iron`).
- Tier 4, the great blight: `AdventureQuests_VillageRuinedHarvest` (pick 4 carrots, 2 lettuces and 2 pumpkins, deliver them; reward 10 `Ingredient_Bar_Iron` (a pickaxe and a hatchet) and 50 `Ingredient_Life_Essence`) and `AdventureQuests_VillageBurrows` (hunt a fox, pick and deliver 5 carrots; reward 5 `Ingredient_Bar_Iron`, 50 `Ingredient_Life_Essence` and 4 `Ingredient_Leather_Light`).
- Every quest aims at the farmer who gave it (`GiverNpc`: a `NearCharacter` constraint, radius 30, or a delivery) and its title names him (`{giver}`, fallback "the farmer").

## Assets

- `OpenDialogues/Characters/AdventureQuests/KweebecVillage/AdventureQuests_KweebecFarmer.json`
- `OpenDialogues/CharacterDistributions/AdventureQuests/KweebecVillage/AdventureQuests_KweebecFarmer.json`
- `OpenDialogues/Routers/AdventureQuests/KweebecVillage/AdventureQuests_KweebecFarmer{,Tier1,Tier2,Tier3,Tier4,Ongoing}.json`: entry, one per tier, after the last tier.
- `OpenDialogues/Dialogues/AdventureQuests/KweebecVillage/AdventureQuests_Farmer*.json`: one intro per quest, `BareGarden`, `Tier{1,2,3,4}{Accepted,Waiting,Thanks}`, `SmallTalk`; `AdventureQuests_Village{Replant*,Wheat*,Seeds,SoggyHay,Scarecrow,WateringCan,BrokenHoe,RuinedHarvest,Burrows}Intro.json` for the quests moved from one-off characters.
- `OpenQuests/Quests/AdventureQuests/KweebecVillage/AdventureQuests_Farmer{BringHoe,BringBucket,Harvest*{,Harvest,Give},Plant*{,Plant,Report},SmashedPlanters}.json`, `AdventureQuests_Village{Replant,Wheat,Seeds,SoggyHay*,Scarecrow*,WateringCan*,BrokenHoe*,RuinedHarvest*,Burrows*}.json`
- Lang keys `farmer` in `Languages/*/adventurequests/kweebecvillage.lang`.

## Decision log

- 2026-11-22: one character for every farmer NPC, stories per NPC (`With: Npc`, `GivenBy: Npc`, `Target: GiverNpc`); the one-off farmer stories stay beside it with their own quests (user, spec "Tiered character stories").
- 2026-11-22: planting crops potato, onion and cauliflower, distinct from the replant story's carrots; tier delay 1200 s; thanks shown while the delay runs or until shown once, so a quest finished late is still thanked.
- 2026-11-24: "Before the frost" and "More seeds" move to tier 2 with their quest ids; their one-off characters `AdventureQuests_KweebecReplant` and `AdventureQuests_KweebecSeeds` are removed, and the sapling distribution's empty weight shrinks with them to keep its share. One release per tier (user).
- 2026-11-24: tier 3 holds the soggy hay, scarecrow and watering can quests, their one-off characters and distributions removed. Rewards rebalanced to copper and rarer eternal seeds; the watering can intro now starts from the bucket brought in tier 1. The ongoing draw leaves out the tools made once (hoe, bucket, scarecrow, watering can, the planters) and weighs each quest by its tier.
- 2026-11-24: "More seeds" pays 4 spare stone planters and 50 life essence, no seeds for a farmer short of them; tier 3 adds the smashed planters quest, buying those 4 back with 6 more for 50 iron bars, offered once (user).
- 2026-11-24: tier 4 holds the ruined harvest and foxes at the burrows quests, their one-off characters removed. Rewards rebalanced to iron and life essence; the rabbit keeper's rabbits become the farmer's.
- 2026-11-29: `CompassRange` 30, so the "quest to give" mark and the character's own icon show on the compass within 30 blocks (user).
- 2026-12-02: the last one-off farmers leave. "Snails" and "Heavy pumpkins" are removed, as they repeat the tier 1 harvests with more ripe crops than a village holds. The wheat sowing joins tier 2 with the tier 2 reward instead of flour, its bread left to a future cook. The copper hoe joins tier 3 as the sequel of the tier 1 hoe (user).
- 2026-12-04: tier 2 adds aubergine, cotton, lettuce, pumpkin and tomato plantings on the cauliflower model, reworked from one-off planting stories that were never merged; their flavour (merchant fruit, winter cloaks, rabbits, lantern night, red sauce) moves to the farmer (user).
- 2026-12-04: the watering can pays an eternal rice seed instead of tomato: rice grows in water, and tomato is now the tier 2 tomato planting reward (user).
- 2026-12-14: the reward waits for a return to the farmer: harvests end with giving him the crops he asked for, plantings (the eight `FarmerPlant*` included) and the scarecrow end with a report answer in the tier waiting dialogue, which opens the tier thanks (user).
- 2026-12-15: rewards raised so the quest pays more than it takes and gives a lot worth using; items named by the dialogues kept (user asked for the review, amounts are the agent's call).
- 2026-12-15: pumpkin pies, given by 35 quests of the pack, stay with the pumpkin quests only: each harvest pays a dish of its crop, each planting fertilizer. Copper and iron lots raised to what one tool takes (user asked to vary the pies, choices are the agent's call).
