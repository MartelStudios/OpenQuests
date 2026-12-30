---
title: Constraints
description: Add time limits, places, seasons and daily rules to any quest.
---

Constraints are rules you add to any quest, whatever its type. They combine freely: a quest can be timed and tied to a place.

![A quest in the tracker with a bar and a clock showing the time left](../../../../../docs/images/tracker-time-bar.png)

```json
{
  "Type": "Jump",
  "TargetQuantity": 20,
  "Constraints": [
    { "Type": "TimeLimit", "Seconds": 30 },
    { "Type": "InWorld", "WorldNamePattern": "Arena_.*" }
  ]
}
```

| I want to | Use |
| --- | --- |
| Limit the time | [`TimeLimit`, `Deadline`, `Within`](#time) |
| Tie it to a season or a day | [`Period`](#seasons-and-weekends) |
| Limit how often it can be taken | [`Cooldown`, `MaxQuests`](#daily-quests) |
| Tie it to a place | [`InWorld`, `NearPosition`, `NearCharacter`](#places) |
| Ask for a condition | [`EntityCondition`, `RequiresQuest`, `MinPlayersOnline`](#conditions) |
| Punish death | [`FailOnDeath`](#death) |

On a [composite quest](/openquests/composite-quests/), a constraint holds for every child.

[Living World Quests](/integrations/living-world-quests/#a-quest-for-one-run) adds a constraint that ties a quest to one run of an event.

Unless stated otherwise, an action that breaks a rule simply does not count. The quest waits, it does not fail.

## Time

| Type | Fields | Effect |
| --- | --- | --- |
| `TimeLimit` | `Seconds` | Ends the quest that long after it starts. |
| `Deadline` | `At` | Ends it at a date such as `2026-12-31T23:00:00Z`, and stops handing it out. |
| `Within` | `Seconds` | Makes a combo: reach the target that fast after the first action, or the count goes back to zero. |

When time runs out, the quest ends as `Failed`. `OnExpire` changes that, for a quest about surviving five minutes for example:

```json
{ "Type": "TimeLimit", "Seconds": 300, "OnExpire": "Successful" }
```

`Within` never fails the quest. It needs a quest that counts actions: `Gather` and `ReachValue`, which read what the player has, are refused.

## Seasons and weekends

`Period` opens the quest only on certain days, in the time zone of the server:

```json
{ "Type": "Period", "Period": { "Repeat": "Yearly", "From": "12-01", "To": "01-05" } }
```

| `Repeat` | `From` and `To` |
| --- | --- |
| `None` | Dates, `2026-12-19` |
| `Weekly` | Days, `Friday` |
| `Monthly` | Days of the month, `1` to `31` |
| `Yearly` | Month and day, `12-01` |

Outside the period, the quest is not handed out, and a running one ends. `OnExpire` works here too. To hide a seasonal quest out of season, see [Seasonal quests](/openquests/visibility/#seasonal-quests).

## Daily quests

| Type | Fields | Effect |
| --- | --- | --- |
| `Cooldown` | `Seconds`, `From` | Waits that long before the quest can be taken again, from the end of the last one, or from its start with `"From": "Start"`. |
| `MaxQuests` | `Count`, `States` | Stops after that many. `States` picks which ones count, all of them by default. |

Once a day, thirty wins at most:

```json
{
  "Type": "Gather",
  "ItemToGather": { "ItemId": "Ingredient_Stick" },
  "TargetQuantity": 20,
  "Constraints": [
    { "Type": "Cooldown", "Seconds": 86400 },
    { "Type": "MaxQuests", "Count": 30, "States": ["Successful"] }
  ]
}
```

`"States": ["InProgress"]` with a `Count` of 1 allows only one at a time.

These rules allow or refuse the quest, they do not hand it out. An [assignment](/openquests/assignments/) with `"PerOccasion": "EachTime"` offers it again.

## Places

| Type | Fields | Counts only |
| --- | --- | --- |
| `InWorld` | `WorldNamePattern`, `OnLeave` | In matching worlds |
| `NearPosition` | `Position`, `Radius`, `WorldNamePattern` | Within the radius |
| `NearCharacter` | `Character` or `Target`, `Radius` | Near a character, wherever they walk |

- `"OnLeave": "Fail"` on `InWorld` fails the quest when the player leaves for another world. Logging out is not leaving.
- [`NearCharacter`](/openquests-dialogues/quest-types/#stay-near-a-character) needs OpenDialogues and OpenQuests Dialogues. `Target` accepts `GiverCharacter` or `GiverNpc`, for whoever gave the quest.

## Conditions

| Type | Fields | Counts only while |
| --- | --- | --- |
| `EntityCondition` | `Conditions` | The player meets every condition of the game listed |
| `RequiresQuest` | `QuestAssetId` or `QuestAssetIds`, `States`, `Min`, `Max` | The player has enough quests in these states |
| `MinPlayersOnline` | `Count` | That many players are online |

`EntityCondition` takes the game's own conditions, including those of other mods. `Inverse` flips one:

```json
{
  "Type": "EntityCondition",
  "Conditions": [
    { "Id": "Sprinting" },
    { "Id": "OutOfCombat", "Inverse": true }
  ]
}
```

`RequiresQuest` works like the [`QuestState`](/openquests/quest-types/#quest-logic) quest. This one counts as long as a trial was never failed:

```json
{ "Type": "RequiresQuest", "QuestAssetId": "MyPack_Trial", "States": ["Failed"], "Min": 0, "Max": 0 }
```

## Death

```json
{ "Type": "FailOnDeath" }
```

A shared quest fails for everyone when one of its players dies.

## What players see

The journal lists the rules under **Conditions**, with live countdowns. Some rules read badly on their own, such as a world pattern. `DescriptionKey` replaces the line with your own text, and an empty one hides it:

```json
{ "Type": "InWorld", "WorldNamePattern": "Arena_.*", "DescriptionKey": "mypack.quest.arena.only-inside" }
```
