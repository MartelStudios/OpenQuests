---
title: Assignments
description: Decide who receives a quest, when, and how often.
---

An assignment hands quests out. It lives in `Server/OpenQuests/Assignments/` and answers four questions:

| Question | Field | Default |
| --- | --- | --- |
| When? | [`Source`](#when-source) | Required |
| For whom? | [`Scope`](#for-whom-scope) | Each player on their own |
| How often? | [`Policy`](#how-often-policy) | Once |
| Which quests? | `QuestAssetIds`, [`Pick` and `Chance`](#random-quests) | All of them, always |

The shortest one gives a quest to every player, the first time they connect:

```json
{
  "Source": { "Type": "Connect" },
  "QuestAssetIds": ["MyPack_FirstSticks"]
}
```

Several assignments can hand out the same quest. The quest's own [constraints](/openquests/constraints/) can still refuse a player, who is offered it again next time.

## When: `Source`

| `Type` | Hands out | Fields |
| --- | --- | --- |
| `Connect` | As a player connects | |
| `EnterWorld` | As a player enters a world | `WorldNamePattern`, any world without it |
| `Schedule` | At a date, then on a rhythm | `At`, `Every` |
| `OnDemand` | When [something asks](#on-demand) | |

[Living World Quests](/integrations/living-world-quests/#assignment-sources) adds sources for the start and the forecast of its events.

### In a dungeon

One quest per copy of the dungeon, shared by everyone inside:

```json
{
  "Source": { "Type": "EnterWorld", "WorldNamePattern": "instance-Dungeons-Dungeon_Goblin-.*" },
  "Scope": { "Type": "World" },
  "QuestAssetIds": ["MyPack_GoblinLairRats"]
}
```

`WorldNamePattern` is a regular expression, matched on the whole name of the world.

### Every week

```json
{
  "Source": { "Type": "Schedule", "At": "2027-01-01T18:00:00Z", "Every": "P7D" },
  "Scope": { "Type": "Universe" },
  "Policy": { "PerOccasion": "EachTime", "WhileRunning": "Replace" },
  "QuestAssetIds": ["MyPack_WeeklyHunt"]
}
```

`At` is a date with its time zone. `Every` is an ISO duration: `P1D` is a day, `P7D` a week, `PT6H` six hours.

Players who were away do not collect the weeks they missed. They get the current one as they come back. A period that began while the server was down is handed out when it restarts.

## For whom: `Scope`

| `Type` | Who gets it |
| --- | --- |
| `Player` (default) | Each player has their own copy. |
| `World` | One copy per world, shared by everyone inside. |
| `Worlds` | One copy shared by a group of worlds. |
| `Universe` | One copy for the whole server. |
| `Team` | One copy per team of the given `TeamType`. |
| `Chain` | A follow-up shared like the quest before it. |

[Shared quests](/openquests/scopes/) explains what happens when players join, leave or go offline.

## How often: `Policy`

| Field | Values | Effect |
| --- | --- | --- |
| `PerOccasion` | `Once` (default), `EachTime` | Once and for all, or every time the source fires. |
| `WhileRunning` | `Stack` (default), `Wait`, `Replace` | If the last one is still running: add another, skip, or fail it and start again. |
| `Max` | `0` (default) for no limit | The most this assignment hands out to the same holder. |

What `Once` means depends on the source and the scope:

| Source | `Once` hands out |
| --- | --- |
| `Connect` | Once per player, for good |
| `EnterWorld` for a player | Once per player and world |
| `EnterWorld` for a world | Once per world |
| `Schedule` | Once per period |

:::tip
For a daily quest that players can also refuse or get elsewhere, use a [`Cooldown`](/openquests/constraints/#daily-quests) on the quest rather than a schedule.
:::

## Random quests

`Pick` draws one quest instead of giving them all, and `Chance` decides whether anything is given. A quest missing from `Weights` weighs 1:

```json
{
  "Source": { "Type": "Connect" },
  "Policy": { "PerOccasion": "EachTime", "WhileRunning": "Wait" },
  "Chance": 0.5,
  "Pick": { "Type": "One", "Weights": { "MyPack_RareBounty": 0.2 } },
  "QuestAssetIds": ["MyPack_Bounty", "MyPack_Errand", "MyPack_RareBounty"]
}
```

## On demand

An `OnDemand` assignment waits to be called by one of these:

| Caller | Where |
| --- | --- |
| `GrantQuest` | A [reward](/openquests/rewards/#open-another-quest) of another quest |
| `OpenQuestsAssign` | An item interaction, see below |
| `AssignQuest` | An [answer in a dialogue](/openquests-dialogues/actions-and-conditions/#give-a-quest), with OpenQuests Dialogues |

Each has an `Assignment` field that takes the id of an assignment, or one written on the spot.

`Once` then means a single time for good. Use `"PerOccasion": "EachTime"` to offer the quest at every use.

:::caution
An assignment written on the spot is known by its position in the file. If you move it in a list, the server forgets what it already handed out. Give it its own file when that matters.
:::

### A quest scroll

This item interaction hands a quest out and uses the scroll up:

```json
{
  "Type": "OpenQuestsAssign",
  "Assignment": "MyPack_ScrollOffer",
  "Next": { "Type": "ModifyInventory", "AdjustHeldItemQuantity": -1 }
}
```

Keep `ModifyInventory` inside `Next`. That way, a player who cannot take the quest keeps the scroll and is told so. A failed `Chance` still uses the scroll.

## Chains

`"Line": "Continue"` makes the quest a follow-up: it stays attached to the chain that led to it and remembers who gave the first quest. It needs the `Player` or `Chain` scope, and leaves `WhileRunning` out. See [Open another quest](/openquests/rewards/#open-another-quest).
