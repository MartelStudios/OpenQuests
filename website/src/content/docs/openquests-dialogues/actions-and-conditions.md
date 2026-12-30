---
title: Quest actions and conditions
description: Give quests from an answer, and change conversations with the progress of a quest.
---

## Actions

These add to the [actions of OpenDialogues](/opendialogues/writing-dialogues/#actions).

### Give a quest

`AssignQuest` calls an [on-demand assignment](/openquests/assignments/#on-demand), by its id or written on the spot:

```json
{
  "Type": "AssignQuest",
  "Assignment": {
    "Source": { "Type": "OnDemand" },
    "Policy": { "PerOccasion": "EachTime" },
    "QuestAssetIds": ["MyPack_SeerSticks"]
  }
}
```

By default a player gets it once and for all. `EachTime`, as above, lets them take it again. The quest's own [constraints](/openquests/constraints/) still apply, so a daily quest stays daily.

### Take a delivery

`Deliver` takes what the player carries for a running [`Deliver` quest](/openquests-dialogues/quest-types/#bring-something):

```json
{ "Type": "Deliver", "Quest": "MyPack_SeerSticks" }
```

### End a quest

`SetQuestState` ends the player's quest as `Successful`, `Failed` or `Abandoned`, rewards included:

```json
{ "Type": "SetQuestState", "Quest": "MyPack_SeerTrial", "State": "Successful" }
```

## Conditions

These add to the [conditions of OpenDialogues](/opendialogues/routers/#conditions), in routers and in the `When` of an answer.

| `Type` | Holds when |
| --- | --- |
| `RequiresQuest` | The player has enough quests in the given states. |
| `QuestCooldown` | Enough time went by since the player's last run of a quest, or they never took it. |
| `Delivery` | The player carries what a delivery still needs. |

### The state of a quest

`RequiresQuest` takes the same fields as the [`QuestState` quest](/openquests/quest-types/#quest-logic): `QuestAssetId` or `QuestAssetIds`, `States`, `Min` and `Max`.

```json
{ "Type": "RequiresQuest", "QuestAssetId": "MyPack_SeerSticks", "States": ["InProgress"] }
```

Add `"Not": true` to show an offer only to players who never took the quest:

```json
{ "Type": "RequiresQuest", "QuestAssetId": "MyPack_SeerSticks", "Not": true }
```

### A delay

This one holds a day after the quest ended. `"Since": "Start"` counts from its start instead:

```json
{ "Type": "QuestCooldown", "QuestAssetId": "MyPack_SeerSticks", "Seconds": 86400 }
```

### Items to deliver

`Carried` is `All` by default. `Some` means a part of the items, `Any` a part or all of them, `None` nothing:

```json
{ "Type": "Delivery", "Quest": "MyPack_SeerSticks", "Carried": "Any" }
```

### Who gave the quest

`RequiresQuest` and `QuestCooldown` count all of the player's quests. `GivenBy` narrows it down: `Character` for quests given by the same character, `Npc` for those given by this very NPC. Two farmers can then offer the same quest, each with their own story.
