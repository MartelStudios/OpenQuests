# Mado, Robbed Merchant

Identity `LivingWorldQuests_RobbedMerchant`. One living carrier across the universe, drawn on the shopkeeper (`Kweebec_Merchant`) of an early Zone 1 Kweebec village (biomes `Plains_Birch_Kweebec` and `Plains_Smooth_Kweebec`), outside instances, whose hitbox no block buries. The distribution overrides the shop the role opens on F.

Mado sells provisions and is saving to replace his wagon. He numbers everything on his shelves and knows the stitching on his missing sack. He breaks into jokes when embarrassed.

Sample line: “A goblin lifted my savings while I was counting sacks of flour. Three bars of gold would let me pay the wagoner this week.”

## Personality

- Wants a wagon of his own again so he can name the day a delivery comes in and mean it.
- Jokes when he needs help, then has to ask twice because the first time sounded like a joke.
- Numbers every shelf, even the empty ones. Gives a joke the same precise delivery as a price.
- Still sets aside the heel of the bread for Tavin, who used to escort his wagon and eat it one-handed on the road.
- Paid for the blue thread out of his own till and entered it in the book.

## Commissions

- `LivingWorldQuests_MerchantGold` Deliver 3 Gold Bars to Mado. Reward: 1 × `LWE_Seed_Pouch`.
- `LivingWorldQuests_MerchantSack` Deliver a Stolen Sack to Mado. Reward: 5 × `Ingredient_Bar_Gold` and a choice of 3 × `LWE_Moonstone`, 3 × `LWE_Chitin_Plate` or 2 × `LWE_Heartwood`.

## Assets

The character and router share its ID. The distribution is `LivingWorldQuests_MerchantLegends`. Dialogues use the commission ID with Offer, Waiting, Ready, Handoff or Thanks suffixes as applicable.

## Decisions

Use a persistent village identity and show the next offer after the preceding commission succeeds. Delivery offers acknowledge carried items; the handoff accepts what the player has brought, then reopens the router so the next stage follows at once.
- 2026-11-30: rewards are things to use, not gold: an item tied to the character or a rare material, and a commission that takes an item gives back more than it costs.
- 2026-11-30: moved from a Feran civilian to a village shopkeeper, since he sells provisions. Taking F over hides the role's barter, so every dialogue of his offers "Let me see your shelves", which opens the same `Kweebec_Merchant` shop and stock. A world that already placed him on a Feran keeps that carrier until it dies or `/ocharacters` frees the claim.
- 2026-11-30: the distribution draws with `Priority` 20, before Adventure Quests on the same NPCs, so the first village a player finds has both packs (rule in `docs/AGENT-NOTES.md`).
- 2026-11-30: the Ready route checks every item of the commission at its full quantity, so Ready means the handoff will succeed. The `Delivery` dialogue condition only reads a running delivery, and Ready comes before the quest is accepted, so it stays on `Inventory` checks.
