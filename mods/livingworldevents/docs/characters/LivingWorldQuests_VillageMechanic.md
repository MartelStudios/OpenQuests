# Rivet, Village Mechanic

Identity `LivingWorldQuests_VillageMechanic`. One living carrier across the universe, drawn on a sapling of the `Kweebec_Civilian` group standing in an early Zone 1 Kweebec village (biomes `Plains_Birch_Kweebec` and `Plains_Smooth_Kweebec`), outside instances. The distribution leaves existing interactions in place.

Rivet is Sprocket’s cousin. He learned to diagnose a drill by ear and still worries when it stops. He values working tools and pays in ore salvaged from worn drill heads.

Sample line: “My cousin Sprocket says a queen sleeps underneath his drills. When she wakes, the whole shaft rattles. I need a look at one of her glands.”

## Personality

- Wants Sprocket to come home early once in a while, with a working drill and daylight left to eat outside.
- A rattle worries him, silence worries him more. He leaves a meal half eaten over a sound nobody else heard.
- Taps worn drill heads with a knuckle and calls a thin note “hollow underneath”, about metal or about a shaft.
- Lent Brindle tools for the path. Brindle returns them clean, and Rivet always crouches to look at the roots Brindle reports.
- Once a drill went quiet and he had no way to call Sprocket. A Tinkerer’s Flare is the signal Sprocket watches for above the treetops; he wants one by his door.

## Commissions

- `LivingWorldQuests_MechanicGland` Show a Brood Gland to Rivet, who looks and hands it back. Reward: 2 × `LWE_Tinkerers_Flare`.
- `LivingWorldQuests_MechanicFlare` Trade a Tinkerer’s Flare to Rivet for one of Sprocket’s spare lamps. Reward: 1 × `LWE_Tinkerers_Lamp`.

## Assets

The character and router share its ID. The distribution is `LivingWorldQuests_KweebecLegends`. Dialogues use the commission ID with Offer, Waiting, Ready, Handoff or Thanks suffixes as applicable.

## Decisions

Use a persistent village identity and show the next offer after the preceding commission succeeds. Delivery offers acknowledge carried items; the handoff accepts what the player has brought, then reopens the router so the next stage follows at once.

- Reacts to a drill defense. While one runs in the player’s world (`LivingWorldQuestsRunActive`), `LivingWorldQuests_MechanicDrillAlarm` opens first, worried, and points to the drill. Same pattern as Yselle: a 10 minute `Cooldown` on the dialogue, and its first answer reopens the router so commissions stay reachable.
- 2026-11-30: a proof is shown, not taken. His `Deliver` quests set `Take: false` and `Partial: false`, so the handoff opens only once every piece is carried, and trophies and Awakening ingredients stay with the player.
- 2026-11-30: rewards are things to use, not gold: an item tied to the character or a rare material, and a commission that takes an item gives back more than it costs.
- 2026-11-30: moved from a Feran civilian to a sapling of an early Zone 1 Kweebec village, where the events start and the village lore fits. A world that already placed the character on a Feran keeps that carrier until it dies or `/ocharacters` frees the claim.
- 2026-11-30: the distribution draws with `Priority` 20, before Adventure Quests on the same NPCs, so the first village a player finds has both packs (rule in `docs/AGENT-NOTES.md`).
