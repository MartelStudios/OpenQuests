# AdventureQuests_KweebecFeranFriend

## Identity

- **Id:** `AdventureQuests_KweebecFeranFriend` (AdventureQuests pack), epithet "Friend of the Feran" / "Ami des Feran".
- **Carrier:** `Kweebec_Merchant`, its own distribution with `OverrideInteraction`, weight 1 against an empty weight 3. Its dialogues keep the barter shop.
- **Name:** drawn from `AdventureQuests_KweebecNames`.

## Wants

Send fresh produce to its friend the Feran salt trader, who sends salt back.

## Quests and rewards

- Gives `AdventureQuests_CampFreshRoad` (`Deliver`: the 4 `Plant_Crop_Pumpkin_Item` it hands over at accept, to `AdventureQuests_FeranSaltTrader`). Reward: 1 `Weapon_Sword_Bone` and 5 `Ingredient_Bar_Gold`.
- Receives `AdventureQuests_CampSaltRoad` from `AdventureQuests_FeranSaltTrader`.

## Decision log

- 2026-11-18: lang keys live in `ferancamp.lang` with the rest of the trade, so the branch touches no Kweebec lang line.
- 2026-11-22: the pumpkins wait for a successful salt road; before it, a short line about the salt not having arrived yet (user).
- 2026-11-29: `CompassRange` 30, so the "quest to give" mark and the character's own icon show on the compass within 30 blocks (user).
- 2026-12-15: small lots raised to what one recipe or bench upgrade takes, after the reward guide (agent's call).
