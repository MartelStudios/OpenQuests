# Multi-quest NPCs

The example pack's ExampleQuests_Farmer router teaches three commissions across two tiers with
vanilla items. The full Kweebec farmer in AdventureQuests uses the same per-NPC progress with
weighted offers, a delay between commissions, and repeat visits after the final tier.

## Identity and progress

- Use one character asset with Uniqueness: None and a Dialogue trait pointing at the entry
  router. The example reuses a fixed name. AdventureQuests draws a name per NPC from a text list.
  Its distribution filters for the village role and excludes instances and candidates within
  64 blocks of a farmer. Give the job priority over one-off village characters.
- AssignQuest records the speaking NPC as giver and GrantQuest carries it into follow-ups. Use
  {giver} in quest text. Set Target: GiverNpc on Deliver, Dialogue or a NearCharacter constraint
  when the player must return to or work near the original giver. Losing that NPC's character
  fails running quests aimed at it.
- Use GivenBy: Npc on RequiresQuest and QuestCooldown. An omitted GivenBy means Any, covering
  the player's quests across sources. Character groups by the source's character asset.
  QuestAssetIds sums counts across the named quests. For a distinct-success threshold, offer
  each commission at most once after success within that tier.
- Use With: Npc on Opened, Answered, OpenedAfter and dialogue Cooldown. With: Character
  aggregates across NPCs of that character. The default is Any. OpenedAfter compares opening
  timestamps, and Cooldown can use the last opening or answer. Older untimestamped history still
  supplies counts for Opened and Answered.

## Router decision table

Read from top to bottom. Delivery interception takes place before the character's router.
The nested Composite in ExampleQuests_Farmer combines an eligible commission with one Inventory
condition per required item. Each Inventory condition counts current possession.

| Player state | What F opens |
| --- | --- |
| Commission running, carrying some of the items still owed | Its custom handoff. Deliver takes the available quantity, up to each outstanding requirement. |
| Commission running, carrying all items still owed | The same handoff. Its Deliver action completes the quest. Reopen F for the next eligible route. |
| Commission running, empty-handed or holding only irrelevant items | The shared waiting line. This includes the next visit after a partial handoff if no owed item remains in the bag. |
| Both tool commissions successful with this farmer, tools thanks unseen | One-time tools thanks, guarded by Opened with With: Npc and Min/Max 0. |
| No commission running, no hoe success, and already carrying four logs and three stones | The item-aware hoe offer, then AssignQuest on acceptance. |
| No commission running, no hoe success, empty-handed or carrying part of the requested set | The ordinary hoe offer. |
| Hoe successful, bucket incomplete | The bucket offer. |
| Both tools complete and thanked, seeds incomplete | The tier 2 sowing offer. |
| Seeds successful | The after-success line. |
| Abandoned or failed with no relevant success | The first eligible offer again. Earlier successful commissions still count. |

The example keeps tool commission order fixed. To grow it into a longer relationship, follow the
AdventureQuests farmer's structure:

1. Put tier entry routes in ascending order. Each routes to its tier while success count is below
   its threshold. The farmer needs two successes in the tool and harvest tier and two in the sowing
   tier. Always provide enough unconditional offers to reach each threshold.
2. Give every tier router the same opening checks for running commissions across tiers, recent
   unthanked success, and the delay after accepting. This handles a player whose active quest
   belongs to a higher tier when a threshold changes. The full farmer checks both the offer and
   acceptance with OpenedAfter against the thanks line, then uses dialogue Cooldown with Not: true
   to show small talk until 1200 seconds after accepting.
3. Keep an opened, unfinished offer pinned while it remains eligible. Otherwise draw among eligible
   unfinished commissions using Weighted. An offer gated by nearby ripe crops adds variety without
   making the tier impossible when the crops are absent.
4. After the last tier, draw from tiers already reached. Weight recent tiers higher and exclude
   one-off commissions. When re-offering successful quests, an old success can satisfy RequiresQuest
   after a later failure. Timestamped dialogue alone cannot tie the success to the latest accept.

Test two farmers carrying the same character, a partial delivery, abandonment before success, and
the next offer after each tier. The boot validator checks asset loading and references. A player
interaction test exercises route precedence and progression.
