# Sena, Armorer

Identity `LivingWorldQuests_Armorer`. One living carrier across the universe, with the `Feran_Civilian` group as its carrier pool, outside instances. The distribution leaves existing interactions in place.

Sena repairs traveling gear. She notices how metal bends, where people carry their weight, and what sort of work a tool was made to do. She takes commissions that let her study unfamiliar craft.

Sample line: “I want to see how a complete Warlord suit sits on the stand. The last piece I saw had deep ore worked right into the plate.”

## Personality

- Wants a repair to feel so natural that its owner forgets to favor the sore shoulder.
- Can spend half a morning on a clever joint while the traveler who needs it waits on the stool.
- Asks people to put their gear on before she asks where it hurts. Her first question is “Where does it pull?”
- Reads tool marks for Yselle, and asks for the metal itself because a sketch leaves out how deep a mark goes.
- Keeps her first walking staff under the bench. Its grip wore smooth a finger below the wrap.

## Commissions

- `LivingWorldQuests_ArmorerWarlord` Show the 4 early Warlord armor pieces to Sena, who looks and hands them back. Reward: 1 × `Weapon_Shield_Cobalt`.
- `LivingWorldQuests_ArmorerMoonfang` Show a Moonfang Staff to Sena, who looks and hands it back. Reward: 2 × `LWE_Tyrant_Heart`.

## Assets

The character and router share its ID. The distribution is `LivingWorldQuests_FeranLegends`. Dialogues use the commission ID with Offer, Waiting, Ready, Handoff or Thanks suffixes as applicable.

## Decisions

Use a persistent village identity and show the next offer after the preceding commission succeeds. Delivery offers acknowledge carried items; the handoff accepts what the player has brought, then reopens the router so the next stage follows at once.
- 2026-11-30: a proof is shown, not taken. Her `Deliver` quests set `Take: false` and `Partial: false`, so the handoff opens only once every piece is carried, and trophies and Awakening ingredients stay with the player.
- 2026-11-30: rewards are things to use, not gold: an item tied to the character or a rare material, and a commission that takes an item gives back more than it costs.
- 2026-11-30: stays on a Feran civilian while the other Legends move to a Kweebec village. `LivingWorldQuests_FeranLegends` now draws her alone, on one Feran in five.
- 2026-11-30: the Ready route checks every item of the commission at its full quantity, so Ready means the handoff will succeed. The `Delivery` dialogue condition only reads a running delivery, and Ready comes before the quest is accepted, so it stays on `Inventory` checks.
