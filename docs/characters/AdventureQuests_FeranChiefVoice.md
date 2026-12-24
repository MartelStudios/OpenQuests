# AdventureQuests_FeranChiefVoice

## Identity

- **Id:** `AdventureQuests_FeranChiefVoice` (AdventureQuests pack), epithet "Voice of the chief" / "Voix du chef".
- **Carrier:** `Feran_Civilian`, overworld Feran camps only. The chieftain hut holds one civilian, but no role marks the chief, so any civilian may carry it.
- **Distribution:** its own file, role filter, weight 1 against an empty weight 13.
- **Name:** drawn from `AdventureQuests_FeranNames`.

## Wants

Turn a stranger who keeps walking the camp's sand into a sworn friend.

## Quests and rewards

`AdventureQuests_CampChiefVoice` (`Composite`: `AdventureQuests_CampChiefVoiceGift`, `Deliver` 5 `Ingredient_Chitin_Sturdy` to this character, then `AdventureQuests_CampChiefVoiceOath`, `Dialogue` answer `Oath` of its waiting dialogue, offered once the gift is delivered).
Reward: 1 `Deco_Bone_Skulls_Feran`, 2 `Furniture_Feran_Torch` and 5 `Ingredient_Bar_Gold`.

## Decision log

- 2026-11-18: no chief role exists, so a civilian speaks for the chief (user approved the idea).

- 2026-11-29: `CompassRange` 30, so the "quest to give" mark and the character's own icon show on the compass within 30 blocks (user).
- 2026-12-15: small lots raised to what one recipe or bench upgrade takes, after the reward guide (agent's call).
