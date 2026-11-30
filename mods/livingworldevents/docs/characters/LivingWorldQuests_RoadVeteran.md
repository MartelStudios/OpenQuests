# Tavin, Road Veteran

Identity `LivingWorldQuests_RoadVeteran`. One living carrier across the universe, drawn on a patrolling Razorleaf guard (`Kweebec_Razorleaf_Patrol`) of an early Zone 1 Kweebec village (biomes `Plains_Birch_Kweebec` and `Plains_Smooth_Kweebec`), outside instances. The distribution leaves existing interactions in place.

Tavin used to escort wagons, including Mado’s. He gives advice in short, practical sentences and wants drivers to be able to use the road again.

Sample line: “Look for the brute who calls the charge. Drop that one, and the next wagon has a chance.”

## Personality

- Wants drivers to worry about axles and weather again, not ambushes.
- Still walks on the ditch side of any path, and still checks the road before noon out of habit.
- Gives directions by what a driver can see from the seat. Short orders, the reason only if asked.
- Rode escort for Mado. Sena repairs his old harness and leaves the buckle where his stiff hand can reach it.
- Misses the easy stretches where he took the reins while Mado ate, the only miles when neither had much to say.
- On the last Blood Moon he ran for the last lit window, Yselle’s, as it went out. He knocked, nobody opened, and he spent the night in the ditch under it: hence the ditch side and the stiff hand. He thought the house was empty and blames no one.

## Commissions

- `LivingWorldQuests_VeteranCaptain` Kill an ambush bandit captain for Tavin. Reward: 1 × `LWE_Leafstep_Shoes`.
  Offered once the chronicle quest `LivingWorldQuests_RoadCaptain` is done; until then his router gives the Waiting advice.

During Yselle’s `LivingWorldQuests_ChroniclerPage` his router opens his account of that night first. Once her lamp burns on the square, his closing line says he walks the middle of the road again.

## Assets

The character and router share its ID. The distribution is `LivingWorldQuests_RazorleafLegends`. Dialogues use the commission ID with Offer, Waiting, Ready, Handoff or Thanks suffixes as applicable.

## Decisions

Use a persistent village identity and show the next offer after the preceding commission succeeds. Delivery offers acknowledge carried items; the handoff accepts what the player has brought, then reopens the router so the next stage follows at once.

Tavin's captain is a follow-up of the ambush chronicle (2026-11-29): the chronicle's `LivingWorldQuests_RoadCaptain` counts the first Brute, and Tavin only asks for one once it is done, so no single kill pays both quests.
- 2026-11-30: rewards are things to use, not gold: an item tied to the character or a rare material, and a commission that takes an item gives back more than it costs.
- 2026-11-30: moved from a Feran civilian to an early village's patrolling Razorleaf, a guard on his round like the escort he was. The patrol role keeps him off the base `Kweebec_Razorleaf` that Adventure Quests draws on. A world that already placed him on a Feran keeps that carrier until it dies or `/ocharacters` frees the claim.
- 2026-11-30: the distribution draws with `Priority` 20, before Adventure Quests on the same NPCs, so the first village a player finds has both packs (rule in `docs/AGENT-NOTES.md`).
