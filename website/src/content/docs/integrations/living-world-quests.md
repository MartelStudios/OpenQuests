---
title: Living World Quests
description: Quests and dialogues that react to the events of Living World Events.
---

[Living World Quests](https://www.curseforge.com/hytale/mods/living-world-events-quests) adds 54 quests and six characters to [Living World Events](https://www.curseforge.com/hytale/mods/living-world-events): Blood Moons, drill defences and more. It also gives you the tools to write your own.

## Installation

Put it in `mods/` with Living World Events 1.17.1 or later, [OpenQuests](/start-here/installation/), [OpenDialogues](/opendialogues/writing-dialogues/) and [OpenQuests Dialogues](/openquests-dialogues/overview/).

## Words to know

- An **event** is a kind of happening, such as `blood_moon` or `drill_defense`. The Asset Editor lists them.
- A **run** is one time it happens.
- A **participant** is a player who takes part in the run.

Leaving a field out, or writing `ALL`, accepts any value.

## Quest types

| Type | Counts | Fields |
| --- | --- | --- |
| `LivingWorldQuestsRunJoined` | Runs joined | `Event` |
| `LivingWorldQuestsRunStep` | Moments of a run, for every participant | `Event`, `Step`, `Boss`, `MinValue` or `Value` |
| `LivingWorldQuestsRunEnded` | Runs ended, for every participant | `Event`, `Endings`, `Results`, `MinStage` |
| `LivingWorldQuestsPlayerAction` | What the player does in a run | `Event`, `Action` |
| `LivingWorldQuestsRewardsPaid` | Rewards the player receives | `Event`, `Source`, `Item` |

- `Endings`: `Success`, `Failed`, `Ignored`, `Dawn`, `Stopped`, `Broken`.
- `Action`: `SupplyTaken`, `PointSealed`, `ObjectivePartFitted`, `ObjectiveRepaired`, `FollowerFound`, `FollowerHome`.
- `Step`: such as `Wave`, `Stage`, `BossMade` or `BossDead`. `Boss` goes with the last two.

## A quest for one run

This quest is handed out as a drill defence starts, and must be finished before it ends:

```json title="Server/OpenQuests/Quests/MyPack_SaveTheDrill.json"
{
  "Type": "Composite",
  "Constraints": [{ "Type": "LivingWorldQuestsDuringRun" }],
  "QuestAssetIds": [
    { "Type": "LivingWorldQuestsPlayerAction", "Action": "PointSealed", "TargetQuantity": 3 },
    { "Type": "LivingWorldQuestsRunEnded", "Event": "drill_defense", "Results": ["won"], "TargetQuantity": 1 }
  ]
}
```

```json title="Server/OpenQuests/Assignments/MyPack_SaveTheDrill.json"
{
  "Source": { "Type": "LivingWorldQuestsRunStarted", "Event": "drill_defense" },
  "QuestAssetIds": ["MyPack_SaveTheDrill"]
}
```

The `LivingWorldQuestsDuringRun` [constraint](/openquests/constraints/) counts that run alone, and fails the quest if the run ends first.

:::caution
`LivingWorldQuestsRewardsPaid` never counts under `LivingWorldQuestsDuringRun`, because a reward does not say which run it comes from.
:::

## Assignment sources

They add to the [sources of OpenQuests](/openquests/assignments/#when-source):

| Source | Hands out | Fields |
| --- | --- | --- |
| `LivingWorldQuestsRunStarted` | To each participant, once per run | `Event`, `Step`, `Boss`, `MinValue` |
| `LivingWorldQuestsForecastChanged` | To the players of a world, when an event is on its way | `Event`, `Kinds`, `MinChance` |

`Kinds` are the outlooks of the forecast: `Chance`, `Called`, `Overdue`, `Running`, `Roll`, `Calm`, `OwnGap`, `WorldRests`, `Crowded`, `NotByItself`, `Off`. `MinChance` goes from 0 to 1.

## Dialogue conditions

They add to the [conditions of OpenDialogues](/opendialogues/routers/#conditions):

| Condition | Holds when | Fields |
| --- | --- | --- |
| `LivingWorldQuestsRunActive` | A run is going on | `Event`, `Step`, `Boss`, `MinValue` |
| `LivingWorldQuestsForecast` | The forecast matches | `Event`, `Kinds`, `MinChance` |
| `LivingWorldQuestsEventEnabled` | The event exists and is switched on | `Event` |

A watchman who warns the player of a Blood Moon:

```json title="Server/OpenDialogues/Routers/MyPack_Watchman.json"
{
  "Selector": {
    "Type": "Sequence",
    "Routes": [
      {
        "When": { "Type": "LivingWorldQuestsForecast", "Event": "blood_moon", "Kinds": ["Called", "Overdue"] },
        "Then": { "Dialogue": "MyPack_WatchmanBloodMoon" }
      }
    ],
    "Default": { "Dialogue": "MyPack_WatchmanHello" }
  }
}
```
