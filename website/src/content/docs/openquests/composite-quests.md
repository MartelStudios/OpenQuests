---
title: Composite quests
description: Group several objectives in one quest, all required or one of several paths.
---

A `Composite` quest is made of other quests, its children. Each child is an ordinary quest with its own type, texts and constraints.

![The tracker showing the quest Introduction, whose two branches are separated by OR](../../../../../docs/images/quest-tracker.png)

In this picture, *Introduction* accepts either branch, hence the **OR** line. *Master the basics* is itself a composite that needs all four of its steps.

## Require everything

By default, every child must succeed:

```json
{
  "Type": "Composite",
  "QuestAssetIds": [
    { "Type": "Gather", "ItemToGather": { "ItemId": "Ingredient_Stick" }, "TargetQuantity": 2 },
    { "Type": "Gather", "ItemToGather": { "ItemId": "Ingredient_Fibre" }, "TargetQuantity": 2 }
  ]
}
```

## Let players choose

With `"Operator": "Or"`, one child is enough:

```json
{
  "Type": "Composite",
  "Operator": "Or",
  "QuestAssetIds": [
    "MyPack_DefeatTheGuard",
    "MyPack_SneakPastTheGuard"
  ]
}
```

## Children inside or in their own file

Each entry of `QuestAssetIds` is either the id of a quest file or a quest written on the spot, as in the first example. Use a file when several quests need the same step.

A composite can hold other composites. A loop between them is refused as the server starts.

## Good to know

- **Constraints** on the composite apply to every child. Write a time limit or a world once, at the top.
- **The banner** of a composite stands for the ones of its last steps.
- **History:** children leave no trace of their own. If a child has rewards, set `"PersistChildrenHistory": true` on the composite. Otherwise a reward that does not fit in the inventory is lost.
- **Tracking:** players can track a single step to focus on it.

## Steps one after the other

Children of a composite are all active at once. To give steps in order, chain quests with a [`GrantQuest` reward](/openquests/rewards/#open-another-quest).
