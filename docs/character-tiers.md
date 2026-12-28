# Tiered character stories

A pattern for AdventureQuests characters with a job or a function (farmer, merchant, chief) whose
story grows over several quests, while every village and camp keeps its one-off characters. The
Kweebec farmer (`AdventureQuests_KweebecFarmer`) is the worked example.

## Goal

- Every village or camp still offers small stories to discover, as today.
- A few characters with a job get depth: quests in tiers sorted by difficulty and reward rarity,
  several quests per tier, a real-time delay between offers, thanks that quote what the player did.
- Once the last tier is passed the relationship goes on: the character keeps offering quests from
  the tiers reached.
- Many NPCs carry the same job character, each living its own story with each player: two farmers
  can offer the same quest, each to be done for that farmer.

## The NPC is the unit of story

- One character asset per job, `Uniqueness: None`, a `Name` trait drawing a name per NPC, a
  `Dialogue` trait on the job's entry router. No per-NPC copy of dialogues, routers or quests.
- Every history condition reads the speaking NPC alone: `Opened`, `Answered`, `OpenedAfter` and
  `Cooldown` with `With: Npc`.
- Every quest condition reads the quests that NPC gave: `RequiresQuest` and `QuestCooldown` with
  `GivenBy: Npc`. `AssignQuest` writes the giver on the quest, so this needs nothing else.
- Every quest aims at its giver: `NearCharacter` constraints, `Deliver` and `Dialogue` quests with
  `Target: GiverNpc`.
- Quest texts name the giver: titles use `{giver}`, filled with the name the NPC carries.
- When the NPC is released (death, removal, revocation), its running quests aimed at it fail and
  its history and giver record move under the character's unknown-NPC key: `With: Npc` and
  `GivenBy: Npc` start afresh for an NPC drawing the character later, `Character` counts keep them.
- Distribution: one entry, a `Priority` above the one-off characters of the same race so the job
  is drawn first, the job's role, no instance (`World` `instance-.*` with `Not: true`), and a
  `NearCharacter` filter with `Not: true` on the job itself, so each village gets exactly one.

```json
{ "Type": "NearCharacter", "Characters": ["AdventureQuests_KweebecFarmer"], "Radius": 64, "Not": true }
```

## Tiers and thresholds

- Every tier needs at least as many quests that can always be offered as its threshold. A quest
  gated by the world (ripe crops, a nearby block) only adds variety: in a village lacking it, the
  tier would otherwise never open the next one.

- Each tier lists its quests. Its threshold is `min(2, quests in the tier)`: a tier released with
  one quest opens the next one after that quest, and the batch adding its second quest raises it.
- A tier counts its successes for this NPC with one `RequiresQuest` over the whole list
  (`QuestAssetIds`, `Successful`, `GivenBy: Npc`). The draw of a tier never offers a quest already
  succeeded there, so every counted success is a different quest.

## Dialogue kinds

| Kind | Count | Role |
|---|---|---|
| Entry router | 1 | Bound through the `Dialogue` trait. Finds the current tier, hands over to its router. |
| Tier router | 1 per tier | Shared head, then the tier's offer. |
| Ongoing router | 1 | Shared head, then a draw over every tier reached. |
| Quest intro | 1 per quest | Offers one quest. Inside a tier, its first opening pins that quest until it succeeds. |
| Accepted dialogue | 1 per tier | Opened by the intro's accept answer (`AssignQuest`, then `Open`). Starts the delay. |
| Waiting, thanks | 1 per tier | Quote the tier's work (the harvest, the planting). |
| Small talk | 1 | During the delay, or when nothing can be offered. |

## Entry router

A `Sequence`, lowest tier first, so the route order makes the progression cumulative:

1. Fewer successes than its threshold in tier 1 (`Min: 0`, `Max: threshold - 1`): router `Tier_1`.
2. The same for tier 2: router `Tier_2`.
3. ...
4. Fallback: router `Ongoing`.

Raising a threshold sends players already above back to that tier to discover its new quest; one
success brings them straight back up, since the higher tiers still hold.

## Shared head of every tier router

1. **Waiting**: one route per tier, highest first, `RequiresQuest` `InProgress` over the tier's
   list: that tier's `Waiting`. Every router covers every tier, for a player sent back by a raised
   threshold while a higher quest runs.
2. **Thanks**, one route per quest `q`: `q` succeeded at least once, and both `Intro_q` and the
   tier's `Accepted` dialogue were opened after the tier's `Thanks` (`OpenedAfter`): `Thanks_T`.
   A failed or declined quest is never thanked.
3. **Delay**: `Cooldown` 1200 s on any tier's `Accepted` dialogue, `Not: true`: small talk.

## Tier offer

1. **Pinned quest**: per quest `q`, `Opened` `Intro_q` and `q` neither running nor succeeded:
   `Intro_q`. A declined or failed quest is offered again. A harvest stays pinned only while its
   crop is ripe nearby.
2. **Draw**: `Weighted` among the tier's quests neither running nor succeeded. No fallback to the
   whole tier: the threshold is met before the tier runs out.
3. Fallback: small talk.

## Ongoing offer

No pin. A `Weighted` draw among the quests of every tier reached, each not running, weighted
toward the highest tier. Fallback: small talk.

```mermaid
flowchart TD
    F([Player presses F]) --> E{Entry router}
    E -->|tier 1 below threshold| T1[Tier_1]
    E -->|tier 2 below threshold| T2[Tier_2]
    E -->|otherwise| O[Ongoing]

    T1 --> H
    T2 --> H
    O --> H
    H{Shared head} -->|a farmer quest runs| W[Waiting of its tier]
    H -->|a success not thanked yet| TH[Thanks of its tier]
    H -->|delay running| S[Small talk]
    H -->|otherwise| OF{Offer}
    OF -->|tier: pinned quest| I[Intro_q]
    OF -->|tier: draw among quests not succeeded| I
    OF -->|ongoing: weighted draw over reached tiers| I
    OF -->|nothing to offer| S
    I -->|accept| AC[AssignQuest, then Accepted of the tier]
```

## Farmer example

- **Tier 1, a helping hand** (threshold 2): a `Weighted` draw among two tool quests, always
  offered (`Deliver` to `GiverNpc`: 4 logs and 3 stones for a hoe, 3 wood and 1 iron bar for a
  bucket), and one harvest per crop found ripe in Kweebec village prefabs (9 crops, the quantity being the
  median ripe count of a prefab holding that crop), each offered only when their crop is ripe around the
  character (`NearBlock` `StageFinal`, as many as the quest asks within 30 blocks).
- **Tier 2, sowing** (threshold 2): a `Weighted` draw among potato, onion, cauliflower, carrot and
  wheat planting (`PlaceBlock` near the giver, seeds handed with the quest) and a seed delivery
  (`Deliver` to `GiverNpc`). The carrot, wheat and seed quests moved from one-off characters, keeping their quest ids.
- **Tier 3, tools** (threshold 2): chapters that craft something for the farmer, then deliver or
  place it near him: hay bales, a scarecrow, a watering can, a copper hoe for the tier 1 hoe broken on a stone; and ten planters bought back after
  something smashed them in the night. A chapter's steps read the giver of
  the chapter, so its `Deliver` step and its `NearCharacter` constraint aim at `GiverNpc` too.
- **Tier 4, the great blight** (threshold 2): longer chapters that save the village's food: pick
  what the boars left and bring it back, or hunt a fox off the burrows and feed the rabbits.
- **Ongoing**: each quest weighs its tier number (harvests still only with ripe crops). Tools made
  once (hoe, bucket, scarecrow, watering can, the planters) are not offered again.
- A new tier adds its router, one entry route, its waiting and thanks routes in the shared head,
  and its quests to the ongoing draw.

## Cook example

`AdventureQuests_KweebecCook` follows the same pattern with four tiers. The pot (threshold 2): four
quests, always offered. Each has two steps, a fresh harvest then
a `Deliver` to `GiverNpc` constrained by `RequiresQuest` on the harvest `InProgress` with `Min` and `Max` 0:
the delivery stays locked while the harvest runs, on every repeat.

The pantry (threshold 2) has a mouse hunt, three cooking tasks and a wheat trade. Each ends with
a delivery to the cook. The trade starts with a delivery to any Kweebec farmer and never pins,
so a village without a farmer still offers four other ways to progress.

The oven (threshold 2) has three pie quests. Two hand over their recipe on acceptance with a `Command`
action, then ask the player to bake and deliver two pies. They teach a recipe once, so after the oven
the ongoing phase offers each of them only until it succeeds.

The feast (threshold 2) has the Trork hunt for the stolen recipe scrolls, which pays the Caesar salad
recipe, and a single delivery of four cooked dishes. After it, the ongoing phase repeats the pot
(weight 1), the pantry (weight 2) and the feast (weight 4). Quests that teach a recipe or tell a one-off
theft (the oven, both stolen stories) stay on offer at their tier's weight only until they succeed.

## Limits

- In the ongoing phase a quest succeeded long ago, offered again, accepted and failed, is thanked:
  `OpenedAfter` cannot tell this success from the earlier one.
- Each tier's threshold is written by hand in the entry router.
