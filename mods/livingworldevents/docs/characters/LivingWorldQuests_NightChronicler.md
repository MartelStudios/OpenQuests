# Yselle, Archivist

Identity `LivingWorldQuests_NightChronicler`. One living carrier across the universe, drawn on a sapling of the `Kweebec_Civilian` group standing in an early Zone 1 Kweebec village (biomes `Plains_Birch_Kweebec` and `Plains_Smooth_Kweebec`), outside instances. The distribution leaves existing interactions in place.

Yselle keeps a ledger of the Blood Moons. She speaks in images from her notes, and wants physical evidence before she gives a legend a date. She trusts the armorer to recognize marks on old metal.

Sample line: “On a Blood Moon, if the last lantern goes out before dawn, the Tyrant comes. Bring me its skull for the ledger, and I’ll give that story a date.”

The legend: during a Blood Moon every household keeps a lantern lit all night. If the last one goes out before sunrise, the Tyrant steps out of the dark in the last hour before dawn.

## Personality

- Wants the people who sat up through a Blood Moon to recognize it when the account is read aloud.
- Distrusts a story that sounds too clean, her own notes included. Once a sentence sounds right, she makes herself check where it came from.
- Asks which lamp was burning before she asks what anyone saw. Writes what the light did first and the hour in the margin later.
- Brings old metal to Sena and asks which marks came from a hammer and which from a blow.
- One account in the ledger is hers and unsigned. Doubting the legend, she blew out the last lantern before dawn on a Blood Moon to see. The Tyrant came, the village fought until sunrise, and everyone blames the oil. She hid and did not open when someone knocked: it was Tavin.

## Commissions

- `LivingWorldQuests_ChroniclerSkull` Show a Tyrant’s Skull to Yselle, who looks and hands it back. Reward: 1 × `LWE_BloodMoon_Omen`.
- `LivingWorldQuests_ChroniclerIchor` Show Herald’s Ichor to Yselle, who looks and hands it back. Reward: 1 × `LWE_Tyrant_Heart`.
- `LivingWorldQuests_ChroniclerPage` Hear her confession, then ask Tavin what he saw (a Dialogue quest answered at Tavin). Grants the next one.
- `LivingWorldQuests_ChroniclerKnock` Tell Yselle that Tavin knocked (a Dialogue quest answered at Yselle).
- `LivingWorldQuests_ChroniclerLamp` Deliver a Tinkerer’s Lamp that Yselle trades for the charm she wore through every red night, a light on the square nobody can blow out. She signs the page and writes Tavin’s name under hers. Reward: 1 × `LWE_Blood_Charm`.

## Assets

The character and router share its ID. The distribution is `LivingWorldQuests_KweebecLegends`. Dialogues use the commission ID with Offer, Waiting, Ready, Handoff or Thanks suffixes as applicable.

## Decisions

Use a persistent village identity and show the next offer after the preceding commission succeeds. Delivery offers acknowledge carried items; the handoff accepts what the player has brought, then reopens the router so the next stage follows at once.

- Reacts to the Blood Moon. The eve of a certain Blood Moon (`LivingWorldQuestsForecast`, `Called` or `Overdue`) opens `LivingWorldQuests_ChroniclerBloodMoonTonight`, and a running one `LivingWorldQuests_ChroniclerBloodMoonRunning` (she is writing it down as it happens). Sample line: “Not now, I’m writing: the moon is red, the road is empty, the lanterns are holding.”
- The two lines sit first in her router, each gated by a `Cooldown` on its own dialogue (30 and 10 minutes), and their first answer reopens the router. The cooldown starts at the opening, so the reopened router falls through to her usual routes and commissions stay reachable.
- 2026-11-30: a proof is shown, not taken. Her `Deliver` quests set `Take: false` and `Partial: false`, so the handoff opens only once every piece is carried, and trophies and Awakening ingredients stay with the player.
- 2026-11-30: rewards are things to use, not gold: an item tied to the character or a rare material, and a commission that takes an item gives back more than it costs.
- 2026-11-30: moved from a Feran civilian to a sapling of an early Zone 1 Kweebec village, where the events start and the village lore fits. A world that already placed the character on a Feran keeps that carrier until it dies or `/ocharacters` frees the claim.
- 2026-11-30: the distribution draws with `Priority` 20, before Adventure Quests on the same NPCs, so the first village a player finds has both packs (rule in `docs/AGENT-NOTES.md`).
