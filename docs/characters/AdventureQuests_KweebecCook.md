# AdventureQuests_KweebecCook

## Identity

- **Id:** `AdventureQuests_KweebecCook` (AdventureQuests pack), epithet "Village cook" / "Cuisinier du village".
- **Uniqueness:** none: any number of NPCs may carry it, each NPC living its own story with each player.
- **Carrier:** `Kweebec_Sapling`, `Kweebec_Sapling_Orange` and `Kweebec_Sapling_Pink`, overworld only (no instance).
- **Distribution:** `AdventureQuests_KweebecCook`: role filter, `World` `instance-.*` with `Not`, `NearCharacter` with `Not` on itself within 64 blocks, so a village gets at most one cook. `Priority` 10, above the Kweebec one-off characters, weight 1.
- **Name:** drawn from `AdventureQuests_KweebecNames`.

## Personality and voice

Proud of its broth, fussy about fresh ingredients, fond of the hungry guards it grumbles about, and at war with the cook next door.

- "The secret of a good broth is patience. The cook next door has none. You can taste it."
- "I'm stirring an empty pot so the guards think dinner is coming. Hurry."

## Wants

A village that never goes to bed hungry. The player grows from kitchen help to chef.

## Backstory and relations

The second tiered character after `AdventureQuests_KweebecFarmer` (`docs/character-tiers.md`): each cook NPC remembers what the player did for it alone.

## Quests and rewards

- Tier 1, the pot, drawn among the quests not yet succeeded with this NPC, always offered. Each is a `Composite` of a fresh harvest (`*Harvest`), then a `Deliver` to `GiverNpc` (`*Give`) locked while that harvest runs, so items already in the bag do not skip it:
  - `AdventureQuests_VillageEmptyPot`: pick 6 `Mushrooms` by hand (`InteractivelyPickup`); reward 3 `Food_Kebab_Mushroom`.
  - `AdventureQuests_CookFirewood`: cut trees and pick up 6 `Wood_Trunk` (`PickupItem`, `AntiAbuse`); reward 2 `Food_Kebab_Vegetable`.
  - `AdventureQuests_CookBerries`: pick 10 `Plant_Fruit_Berries_Red` by hand (`InteractivelyPickup`); reward 2 `Food_Salad_Berry`.
  - `AdventureQuests_CookEggs`: pick up 4 `Food_Egg` (`PickupItem`, `AntiAbuse`) from nests or hens; reward 4 `Food_Bread`.
- Tier 2, the pantry, opens after two different pot quests for this cook:
  - `AdventureQuests_VillageStolenCheese`: recover 4 `Food_Cheese` from mice (50% chance, guaranteed after 3) and return them for 3 apple pies and 30 essences of life.
  - `AdventureQuests_CookWheat`: take the cook's 20 essences of life to any Kweebec farmer. The trade pays 20 wheat to bring back for 3 dough.
  - `AdventureQuests_CookSkewers`: cook and deliver 3 meat skewers for 10 salt and 10 spices.
  - `AdventureQuests_CookSpices`: prepare and deliver 2 spices for 6 dough.
  - `AdventureQuests_CookCheese`: make and deliver 2 cheeses for a Caesar salad.
- Tier 3, the oven, opens after two different pantry quests:
  - `AdventureQuests_VillagePies`: bring 2 `Ingredient_Dough` and 2 `Plant_Crop_Pumpkin_Item` for 2 `Food_Pie_Pumpkin` and its recipe.
  - `AdventureQuests_CookApplePies`: the apple pie recipe on acceptance, then bake and deliver 2 `Food_Pie_Apple` for 6 copper ingots.
  - `AdventureQuests_CookMeatPies`: the meat pie recipe on acceptance, then bake and deliver 2 `Food_Pie_Meat` for 6 iron ingots.
- Tier 4, the feast, opens after two different oven quests:
  - `AdventureQuests_VillageStolenRecipes`: recover 3 `Deco_Scroll` from Trorks (25% chance) and return them for grandmother's Caesar salad recipe and 10 iron ingots.
  - `AdventureQuests_CookFeast`: deliver 2 `Food_Bread`, 3 `Food_Kebab_Meat`, 2 `Food_Salad_Mushroom` and 1 `Food_Cheese` for 10 iron ingots, 100 essences of life and 2 meat pies.
- After two different feast quests, the pot, the pantry and the feast repeat with weights 1, 2 and 4. The oven quests and both stolen stories are offered at their tier's weight only until they succeed once. Every acceptance starts a 20-minute real-time delay for this cook.
- Every quest title names the cook (`{giver}`).

## Assets

- `OpenDialogues/Characters/AdventureQuests/KweebecVillage/AdventureQuests_KweebecCook.json`
- `OpenDialogues/CharacterDistributions/AdventureQuests/KweebecVillage/AdventureQuests_KweebecCook.json`
- `OpenDialogues/Routers/AdventureQuests/KweebecVillage/AdventureQuests_KweebecCook{,Tier1,Tier2,Tier3,Tier4,Ongoing}.json`: entry, one per tier, after the last tier.
- `OpenDialogues/Dialogues/AdventureQuests/KweebecVillage/AdventureQuests_Cook*.json`: one intro per quest, `Tier{1,2,3,4}{Accepted,Waiting,Thanks}`, `SmallTalk`; `AdventureQuests_Village{EmptyPot,StolenCheese,Pies,StolenRecipes}Intro.json` for the quests moved from one-off characters.
- `OpenQuests/Quests/AdventureQuests/KweebecVillage/AdventureQuests_Cook{Firewood,Berries,Eggs}{,Harvest,Give}.json`, `AdventureQuests_VillageEmptyPot{,Harvest,Give}.json`
- In the same quest folder: `AdventureQuests_Cook{Skewers,Spices,Cheese}{,Craft,Give}.json`, `AdventureQuests_CookWheat{,Trade,Give}.json`, `AdventureQuests_VillageStolenCheese{,Loot,Give}.json`, `AdventureQuests_Cook{ApplePies,MeatPies}{,Craft,Give}.json`, `AdventureQuests_VillagePies.json`, `AdventureQuests_CookFeast.json`, `AdventureQuests_VillageStolenRecipes{,Loot,Give}.json`.
- Lang keys `cook`, `village-stolen-cheese`, `village-empty-pot`, `village-pies` and `village-stolen-recipes` in `Languages/*/adventurequests/kweebecvillage.lang`.

## Decision log

- 2026-12-15: one cook gathers the cooking stories in four tiers, released one by one; carried by the three sapling roles so most villages get one (user).
- 2026-12-15: "The empty pot" joins tier 1 with its quest id, its one-off character `AdventureQuests_KweebecEmptyPot` removed and the sproutling distribution's empty weight shrunk to keep its share. It no longer pays the Caesar salad recipe, kept for tier 4 (user).
- 2026-12-15: the stolen cheese and stolen recipes stories will join the cook in tiers 2 and 4 (user).
- 2026-12-15: the cook asks for fresh ingredients, so each tier 1 quest starts with gathering them before the delivery opens (user).
- 2026-12-15: 4 eggs, though a hen lays one every 36 to 48 game hours and village nests do not refill: the player may keep hens or look beyond the village (user).
- 2026-12-15: the delivery waits for no harvest `InProgress`, not for one `Successful`: successes are counted for life, so a repeated quest would open its delivery at once.
- 2026-12-15: reward raised so the quest pays more than it takes (user asked for the review, amounts are the agent's call).
- 2026-12-15: the pantry uses the approved rewards above. Wheat never pins because a village may lack a farmer. Each return waits until the first step stops running, including on repeats.
- 2026-12-15: retired the flustered baker and its standalone distribution. The cheese quest and both steps keep their IDs and types. When OpenDialogues revokes the old identity, a running delivery bound to that NPC fails, including on later load. It does not transfer to a cook. The player can take the story again from a cook.

- 2026-12-16: each guard now asks for the leftovers. The cook insists on serving one skewer per guard to make the trick clear (user).
- 2026-12-18: the oven uses the approved rewards. The pumpkin pies keep their quest id and `Deliver` type and only target `GiverNpc`; the busy baker and its orange sapling entry are retired, the blank weight going from 4 to 3. A delivery running for the old baker fails like the stolen cheese one did.
- 2026-12-18: after the oven, an oven quest the player has not yet succeeded with this cook stays on offer, so the third recipe is never lost; once succeeded it is not offered again, as planned for the post-feast draw.
- 2026-12-18: the feast uses the approved rewards. The stolen recipes keep their quest ids and types; the delivery targets `GiverNpc` and waits for the Trork hunt to stop running, and the recipe choice gives way to the Caesar salad recipe. The robbed cook, its own distribution and its sheet are retired. A delivery running for the old character fails like the other moved stories.
- 2026-12-18: after the feast, the stolen cheese no longer repeats: like the oven and the stolen recipes, it is offered only until it succeeds once with this cook.
- 2026-12-18: one thanks line serves both feast quests, so it praises the player's path rather than the table.
