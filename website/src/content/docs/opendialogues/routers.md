---
title: Routers and conditions
description: Pick the right dialogue from what the player did, holds or stands near.
---

A **router** chooses which dialogue opens. With it, a character greets a stranger one way and a friend another.

Routers live in `Server/OpenDialogues/Routers/`:

```json title="Server/OpenDialogues/Routers/MyPack_Seer.json"
{
  "Selector": {
    "Type": "Sequence",
    "Routes": [
      {
        "When": { "Type": "Opened", "Dialogue": "MyPack_SeerHello", "Not": true },
        "Then": { "Dialogue": "MyPack_SeerHello" }
      }
    ],
    "Default": { "Dialogue": "MyPack_SeerWelcomeBack" }
  }
}
```

The first time, the player gets `MyPack_SeerHello`. After that, `MyPack_SeerWelcomeBack`.

A router can be used wherever a dialogue can: `{ "Router": "MyPack_Seer" }`. Routers can lead to other routers.

## Selectors

| `Type` | Picks |
| --- | --- |
| `Sequence` | The first of `Routes` whose `When` holds, or `Default`. |
| `Weighted` | One of `Entries` at random, by `Weight`, among those whose `When` holds. |

```json
{
  "Selector": {
    "Type": "Weighted",
    "Entries": [
      { "Weight": 3, "Then": { "Dialogue": "MyPack_SeerWeather" } },
      { "Weight": 1, "Then": { "Dialogue": "MyPack_SeerSecret" } }
    ]
  }
}
```

A route that leads to no dialogue is skipped.

## Conditions

Conditions work in routers and in the `When` of an [answer](/opendialogues/writing-dialogues/#fields-of-an-answer). Every one accepts `"Not": true`, which reverses it.

### What the player said

| `Type` | Holds when |
| --- | --- |
| `Opened` | `Dialogue` was opened between `Min` (1 by default) and `Max` times. |
| `Answered` | `Answer` of `Dialogue` was picked between `Min` and `Max` times. |
| `OpenedAfter` | `Dialogue` was last opened after the dialogue `Than`. |

These count every conversation the player had. `With` narrows it down: `Character` counts only those with any NPC of the same character, `Npc` only those with this very NPC.

### What the player has

| `Type` | Holds when |
| --- | --- |
| `Holding` | The item in hand matches `Item`. |
| `Inventory` | The player carries between `Min` and `Max` of `Item`. |

`Item` names an item [the same way as quests](/openquests/quest-types/#naming-an-item-or-a-block):

```json
{ "Type": "Inventory", "Item": { "ItemId": "Ingredient_Stick" }, "Min": 5 }
```

### What is around

| `Type` | Holds when |
| --- | --- |
| `NearNpc` | Between `Min` and `Max` NPCs of `Role` or `Group` stand within `Radius` of the NPC talking. |
| `NearBlock` | Between `Min` and `Max` blocks matching `Block` lie within `Radius` of the NPC talking. `State` narrows it, such as `StageFinal` for ripe crops. |
| `Period` | Today is inside `Period`, written like the [`Period` constraint](/openquests/constraints/#seasons-and-weekends). |

`Radius` goes up to 128 blocks. The first two need an NPC: they never hold for a dialogue opened by a command.

### Combining

`Composite` needs every one of its `Conditions`, or just one with `"Operator": "Or"`:

```json
{
  "Type": "Composite",
  "Conditions": [
    { "Type": "Answered", "Dialogue": "MyPack_SeerHello", "Answer": "AskMore" },
    { "Type": "Period", "Period": { "Repeat": "Weekly", "From": "Friday", "To": "Sunday" } }
  ]
}
```

### From other mods

- [OpenQuests Dialogues](/openquests-dialogues/actions-and-conditions/#conditions): the state of a quest, a delay since the last one, items to deliver.
- [Living World Quests](/integrations/living-world-quests/#dialogue-conditions): an event running or forecast.

## If a router does not work

Routers are checked as the server starts. A missing dialogue, a wrong condition or a router that leads back to itself is written in the log, and that router leads nowhere.

To play a conversation again from the start, [make the game forget it](/opendialogues/commands/#history).
