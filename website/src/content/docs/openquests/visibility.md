---
title: Visibility and secrets
description: Hide quests until the right moment, or show them as a question mark.
---

By default, players see a quest in the journal from the start. Two fields change that:

- `Visibility` says **when the quest appears**.
- `Secret` shows it as a **question mark** until it is revealed.

## Recipes

| I want | `Visibility` | `Secret.Until` |
| --- | --- | --- |
| An achievement nobody sees coming | `WhenCompleted` | No secret |
| A tree of achievements to guess | `Always` | `WhenCompleted` |
| A story that keeps its next steps quiet | `Always` | `WhenStarted` |
| A fog that lifts one quest at a time | `WhenNext` | `WhenStarted` |

## When it appears

| `Visibility` | The quest is listed |
| --- | --- |
| `Always` (default) | From the start, locked in its [chapter](/openquests/chapters/) until the player gets it |
| `WhenNext` | In its chapter, once the player holds the quest that leads to it |
| `WhenStarted` | Once the player gets it |
| `WhenProgressed` | Once they make some progress |
| `WhenCompleted` | Once it is over, whatever the outcome |
| `WhenSuccessful` | Once it succeeds |
| `Never` | Never |

A hidden quest still works: it progresses, announces its end and pays.

## Secrets

```json
{
  "Type": "NoOp",
  "Visibility": "Always",
  "Secret": {
    "Until": "WhenCompleted",
    "Show": ["Rewards"],
    "HintKey": "mypack.quest.temple.hint"
  }
}
```

| Field | Default | Effect |
| --- | --- | --- |
| `Until` | `WhenStarted` | When the quest is revealed, with the same values as `Visibility` except `Always` |
| `Show` | Nothing | Parts readable from the start: `Icon`, `Title`, `Description`, `Objectives`, `Conditions`, `Rewards` |
| `HintKey` | None | A line of text under the question marks |

Until it is revealed, a secret quest stays out of the tracker, the map and the **Quests** tab, even while it runs. If it ends while still a secret, no banner shows.

## Seasonal quests

`Visibility` also accepts an object. This quest shows once started, and only during its season:

```json
{
  "Type": "Wait",
  "TargetQuantity": 600,
  "Constraints": [
    { "Type": "Period", "Period": { "Repeat": "Yearly", "From": "12-01", "To": "01-05" } }
  ],
  "Visibility": {
    "Type": "All",
    "Of": ["WhenStarted", { "Type": "Period" }]
  }
}
```

- `All` needs every entry of `Of` to agree.
- `Period` follows the dates of the quest's own [`Period` constraint](/openquests/constraints/#seasons-and-weekends). Last year's quest stays hidden when the next season opens.

Give the visibility its own `Period` to show the quest before it can be played, as a teaser.
