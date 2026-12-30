---
title: Example quests
description: Working quest assets to copy into your own pack and adapt.
---

Copy any of these into `Server/OpenQuests/Quests/` of your pack, then hand it out with an [assignment](/openquests/assignments/) or test it with `/oquest create player`.

Titles are left out of the short examples on purpose. Without one, a quest writes its own from its objective, such as "Gather 5 Sticks".

## Daily chores

![The quest Garden chores in the journal, with three objectives, two conditions and a bread reward](../../../../../docs/images/journal-quests.png)

Three objectives in one quest, at most once every 20 hours and seven times in all. This is *Garden chores* from Adventure Quests, slightly shortened:

```json
{
  "Type": "Composite",
  "QuestAssetIds": [
    {
      "Type": "InteractivelyPickup",
      "ItemToPickup": { "ItemId": "Plant_Fruit_Berries_Red" },
      "TargetQuantity": 8
    },
    {
      "Type": "Gather",
      "ItemToGather": { "ResourceTypeId": "Flowers" },
      "TargetQuantity": 5
    },
    {
      "Type": "UseBlock",
      "BlockToUse": { "ItemId": "Furniture_Crude_Chest_Small" },
      "TargetQuantity": 1
    }
  ],
  "Constraints": [
    { "Type": "Cooldown", "Seconds": 72000 },
    { "Type": "MaxQuests", "Count": 7, "States": ["Successful"] }
  ],
  "SuccessfulRewards": [
    { "Type": "Item", "ItemId": "Food_Bread", "Quantity": 3 }
  ]
}
```

## A hunt

`IncludeRoles` accepts `*`, so one line covers every crystal golem:

```json
{
  "Type": "KillNpc",
  "NpcGroupId": { "IncludeRoles": ["Golem_Crystal_*"] },
  "TargetQuantity": 3
}
```

## Loot that only drops for the quest

Trorks drop a spear half the time, and always by the fourth kill in a row without one:

```json
{
  "Type": "LootNpc",
  "ItemId": "Weapon_Spear_Crude",
  "TargetQuantity": 3,
  "Drops": [
    { "NpcGroupId": "Trork", "Chance": 0.5, "GuaranteedAfter": 4 }
  ]
}
```

## A race against the clock

Twenty jumps in thirty seconds, or the quest fails:

```json
{
  "Type": "Jump",
  "TargetQuantity": 20,
  "Constraints": [
    { "Type": "TimeLimit", "Seconds": 30 }
  ]
}
```

## A quest that opens the next one

Finishing this quest hands out `MyPack_BuildCamp`, without a click:

```json
{
  "Type": "Gather",
  "ItemToGather": { "ItemId": "Ingredient_Fibre" },
  "TargetQuantity": 5,
  "SuccessfulRewards": [
    {
      "Type": "GrantQuest",
      "AutoClaim": true,
      "Assignment": {
        "Source": { "Type": "OnDemand" },
        "Line": "Continue",
        "QuestAssetIds": ["MyPack_BuildCamp"]
      }
    }
  ]
}
```

## A weekly goal for the whole server

The quest is an ordinary one:

```json title="Server/OpenQuests/Quests/MyPack_WeeklyHunt.json"
{
  "Type": "KillNpc",
  "NpcGroupId": "Trork",
  "TargetQuantity": 1000
}
```

The assignment makes it shared and weekly. A new week replaces an unfinished hunt:

```json title="Server/OpenQuests/Assignments/MyPack_WeeklyHunt.json"
{
  "Source": { "Type": "Schedule", "At": "2027-01-01T18:00:00Z", "Every": "P7D" },
  "Scope": { "Type": "Universe" },
  "Policy": { "PerOccasion": "EachTime", "WhileRunning": "Replace" },
  "QuestAssetIds": ["MyPack_WeeklyHunt"]
}
```

## More

- A character who gives a quest and waits for a delivery: [OpenQuests Dialogues](/openquests-dialogues/overview/#a-complete-example).
- Over 300 quests to learn from: [Adventure Quests](/integrations/adventure-quests/#use-it-as-a-model).
