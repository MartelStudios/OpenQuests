---
title: Quest types
description: Every objective OpenQuests can ask for, with its fields and an example.
---

`Type` decides what a quest asks for. Most types count something up to `TargetQuantity`.

## At a glance

| Theme | Types |
| --- | --- |
| [Items](#items) | `Gather`, `InteractivelyPickup`, `PickupItem`, `DropItem`, `Craft`, `Consume` |
| [Blocks](#blocks) | `BreakBlock`, `PlaceBlock`, `UseBlock` |
| [Creatures and players](#creatures-and-players) | `KillNpc`, `HitNpc`, `LootNpc`, `UseEntity`, `KillPlayer` |
| [Places](#places) | `ReachLocation`, `ReachPath`, `EnterWorld`, `TriggerVolume` |
| [Movement](#movement) | `Walk`, `Run`, `Sprint`, `Jump`, `Row`, `Sail` |
| [Magic, stats and time](#magic-stats-and-time) | `CastSpell`, `LoseStat`, `Wait` |
| [World progress](#world-progress) | `ReachValue` |
| [Quest logic](#quest-logic) | `Composite`, `QuestState`, `OpenPage`, `NoOp` |

Other mods add their own types:

- [OpenQuests Dialogues](/openquests-dialogues/quest-types/): talk to a character, bring them items.
- [MMO Skill Tree](/integrations/mmoskilltree/#quest-types): levels, XP, abilities and bounties.
- [Living World Quests](/integrations/living-world-quests/#quest-types): take part in world events.
- [Cozy Fishing Quests](/integrations/cozy-fishing-quests/): catch fish, fill aquariums.

You can also [write your own in Java](/tutorials/first-quest-type/).

## Naming an item or a block

Item and block quests all name their target the same way, with one of four keys:

| Key | Accepts | Example |
| --- | --- | --- |
| `ItemId` | One item | `Ingredient_Stick` |
| `BlockTag` | Every item with a tag | `Sword` |
| `ResourceTypeId` | A family defined by the game | `Meats`, `Flowers` |
| `Category` | Everything made in a tab of a crafting bench | `GoblinLab_Runes` |

A block is matched through the item it comes from.

```json
{
  "Type": "Gather",
  "ItemToGather": { "ResourceTypeId": "Meats" },
  "TargetQuantity": 10
}
```

## Items

| Type | Target field | Counts |
| --- | --- | --- |
| `Gather` | `ItemToGather` | Items the player is holding right now. Losing one lowers the count. |
| `InteractivelyPickup` | `ItemToPickup` | Items harvested by hand, such as berries. |
| `PickupItem` | `ItemToPickup` | Items picked up off the ground or by hand. |
| `DropItem` | `ItemToDrop` | Items thrown out of the inventory. What a full inventory spills does not count. |
| `Craft` | `ItemToCraft` | Items crafted, whatever the recipe. |
| `Consume` | `ItemToConsume` | Items eaten or drunk. |

Set `"AntiAbuse": true` on `PickupItem` and `DropItem` to stop players from throwing the same item again and again.

## Blocks

| Type | Target field | Counts |
| --- | --- | --- |
| `BreakBlock` | `BlockToBreak` | Blocks broken. |
| `PlaceBlock` | `BlockToPlace` | Blocks placed. |
| `UseBlock` | `BlockToUse` | Interactions with a block, such as opening a chest. |

With `"AntiAbuse": true`, `BreakBlock` ignores blocks placed by players, and `PlaceBlock` ignores a block that was just taken back.

```json
{
  "Type": "BreakBlock",
  "BlockToBreak": { "ItemId": "Rock_Stone" },
  "TargetQuantity": 50,
  "AntiAbuse": true
}
```

## Creatures and players

`NpcGroupId` names the creatures that count: an NPC group of the game, or a list written on the spot.

```json
{
  "Type": "KillNpc",
  "NpcGroupId": { "IncludeRoles": ["Golem_Crystal_*"] },
  "TargetQuantity": 3
}
```

| Type | Counts |
| --- | --- |
| `KillNpc` | Creatures killed. |
| `HitNpc` | Hits landed, in melee or at range, killing blow included. |
| `LootNpc` | Items that creatures drop, only for this quest or on their own. |
| `UseEntity` | Interactions with creatures. |
| `KillPlayer` | Players killed. `PlayerToKill` names one, anybody counts without it. |

### Hits

`HitNpc` accepts any creature unless `NpcGroupId` is set.

- `Weapon` names the item the attacker must hold, like [any item](#naming-an-item-or-a-block). It is read when the hit lands, so an arrow counts the item held on impact.
- `Outcomes` lists the hits that count: `Landed` deals damage and is the default, `Blocked` is a hit the creature guards against.

```json
{ "Type": "HitNpc", "Weapon": { "BlockTag": "Sword" }, "TargetQuantity": 10 }
```

### Quest loot

With `LootNpc`, the item flies straight into the killer's inventory and nobody else can take it. Drops stop once the quest has enough.

| Field of a `Drops` entry | Default | Effect |
| --- | --- | --- |
| `NpcGroupId` | Required | The creatures that drop it. |
| `Native` | `false` | Also counts the items these creatures already drop. |
| `Chance` | `1`, or `0` with `Native` | From 0 to 1, the odds of a drop added by the quest. |
| `Min`, `Max` | `1` | How many drop at once. |
| `GuaranteedAfter` | None | This kill in a row without a drop always drops. |

```json
{
  "Type": "LootNpc",
  "ItemId": "Weapon_Spear_Crude",
  "TargetQuantity": 3,
  "Drops": [{ "NpcGroupId": "Trork", "Chance": 0.5, "GuaranteedAfter": 4 }]
}
```

With `Native`, the quest counts what creatures already drop and adds nothing of its own, unless you set `Chance` or `GuaranteedAfter`. Here frost skeletons already carry the ice essence:

```json
{
  "Type": "LootNpc",
  "ItemId": "Ingredient_Ice_Essence",
  "TargetQuantity": 10,
  "Drops": [{ "NpcGroupId": { "IncludeRoles": ["Skeleton_Frost_*"] }, "Native": true }]
}
```

`Native` needs OpenQuests 6.8.0 or later.

Only these drops count. To accept other sources too, put it next to a `PickupItem` in a [composite](/openquests/composite-quests/) with `"Operator": "Or"`. A drop lost to a full inventory counts as a miss. A native one stays on the ground and does not count when picked up.

## Places

| Type | Completes when the player |
| --- | --- |
| `ReachLocation` | Comes within `Radius` of `Position`. |
| `ReachPath` | Reaches every spot of `Locations`. |
| `EnterWorld` | Enters a world whose name matches `WorldNamePattern`. |
| `TriggerVolume` | Enters or leaves a trigger volume whose name matches `VolumeNamePattern`. |

```json
{
  "Type": "ReachLocation",
  "Position": { "X": 120, "Y": 80, "Z": -45 },
  "Radius": 6,
  "Marker": "Drop_Uncommon"
}
```

- The place shows on the map, and on the compass while the quest is tracked. `"ShowOnMap": false` hides it.
- `Marker` is a particle effect shown on the spot.
- `Sound` plays on arrival, at `SoundPitch` (1 by default).

`ReachPath` takes the same fields for each spot. Spots are reached in order unless `"Ordered": false`. `ResetOn` sends the player back to the start: `Skip` when they reach a spot too early, `Landing` when they touch the ground outside a spot, which makes a parkour. `ResetSound` plays then.

Patterns are regular expressions, matched on the whole name. `Arena_.*` accepts `Arena_North`.

### Trigger volumes

Volumes placed with a prefab keep their name, so this type finds a spot in a generated world. `TriggerEventType` is `ENTER` by default, or `EXIT`. The game's other events never reach quests and are refused.

:::note
`EXIT` also counts when the volume is disabled or its chunk unloads with the player inside.
:::

## Movement

| Type | Counts |
| --- | --- |
| `Walk` | Metres at the slow pace, holding the walk key. |
| `Run` | Metres at the normal pace. |
| `Sprint` | Metres sprinting. |
| `Jump` | Jumps. |
| `Row` | Metres driving a boat. |
| `Sail` | Metres aboard a boat, driver or passenger. |

`"Measure": "Seconds"` counts time instead of metres, for all of them but `Jump`:

```json
{ "Type": "Sprint", "Measure": "Seconds", "TargetQuantity": 60 }
```

## Magic, stats and time

| Type | Counts |
| --- | --- |
| `CastSpell` | Spells cast. `SpellToCast` accepts `SpellIds` (runes) or `AbilityKeywords`; any spell counts without it. |
| `LoseStat` | Points of `Stat` spent or lost: `Health`, `Stamina`, `Mana`, `Oxygen`, or one added by a mod. |
| `Wait` | Seconds spent in game, even standing still. |

```json
{ "Type": "CastSpell", "TargetQuantity": 5, "SpellToCast": { "AbilityKeywords": ["Fire"] } }
```

Each stat has its own scale. `Health` and `Mana` go up to 100, `Stamina` up to 10: a sprint costs about 0.8 stamina a second. Regaining points never takes progress back.

## World progress

`ReachValue` watches a value of the game until it reaches `TargetQuantity`, 1 by default. `Source` says which one:

| `Source` | Reads |
| --- | --- |
| `GameFlag` | A flag of the server, named by `Flag`. List them in game with `/gameflags list`. |
| `Memories` | Memories, by `Measure`: `Unlocked`, `Carried`, `Restored`, `Found` or `Level`. |
| `BenchTier` | The tier the player upgrades a `Bench` to, such as `Workbench`. |

```json
{
  "Type": "ReachValue",
  "Source": { "Type": "BenchTier", "Bench": "Workbench" },
  "TargetQuantity": 2
}
```

`"Relative": true` counts only what is gained after the quest starts.

:::note
Flags and restored memories belong to the whole server: one player's repair completes the quest for everyone who holds it. A bench upgrade counts while its window stays open, and opening a bench already at the right tier does not count.
:::

## Quest logic

| Type | Completes when |
| --- | --- |
| `Composite` | Its child quests do. See [composite quests](/openquests/composite-quests/). |
| `QuestState` | The player has enough quests in a given state. |
| `OpenPage` | The player opens a page of an interface built on [OpenNavigation](/opennavigation/getting-started/), such as the journal or [OpenMenu](/interface/openmenu/). |
| `NoOp` | Something else ends it: a command, a reward, a constraint or a plugin. |

`QuestState` counts the player's quests from `QuestAssetId`, or from several with `QuestAssetIds`, in the listed `States`. The count must be between `Min` (1 by default) and `Max` (no limit by default):

```json
{
  "Type": "QuestState",
  "QuestAssetId": "MyPack_FirstSticks",
  "States": ["Successful"]
}
```

`OpenPage` takes `RouterPattern` for the interface, `RoutePattern` for the page, or both. `InputAction` shows the matching key in the tracker, as the player bound it:

```json
{
  "Type": "OpenPage",
  "RouterPattern": "openquests:journal",
  "InputAction": "OpenQuests_OpenJournal"
}
```
