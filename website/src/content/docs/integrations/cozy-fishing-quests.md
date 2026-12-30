---
title: Cozy Fishing Quests
description: Quests about fishing and aquariums, for Cozy Tales Fishing.
---

[Cozy Fishing Quests](https://www.curseforge.com/hytale/mods/cozy-fishing-quests) adds 39 quests in six chapters to [Cozy Tales: Fishing](https://www.curseforge.com/hytale/mods/cozy-tales-fishing), and two quest types for your own.

## Installation

Put it in `mods/` with Cozy Tales: Fishing 1.6.0 or later and [OpenQuests](/start-here/installation/). The first quest is in the journal as you join.

## Catch something

`CozyFishingQuestsCatch` counts catches made with a rod:

```json
{
  "Type": "CozyFishingQuestsCatch",
  "FishToCatch": { "ResourceTypeId": "Fish_Rare" },
  "TargetQuantity": 3
}
```

| Field | Default | Effect |
| --- | --- | --- |
| `CatchKind` | `Fish` | `All`, `Fish`, `Trash`, `Treasure` or `Monster`. |
| `FishToCatch` | Any | [Which item](/openquests/quest-types/#naming-an-item-or-a-block) counts. |
| `NewSpeciesOnly` | `false` | Counts only the first catch of each species. |

Monsters are not items: leave `FishToCatch` out for them.

## Fill an aquarium

`CozyFishingQuestsAquarium` counts what the player puts in an aquarium:

```json
{
  "Type": "CozyFishingQuestsAquarium",
  "Content": "Decoration",
  "TargetQuantity": 3
}
```

| Field | Default | Effect |
| --- | --- | --- |
| `Content` | `Any` | `Any`, `Fish` or `Decoration`. |
| `ItemToPlace` | Any | Which item counts. |
