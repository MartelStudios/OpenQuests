# Brindle, Kweebec Scout

Identity `LivingWorldQuests_KweebecScout`. One living carrier across the universe, drawn on a sapling of the `Kweebec_Civilian` group standing in an early Zone 1 Kweebec village (biomes `Plains_Birch_Kweebec` and `Plains_Smooth_Kweebec`), outside instances. The distribution leaves existing interactions in place.

Brindle scouts paths between the village and its young trees. He measures distance by shade and wants new roots to catch along the bare stretches. The village mechanic has lent him tools.

Sample line: “The turn in the path needs shade. Living sap will help the roots settle, and a potted sapling can put down the first ones.”

## Personality

- Wants the little trees to learn the way home by the places they like to stop.
- Walks at a scout’s pace when worried, then has to go back for everyone.
- Measures a stretch in shade: “two shades”, “one long sun”. With little ones along, the count includes the rests.
- Borrows Rivet’s tools and brings them back clean, with a twig through each handle for the next trip.
- Has already picked a spot to sit at the bare turn once the leaves grow over it.

## Commissions

- `LivingWorldQuests_ScoutSapling` Deliver 5 Living Sap and a Potted Sapling to Brindle. Reward: 2 × `LWE_Elders_Acorn`.

## Assets

The character and router share its ID. The distribution is `LivingWorldQuests_KweebecLegends`. Dialogues use the commission ID with Offer, Waiting, Ready, Handoff or Thanks suffixes as applicable.

## Decisions

Use a persistent village identity and show the next offer after the preceding commission succeeds. Delivery offers acknowledge carried items; the handoff accepts what the player has brought, then reopens the router so the next stage follows at once.
- 2026-11-30: rewards are things to use, not gold: an item tied to the character or a rare material, and a commission that takes an item gives back more than it costs.
- 2026-11-30: the Ready route checks every item of the commission at its full quantity, so Ready means the handoff will succeed. The `Delivery` dialogue condition only reads a running delivery, and Ready comes before the quest is accepted, so it stays on `Inventory` checks.
- 2026-11-30: back in the game. He shares `LivingWorldQuests_KweebecLegends` with Yselle and Rivet (`Priority` 20), and offers his commission only while Living World Events has its Kweebec Saplings event on (`LivingWorldQuestsEventEnabled`).
- 2026-11-30: a distribution cannot follow the event setting, so Brindle is drawn whether the event is on or off. Off, he walks his paths alone (`LivingWorldQuests_ScoutPath`) and offers nothing. Switched off after he was drawn, he keeps his NPC: an accepted commission stays open, its Waiting line and handoff still work since the player may already carry the sap and the sapling, and a finished one keeps its Thanks.
- 2026-12-10: a won rescue gives a Potted Sapling only 3 times in 10 since Living World Events 1.13. The commission still asks for one, since he plants it at the turn, and his Waiting line says not every rescue brings one.
